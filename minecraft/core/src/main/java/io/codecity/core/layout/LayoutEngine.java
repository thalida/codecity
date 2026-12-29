package io.codecity.core.layout;

import com.ibm.icu.text.Collator;
import com.ibm.icu.util.ULocale;
import io.codecity.core.layout.Occupancy.Entry;
import io.codecity.core.layout.Occupancy.Kind;
import io.codecity.core.layout.PlacedStreet.JoinEnd;
import io.codecity.core.layout.StemSolver.Placement;
import io.codecity.core.layout.StemSolver.Request;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.TreeNode;
import io.codecity.core.settings.LayoutSettings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * Turns folders into streets lined with their files. A port of app/src/city/layout/algorithm.ts,
 * keeping its order of arithmetic so both give the same city.
 */
public final class LayoutEngine {
  // Empty space past the gem, in gem diameters. Fixed in the web app too.
  private static final double GEM_CLEARANCE = 1.0;
  /** The path of the folder everything is in. */
  public static final String ROOT_PATH = ".";

  /** How far a folder's street runs, and how far its contents spread either side. */
  private record Reach(double along, double perp) {}

  /** The space a street keeps clear at its start and end. */
  private record Pads(double start, double end) {}

  private static final class Part {
    final List<PlacedBuilding> buildings = new ArrayList<>();
    final List<PlacedStreet> streets = new ArrayList<>();
  }

  private final Manifest manifest;
  private final LayoutSettings s;
  private final ToDoubleFunction<DirNode> clear;
  // JavaScript's localeCompare follows ICU's rules; Java's own Collator doesn't.
  private final Collator names = Collator.getInstance(ULocale.ENGLISH).freeze();
  // By identity: comparing two folders by value would walk everything in them.
  private final Map<DirNode, Reach> reaches = new IdentityHashMap<>();
  private final Map<DirNode, Double> widths = new IdentityHashMap<>();
  private final Map<DirNode, List<TreeNode>> sorted = new IdentityHashMap<>();

  private LayoutEngine(Manifest manifest, LayoutSettings settings, ToDoubleFunction<DirNode> clear) {
    this.manifest = manifest;
    this.s = settings;
    this.clear = clear;
  }

  /** Lays the city out, keeping {@code reserved} empty unless it is null. */
  public static CityLayout layout(Manifest m, LayoutSettings s, StartArea reserved) {
    return layout(m, s, reserved, dir -> 0);
  }

  /**
   * @param clear how much empty ground a street has on both sides before the first thing on it. The
   *     web app only keeps the middle of that thing away, which does nothing for a wide one.
   */
  public static CityLayout layout(
      Manifest m, LayoutSettings s, StartArea reserved, ToDoubleFunction<DirNode> clear) {
    return new LayoutEngine(m, s, clear).run(reserved);
  }

  private CityLayout run(StartArea reserved) {
    Occupancy occupancy = new Occupancy();
    if (reserved != null) {
      // A parentBody, so buildings keep the building gap from it, not the street gap.
      double half = reserved.width() / 2;
      occupancy.insert(new Entry(-reserved.depth(), -half, 0, half, Kind.STREET, true, false));
    }
    widen(manifest.tree());
    estimateReach(manifest.tree(), 0);
    Part city = new Part();
    layoutDir(manifest.tree(), Axis.X, 0, 0, occupancy, city);
    return new CityLayout(List.copyOf(city.buildings), markJoins(city.streets));
  }

  private List<TreeNode> children(DirNode dir) {
    return sorted.computeIfAbsent(
        dir, d -> d.children().stream().sorted((a, b) -> names.compare(a.name(), b.name())).toList());
  }

  private Pads pads(double width, double parentWidth) {
    double openEnd = width / 2 + s.distanceFromRoad();
    if (parentWidth > 0) {
      double join = parentWidth / 2 + s.parentJoinPad();
      return new Pads(join, end(Math.max(join, openEnd)));
    }
    double end = Math.max(s.rootEndPad(), openEnd);
    double gemRadius = Math.max(width * s.gemRadiusFrac(), s.gemMinRadius());
    double gemClearance = gemRadius * 2 * GEM_CLEARANCE;
    return new Pads(Math.max(end, width * (0.5 + s.gemRadiusFrac()) + gemClearance), end(end));
  }

  /** How far a street runs on past the last thing on it. */
  private double end(double clear) {
    return s.endBuffer() ? clear : 0;
  }

  /** Finds how wide a folder's street is, never narrower than a street coming off it. */
  private double widen(DirNode dir) {
    double width = Dimensions.streetWidth(dir, s);
    if (s.streetPerBuilding() > 0) {
      double[] buildings =
          dir.children().stream()
              .filter(FileNode.class::isInstance)
              .mapToDouble(
                  f -> Dimensions.of((FileNode) f, manifest.lines(), manifest.bytes(), s).w())
              .toArray();
      if (buildings.length > 0) width = Math.max(width, Dimensions.streetWidth(buildings, s));
    }
    for (TreeNode child : dir.children())
      if (child instanceof DirNode d) width = Math.max(width, widen(d));
    widths.put(dir, width);
    return width;
  }

  /** An upper bound on a folder's size, found before anything is placed. */
  private Reach estimateReach(DirNode dir, double parentWidth) {
    double width = widths.get(dir);
    Pads pads = pads(width, parentWidth);
    double[] farEdge = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
    double[] previousGap = {0, 0};
    double perpReach = width / 2;

    for (TreeNode child : children(dir)) {
      double along;
      double perp;
      double gap;
      double parentGap = s.buildingGap();
      switch (child) {
        case FileNode f -> {
          BuildingSize size = Dimensions.of(f, manifest.lines(), manifest.bytes(), s);
          along = size.w();
          perp = width / 2 + s.distanceFromRoad() + size.d();
          gap = s.buildingGap();
        }
        case DirNode d -> {
          Reach sub = estimateReach(d, width);
          along = 2 * sub.perp;
          perp = sub.along;
          gap = Math.max(s.streetGap(), s.streetMargin());
          parentGap = Math.max(parentGap, s.streetMargin());
        }
      }
      int side = farEdge[0] <= farEdge[1] ? 0 : 1;
      if (farEdge[side] == Double.NEGATIVE_INFINITY) {
        double beside = Math.max(parentGap, clear.applyAsDouble(dir));
        double clearOfParent = parentWidth / 2 + along / 2 + beside;
        farEdge[side] = Math.max(pads.start, clearOfParent) + along / 2;
      } else {
        farEdge[side] = farEdge[side] + Math.max(previousGap[side], gap) + along;
      }
      previousGap[side] = gap;
      perpReach = Math.max(perpReach, perp);
    }

    double boundary = Math.max(pads.start, Math.max(farEdge[0], farEdge[1]));
    Reach reach = new Reach(boundary + pads.end, perpReach);
    reaches.put(dir, reach);
    return reach;
  }

  /** Places a folder's street and contents in a frame where the street starts at 0, 0. */
  private void layoutDir(
      DirNode dir,
      Axis axis,
      double parentWidth,
      double parentReach,
      Occupancy occupancy,
      Part out) {
    double width = widths.get(dir);
    Pads pads = pads(width, parentWidth);
    boolean alongX = axis == Axis.X;
    if (parentWidth > 0) {
      // Covers the parent street, one unit long to absorb rounding in the estimate.
      double half = parentWidth / 2;
      double reach = parentReach + 1;
      occupancy.insert(
          alongX
              ? new Entry(-half, -reach, half, reach, Kind.STREET, true, false)
              : new Entry(-reach, -half, reach, half, Kind.STREET, true, false));
    }

    double beside = clear.applyAsDouble(dir);
    double clearTo = beside > 0 ? parentWidth / 2 + beside : 0;
    double[] priorStems = {pads.start, pads.start};
    double boundary = pads.start;
    for (TreeNode child : children(dir)) {
      Placement placed;
      double halfAlong;
      switch (child) {
        case FileNode f -> {
          BuildingSize size = Dimensions.of(f, manifest.lines(), manifest.bytes(), s);
          double perp = width / 2 + s.distanceFromRoad() + size.d() / 2;
          Rect local =
              alongX
                  ? new Rect(0, perp, size.w(), size.d())
                  : new Rect(perp, 0, size.d(), size.w());
          placed = place(List.of(local), axis, priorStems, pads, clearTo, Kind.BUILDING, occupancy);
          // The door faces back towards the street.
          Facing door = alongX ? Facing.NORTH : Facing.WEST;
          PlacedBuilding b =
              new PlacedBuilding(
                  f, local.x(), local.y(), local.w(), local.d(), size.h(), size.floors(), door);
          commit(b, axis, placed, false, occupancy, out);
          halfAlong = size.w() / 2;
        }
        case DirNode d -> {
          Part part = new Part();
          layoutDir(d, axis.other(), width, reaches.get(dir).along, new Occupancy(), part);
          List<Rect> rects = new ArrayList<>(part.streets.size() + part.buildings.size());
          part.streets.forEach(x -> rects.add(x.rect()));
          part.buildings.forEach(x -> rects.add(x.rect()));
          placed = place(rects, axis, priorStems, pads, clearTo, Kind.STREET, occupancy);
          for (PlacedStreet x : part.streets) commit(x, axis, placed, true, occupancy, out);
          for (PlacedBuilding x : part.buildings) commit(x, axis, placed, true, occupancy, out);
          halfAlong = widths.get(d) / 2;
        }
      }
      priorStems[placed.side()] = placed.stem();
      boundary = Math.max(boundary, placed.stem() + halfAlong);
    }

    double length = boundary + pads.end;
    PlacedStreet own =
        new PlacedStreet(
            dir,
            alongX ? length / 2 : 0,
            alongX ? 0 : length / 2,
            length,
            width,
            axis,
            dir == manifest.tree(),
            JoinEnd.NONE);
    out.streets.add(own);
    occupancy.insert(entry(own.rect(), Kind.STREET, false));
  }

  private Placement place(
      List<Rect> rects, Axis axis, double[] priorStems, Pads pads, double clearTo, Kind kind,
      Occupancy occupancy) {
    return StemSolver.place(
        new Request(
            rects, axis, 0, 0, priorStems, pads.start, clearTo, s.buildingGap(), s.streetGap(),
            s.streetMargin(), kind, occupancy));
  }

  private static void commit(
      PlacedBuilding b, Axis axis, Placement p, boolean side, Occupancy occupancy, Part out) {
    boolean flipX = StemSolver.flipX(axis, p.side(), p.mirror());
    boolean flipY = StemSolver.flipY(axis, p.side(), p.mirror());
    PlacedBuilding moved =
        new PlacedBuilding(
            b.file(),
            (flipX ? -b.x() : b.x()) + (axis == Axis.X ? p.stem() : 0),
            (flipY ? -b.y() : b.y()) + (axis == Axis.Y ? p.stem() : 0),
            b.w(),
            b.d(),
            b.h(),
            b.floors(),
            b.door().flip(flipX, flipY));
    out.buildings.add(moved);
    occupancy.insert(entry(moved.rect(), Kind.BUILDING, side));
  }

  private static void commit(
      PlacedStreet s, Axis axis, Placement p, boolean side, Occupancy occupancy, Part out) {
    boolean flipX = StemSolver.flipX(axis, p.side(), p.mirror());
    boolean flipY = StemSolver.flipY(axis, p.side(), p.mirror());
    PlacedStreet moved =
        new PlacedStreet(
            s.dir(),
            (flipX ? -s.x() : s.x()) + (axis == Axis.X ? p.stem() : 0),
            (flipY ? -s.y() : s.y()) + (axis == Axis.Y ? p.stem() : 0),
            s.length(),
            s.width(),
            s.axis(),
            s.root(),
            s.join());
    out.streets.add(moved);
    occupancy.insert(entry(moved.rect(), Kind.STREET, side));
  }

  private static Entry entry(Rect r, Kind kind, boolean side) {
    return new Entry(
        r.x() - r.w() / 2, r.y() - r.d() / 2, r.x() + r.w() / 2, r.y() + r.d() / 2, kind, false,
        side);
  }

  /** Finds which end of each side street sits on its parent's centre line. */
  private static List<PlacedStreet> markJoins(List<PlacedStreet> streets) {
    Map<String, PlacedStreet> byPath = new HashMap<>();
    for (PlacedStreet s : streets) byPath.put(s.dir().path(), s);
    List<PlacedStreet> out = new ArrayList<>(streets.size());
    for (PlacedStreet s : streets) {
      PlacedStreet parent = s.root() ? null : byPath.get(parentPath(s.dir().path()));
      if (parent == null) {
        out.add(s);
        continue;
      }
      double centre = s.axis() == Axis.X ? s.x() : s.y();
      double line = parent.axis() == Axis.X ? parent.y() : parent.x();
      double low = Math.abs(centre - s.length() / 2 - line);
      double high = Math.abs(centre + s.length() / 2 - line);
      out.add(
          new PlacedStreet(
              s.dir(), s.x(), s.y(), s.length(), s.width(), s.axis(), false,
              low < high ? JoinEnd.LOW : JoinEnd.HIGH));
    }
    return List.copyOf(out);
  }

  /** The folder a folder is in. A whole repo's own is the root. */
  public static String parentPath(String path) {
    int slash = path.lastIndexOf('/');
    return slash >= 0 ? path.substring(0, slash) : ROOT_PATH;
  }
}
