package io.codecity.core.render;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.layout.Axis;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.tree.CityTree;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

/**
 * What a map of a city needs to know about it.
 *
 * @param land what its island covers
 * @param things what else there is to see from above
 */
public record CityMap(
    String name, BlockRect land, BlockRect plaza, List<Street> streets, List<House> houses,
    List<Tree> trees, List<Thing> things, Relief relief) {
  public static final int GRASS = 0x7FB238;
  private static final int PAVED = 0xF7E9A3;
  private static final int BARE = 0x976D4D;
  private static final int WATER = 0x4040FF;

  /**
   * One folder.
   *
   * @param at its road, up to the one it leaves, so no two lie over each other
   * @param along whether it runs east to west
   * @param era the color of the era it is from
   * @param old its place among the city's streets, from 0 for the least worn to 100 for the most
   */
  public record Street(BlockRect at, boolean along, String name, int era, double old) {}

  /**
   * One file.
   *
   * @param height in blocks, or 0 for an empty file, which is only ground
   * @param color its icon's
   * @param age how long since the last edit, from 0 (just now) towards 100
   * @param old its place among the city's files, from 0 for the newest to 100 for the oldest
   * @param era the color of the era it is from
   */
  public record House(
      BlockRect at, int height, int color, String icon, double age, double old, int era) {
    public double x() {
      return (at.minX() + at.maxX()) / 2.0;
    }

    public double z() {
      return (at.minZ() + at.maxZ()) / 2.0;
    }

    double ground() {
      return (double) (at.maxX() - at.minX()) * (at.maxZ() - at.minZ());
    }
  }

  /** One commit. */
  public record Tree(BlockRect at, int color) {
    static Tree of(CityTree t, int color) {
      return new Tree(crown(t), color);
    }

    /** What a tree takes up on the map. */
    public static BlockRect crown(CityTree t) {
      int half = Math.max(1, (int) Math.round(t.width() / 2));
      return new BlockRect(t.x() - half, t.z() - half, t.x() + half + 1, t.z() + half + 1);
    }
  }

  /** What a thing is. */
  public enum Kind {
    WATER,
    FALLS,
    GATE,
    PORTAL,
    BENCH
  }

  /**
   * Something in the world that isn't a file, a folder or a commit.
   *
   * @param era the color of the era a gate is from, or 0
   */
  public record Thing(Kind kind, BlockRect at, int era) {
    public Thing(Kind kind, BlockRect at) {
      this(kind, at, 0);
    }
  }

  /**
   * @param land what its island covers
   * @param era the color of the era a building is from
   * @param leaves the color of a tree
   * @param road the color of the era a street is from
   * @param wear how worn a street is
   * @param relief the land it lies on
   */
  public static CityMap of(
      City city, BlockRect land, ToIntFunction<CityBuilding> era, ToIntFunction<CityTree> leaves,
      ToIntFunction<CityStreet> road, ToDoubleFunction<CityStreet> wear, List<Thing> things,
      Relief relief) {
    double[] worn = city.streets().stream().mapToDouble(wear).sorted().toArray();
    Map<String, CityStreet> byPath =
        city.streets().stream().collect(Collectors.toMap(CityStreet::path, s -> s));
    double[] ages = city.buildings().stream().mapToDouble(b -> b.age()).sorted().toArray();
    return new CityMap(
        city.name(),
        land,
        city.plaza(),
        city.streets().stream()
            .map(
                s ->
                    new Street(
                        road(s, byPath), s.axis() == Axis.X, s.name(), road.applyAsInt(s),
                        old(worn, wear.applyAsDouble(s))))
            .toList(),
        city.buildings().stream()
            .map(
                b ->
                    new House(
                        b.base(), b.lot() ? 0 : Math.max(1, b.height()),
                        BuildingColors.ofIcon(b.color()), b.icon(), b.age(),
                        old(ages, b.age()), era.applyAsInt(b)))
            .toList(),
        city.trees().stream().map(t -> Tree.of(t, leaves.applyAsInt(t))).toList(),
        things,
        relief);
  }

  private static BlockRect road(CityStreet s, Map<String, CityStreet> byPath) {
    CityStreet from = s.root() ? null : byPath.get(LayoutEngine.parentPath(s.path()));
    return from == null ? s.base() : s.base().upTo(from.base(), s.axis() == Axis.X);
  }

  /** Those as old as each other share a place, and one in between never makes the rest look alike. */
  static double old(double[] sorted, double age) {
    double first = place(sorted, sorted[0]);
    double last = place(sorted, sorted[sorted.length - 1]);
    return first == last ? 0 : 100 * (place(sorted, age) - first) / (last - first);
  }

  private static double place(double[] sorted, double age) {
    return (before(sorted, age) + before(sorted, Math.nextUp(age))) / 2.0;
  }

  /** How many are less than this. */
  private static int before(double[] sorted, double age) {
    int from = 0;
    int to = sorted.length;
    while (from < to) {
      int middle = (from + to) / 2;
      if (sorted[middle] < age) from = middle + 1;
      else to = middle;
    }
    return from;
  }

  /** Where the main street begins, at the edge of the plaza. */
  public Spot start() {
    boolean east = streets.stream().anyMatch(s -> s.along && s.at.grow(1).overlaps(plaza));
    return east
        ? new Spot(plaza.maxX(), (plaza.minZ() + plaza.maxZ()) / 2.0)
        : new Spot((plaza.minX() + plaza.maxX()) / 2.0, plaza.minZ());
  }

  public record Spot(double x, double z) {}

  /** The whole city as a square picture, north up, a row at a time, for a map of the game's own. */
  public int[] picture(int size, int empty) {
    int[] dots = new int[size * size];
    Arrays.fill(dots, empty);
    MapView view = MapView.whole(this, size);
    double dot = view.blocks() / size;
    for (int i = 0; i < dots.length; i++)
      if (relief.has(view.x() + (i % size + 0.5 - size / 2.0) * dot,
          view.z() + (i / size + 0.5 - size / 2.0) * dot)) dots[i] = GRASS;
    for (Thing t : things)
      if (t.kind == Kind.WATER) paint(dots, size, view, t.at, WATER);
    paint(dots, size, view, plaza, PAVED);
    for (Street s : streets) paint(dots, size, view, s.at, PAVED);
    for (House h : houses) paint(dots, size, view, h.at, h.height == 0 ? BARE : h.color);
    return dots;
  }

  private static void paint(int[] dots, int size, MapView view, BlockRect at, int color) {
    // At least a dot, so nothing in a big city goes missing.
    int left = (int) Math.round(view.x(at.minX()));
    int top = (int) Math.round(view.y(at.minZ()));
    int right = Math.max(left + 1, (int) Math.round(view.x(at.maxX())));
    int bottom = Math.max(top + 1, (int) Math.round(view.y(at.maxZ())));
    for (int y = Math.max(0, top); y < Math.min(size, bottom); y++)
      for (int x = Math.max(0, left); x < Math.min(size, right); x++) dots[y * size + x] = color;
  }
}
