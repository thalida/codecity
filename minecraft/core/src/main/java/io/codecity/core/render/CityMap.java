package io.codecity.core.render;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.City;
import io.codecity.core.layout.Axis;
import java.util.Arrays;
import java.util.List;

/**
 * What a map of a city needs to know about it.
 *
 * @param land the city's own ground. Past it are the plains.
 */
public record CityMap(
    String name, BlockRect land, BlockRect plaza, List<Street> streets, List<House> houses) {
  public static final int GRASS = 0x7FB238;
  private static final int PAVED = 0xF7E9A3;
  private static final int BARE = 0x976D4D;

  /**
   * @param along whether it runs east to west
   */
  public record Street(BlockRect at, boolean along, String name) {}

  /**
   * One file.
   *
   * @param height in blocks, or 0 for an empty file, which is only ground
   * @param color its icon's
   * @param age how long since the last edit, from 0 (just now) towards 100
   * @param old its place among the city's files, from 0 for the newest to 100 for the oldest
   */
  public record House(
      BlockRect at, int height, int color, String icon, double age, double old) {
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

  public static CityMap of(City city) {
    double[] ages = city.buildings().stream().mapToDouble(b -> b.age()).sorted().toArray();
    return new CityMap(
        city.name(),
        CityRenderer.land(city),
        city.plaza(),
        city.streets().stream()
            .map(s -> new Street(s.base(), s.axis() == Axis.X, s.name()))
            .toList(),
        city.buildings().stream()
            .map(
                b ->
                    new House(
                        b.base(), b.lot() ? 0 : Math.max(1, b.height()),
                        BuildingColors.ofIcon(b.color()), b.icon(), b.age(),
                        old(ages, b.age())))
            .toList());
  }

  /** Files as old as each other share a place, and one in between never makes the rest look alike. */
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

  /** The whole city as a square picture, north up, a row at a time. */
  public int[] picture(int size, int empty) {
    int[] dots = new int[size * size];
    Arrays.fill(dots, empty);
    MapView view = MapView.whole(this, size);
    paint(dots, size, view, land, GRASS);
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
