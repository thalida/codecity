package io.codecity.core.city;

import io.codecity.core.client.RepoAddress;
import io.codecity.core.facts.Facts;
import io.codecity.core.layout.CityLayout;
import io.codecity.core.layout.Facing;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.layout.PlacedBuilding;
import io.codecity.core.layout.PlacedStreet;
import io.codecity.core.layout.Rect;
import io.codecity.core.layout.StartArea;
import io.codecity.core.pack.Eras;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.render.BlockRect;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.TreeNode;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.PaletteSettings;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.Forest;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lays a scan out, colours it and turns it into blocks. The layout's main street runs east; the
 * city's runs north, so it goes up on a map.
 */
public final class CityFactory {
  /** Building goes one call deeper per folder, and some repos nest hundreds deep. */
  public static final long STACK_BYTES = 64L * 1024 * 1024;

  private CityFactory() {}

  /**
   * @param start the room the plaza gets
   * @param styles what the building packs say, such as how deep the gate of each street is
   */
  public static City build(
      RepoAddress repo, Manifest m, LayoutSettings settings, StartArea start,
      PaletteSettings palette, TreeLook trees, Styles styles) {
    settings = settings.in(m);
    Facts facts = Facts.of(repo.displayName(), m, styles.eras(), palette);
    City city = build(repo, m, facts, settings, start, palette, styles.eras(), Map.of());
    // Which gate a street gets depends on everything in its folder, so on a city that's there.
    Map<String, Integer> depths = styles.gates().apply(city);
    if (!depths.isEmpty())
      city = build(repo, m, facts, settings, start, palette, styles.eras(), depths);
    return city.with(Forest.plant(city, m, trees), m.authors());
  }

  private static City build(
      RepoAddress repo, Manifest m, Facts facts, LayoutSettings settings, StartArea start,
      PaletteSettings palette, Eras eras, Map<String, Integer> gates) {
    CityLayout layout =
        LayoutEngine.layout(
            m,
            settings,
            start,
            dir ->
                (dir == m.tree() ? settings.rootEndPad() : settings.parentJoinPad())
                    + gates.getOrDefault(dir.path(), 0) * BlockGrid.UNITS_PER_BLOCK);
    BlockRect plaza = plaza(start);
    List<FileNode> files = layout.buildings().stream().map(PlacedBuilding::file).toList();
    Instant scanned = scannedAt(m, files);
    BlockRect bounds = plaza;

    List<CityBuilding> buildings = new ArrayList<>(files.size());
    for (PlacedBuilding b : layout.buildings()) {
      CityBuilding built =
          new CityBuilding(
              b.file().path(),
              BlockGrid.of(turned(b.rect())),
              b.floors() * BlockGrid.BLOCKS_PER_FLOOR,
              turned(b.door()),
              BuildingColors.color(b.file().extension(), palette),
              Wear.of(b.file(), eras, scanned, palette),
              FileIcons.of(b.file()),
              b.floors() == 0,
              FileFacts.of(b.file()));
      buildings.add(built);
      bounds = bounds.union(built.base());
    }

    Map<DirNode, Integer> depths = depths(m.tree());
    List<CityStreet> streets = new ArrayList<>(layout.streets().size());
    for (PlacedStreet s : layout.streets()) {
      CityStreet built =
          new CityStreet(
              s.dir().path(),
              // A scan only has the last two parts of a longer address.
              s.root() ? repo.displayName() : s.dir().name(),
              BlockGrid.of(turned(s.rect())),
              s.axis().other(),
              depths.get(s.dir()),
              s.root(),
              own(s.dir()).size(),
              lately(s.dir(), scanned));
      streets.add(built);
      bounds = bounds.union(built.base());
    }
    return new City(
        repo.displayName(),
        repo,
        facts,
        List.copyOf(buildings),
        List.copyOf(streets),
        plaza,
        bounds,
        List.of(),
        List.of());
  }

  /** The files right in a folder. */
  private static List<FileNode> own(DirNode dir) {
    return dir.children().stream()
        .filter(FileNode.class::isInstance)
        .map(FileNode.class::cast)
        .toList();
  }

  /** In how many weeks someone worked on each of a folder's own files lately, added up. */
  private static int lately(DirNode dir, Instant scanned) {
    long from = Duration.between(Instant.EPOCH, scanned).toDays() - SettingsLoader.freshDays();
    return (int)
        own(dir).stream().flatMap(f -> f.workedOn().stream()).filter(day -> day > from).count();
  }

  static BlockRect plaza(StartArea start) {
    return new BlockRect(
        BlockGrid.edge(-start.width() / 2),
        0,
        BlockGrid.edge(start.width() / 2),
        BlockGrid.edge(start.depth()));
  }

  private static Rect turned(Rect r) {
    return new Rect(r.y(), -r.x(), r.d(), r.w());
  }

  private static Facing turned(Facing door) {
    return switch (door) {
      case NORTH -> Facing.WEST;
      case WEST -> Facing.SOUTH;
      case SOUTH -> Facing.EAST;
      case EAST -> Facing.NORTH;
    };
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
