package io.codecity.core.city;

import io.codecity.core.client.RepoAddress;
import io.codecity.core.layout.CityLayout;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.layout.PlacedBuilding;
import io.codecity.core.layout.Axis;
import io.codecity.core.layout.PlacedStreet;
import io.codecity.core.layout.PlacedStreet.JoinEnd;
import io.codecity.core.layout.StartArea;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.render.BlockRect;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.TreeNode;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.PaletteSettings;
import java.time.Instant;
import java.util.HashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Lays a scan out, colours it and turns it into blocks. */
public final class CityFactory {
  private static final BlockRect PLAZA =
      new BlockRect(
          -BlockGrid.edge(StartArea.PLAZA.depth()),
          -BlockGrid.edge(StartArea.PLAZA.width() / 2),
          0,
          BlockGrid.edge(StartArea.PLAZA.width() / 2));

  /** Building goes one call deeper per folder, and some repos nest hundreds deep. */
  public static final long STACK_BYTES = 64L * 1024 * 1024;

  private CityFactory() {}

  public static City build(
      RepoAddress repo, Manifest m, LayoutSettings settings, PaletteSettings palette) {
    CityLayout layout = LayoutEngine.layout(m, settings, StartArea.PLAZA);
    List<FileNode> files = layout.buildings().stream().map(PlacedBuilding::file).toList();
    Instant scanned = scannedAt(m, files);
    BlockRect bounds = PLAZA;

    List<CityBuilding> buildings = new ArrayList<>(files.size());
    for (PlacedBuilding b : layout.buildings()) {
      CityBuilding built =
          new CityBuilding(
              b.file().path(),
              BlockGrid.of(b.rect()),
              b.floors() * BlockGrid.BLOCKS_PER_FLOOR,
              b.door(),
              BuildingColors.color(b.file().extension(), palette),
              100 * (1 - BuildingColors.recency(b.file().modified(), scanned, palette.halfLifeDays())),
              BuildingColors.day(b.file().created()),
              FileIcons.of(b.file()),
              b.floors() == 0);
      buildings.add(built);
      bounds = bounds.union(built.base());
    }

    Map<DirNode, Integer> depths = depths(m.tree());
    List<CityStreet> streets = new ArrayList<>(layout.streets().size());
    Map<String, PlacedStreet> byPath = new HashMap<>();
    for (PlacedStreet s : layout.streets()) byPath.put(s.dir().path(), s);
    for (PlacedStreet s : layout.streets()) {
      CityStreet built = street(s, parent(s, byPath), depths.get(s.dir()));
      streets.add(built);
      bounds = bounds.union(built.base());
    }
    return new City(
        repo.displayName(),
        repo,
        m.contentSignature(),
        List.copyOf(buildings),
        List.copyOf(streets),
        PLAZA,
        bounds);
  }

  private static PlacedStreet parent(PlacedStreet s, Map<String, PlacedStreet> byPath) {
    return s.root() ? null : byPath.get(LayoutEngine.parentPath(s.dir().path()));
  }

  private static CityStreet street(PlacedStreet s, PlacedStreet parent, int depth) {
    BlockRect base = BlockGrid.of(s.rect());
    boolean along = s.axis() == Axis.X;
    boolean high = s.join() == JoinEnd.HIGH;
    int end = along ? (high ? base.maxX() : base.minX()) : high ? base.maxZ() : base.minZ();
    if (parent != null) {
      // Streets start in the middle of their parent, so the opening is at its edge.
      BlockRect road = BlockGrid.of(parent.rect());
      end = along ? (high ? road.minX() : road.maxX()) : high ? road.minZ() : road.maxZ();
    }
    double midX = (base.minX() + base.maxX()) / 2.0;
    double midZ = (base.minZ() + base.maxZ()) / 2.0;
    return new CityStreet(
        s.dir().path(), s.dir().name(), base, s.axis(), depth, s.root(),
        along ? end : midX, along ? midZ : end);
  }

  /** The scan's own date, or the newest edit, so an old scan doesn't fade by itself. */
  private static Instant scannedAt(Manifest m, List<FileNode> files) {
    Instant scanned = BuildingColors.date(m.scannedAt());
    if (scanned != null) return scanned;
    Instant newest = Instant.EPOCH;
    for (FileNode f : files) {
      Instant edited = BuildingColors.date(f.modified());
      if (edited != null && edited.isAfter(newest)) newest = edited;
    }
    return newest;
  }

  private static Map<DirNode, Integer> depths(DirNode root) {
    Map<DirNode, Integer> out = new IdentityHashMap<>();
    Deque<DirNode> pending = new ArrayDeque<>();
    out.put(root, 0);
    pending.push(root);
    while (!pending.isEmpty()) {
      DirNode dir = pending.pop();
      for (TreeNode child : dir.children()) {
        if (child instanceof DirNode d) {
          out.put(d, out.get(dir) + 1);
          pending.push(d);
        }
      }
    }
    return out;
  }
}
