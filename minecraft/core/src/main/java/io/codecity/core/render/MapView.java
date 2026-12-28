package io.codecity.core.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * The part of a city a map shows, north up.
 *
 * @param x the block in its middle
 * @param z the block in its middle
 * @param blocks how many blocks across it is
 * @param size how big the map itself is
 */
public record MapView(double x, double z, double blocks, double size) {
  /** Where along a street its name can go: the middle, or else nearer an end. */
  private static final double[] SPOTS = {0.5, 0.25, 0.75};

  /** A place on the map, in the map's own measure. */
  public record Box(double left, double top, double right, double bottom) {
    private boolean overlaps(Box o) {
      return left < o.right && right > o.left && top < o.bottom && bottom > o.top;
    }
  }

  /** How much of a street's width its name takes, so there is street on both sides of it. */
  private static final double WITHIN = 0.8;

  /** How much of a roof its icon covers. */
  private static final double ON_ROOF = 0.6;

  /** A street's name around its middle, reading upwards if it's turned. */
  public record Name(String text, double x, double y, double high, boolean turned, Box on) {}

  public static MapView whole(CityMap city, double size) {
    BlockRect r = city.land();
    double across = Math.max(r.maxX() - r.minX(), r.maxZ() - r.minZ());
    return new MapView((r.minX() + r.maxX()) / 2.0, (r.minZ() + r.maxZ()) / 2.0, across, size);
  }

  /** Part of the way to another view, from 0 to 1. Every step in or out looks as big as the last. */
  public MapView towards(MapView o, double by) {
    if (by <= 0) return this;
    if (by >= 1) return o;
    double across = blocks * Math.pow(o.blocks / blocks, by);
    // The middle keeps up with the zoom, or it would rush past while still close.
    double moved = Math.abs(o.blocks - blocks) < 1 ? by : (across - blocks) / (o.blocks - blocks);
    return new MapView(x + (o.x - x) * moved, z + (o.z - z) * moved, across, size);
  }

  /** As many blocks across, or all of the city where there are no more. */
  public MapView out(double across, MapView all) {
    double more = all.blocks - blocks;
    if (more <= 0) return this;
    double by = Math.clamp((across - blocks) / more, 0, 1);
    // Sliding over as it grows, what was in the middle stays on the map all the way.
    return new MapView(x + (all.x - x) * by, z + (all.z - z) * by, blocks + more * by, size);
  }

  public double x(double blockX) {
    return ((blockX - x) / blocks + 0.5) * size;
  }

  public double y(double blockZ) {
    return ((blockZ - z) / blocks + 0.5) * size;
  }

  /** The part of some ground that's on the map, if any is. */
  public Optional<Box> of(BlockRect r) {
    Box b =
        new Box(
            Math.max(0, x(r.minX())), Math.max(0, y(r.minZ())),
            Math.min(size, x(r.maxX())), Math.min(size, y(r.maxZ())));
    return b.left < b.right && b.top < b.bottom ? Optional.of(b) : Optional.empty();
  }

  /**
   * As many names as fit without touching, the widest streets' first. A name longer than the part of
   * its street on the map gets smaller, as it would look like another street's.
   *
   * @param most how tall a name is where its street is wide enough to hold it
   * @param usual how tall it is at least where its street is long enough, even if that's narrower
   * @param least a name that would have to be smaller is left out
   * @param width how wide a name is when it's 1 tall
   */
  public List<Name> names(
      List<CityMap.Street> streets, double most, double usual, double least,
      ToDoubleFunction<String> width) {
    List<Name> names = new ArrayList<>();
    List<Box> taken = new ArrayList<>();
    for (CityMap.Street s : streets.stream().sorted(WIDEST_FIRST).toList()) {
      Box on = of(s.at()).orElse(null);
      if (on == null) continue;
      int road = s.along() ? tall(s.at()) : wide(s.at());
      double long_ = s.along() ? on.right - on.left : on.bottom - on.top;
      double wide = width.applyAsDouble(s.name());
      double height = Math.clamp(road / blocks * size * WITHIN, Math.min(usual, most), most);
      height = Math.min(height, long_ / wide);
      if (height < least) continue;
      double half = wide * height / 2;
      double from = (s.along() ? on.left : on.top) + half;
      double to = (s.along() ? on.right : on.bottom) - half;
      double across = s.along() ? (on.top + on.bottom) / 2 : (on.left + on.right) / 2;
      if (from > to || across < height / 2 || across > size - height / 2) continue;
      for (double spot : SPOTS) {
        double at = from + (to - from) * spot;
        Box box =
            s.along()
                ? new Box(at - half, across - height / 2, at + half, across + height / 2)
                : new Box(across - height / 2, at - half, across + height / 2, at + half);
        if (taken.stream().anyMatch(box::overlaps)) continue;
        taken.add(box);
        names.add(
            new Name(
                s.name(), s.along() ? at : across, s.along() ? across : at, height, !s.along(), box));
        break;
      }
    }
    return names;
  }

  /** A file's icon, around its middle. */
  public record Icon(CityMap.House house, double x, double y, double half) {}

  /**
   * As many icons as fit without touching each other or a name, the biggest buildings' first.
   *
   * @param most how wide one can get
   * @param over how wide it is at least, even where its building is narrower
   * @param least a building narrower than this has none, unless icons are wider than that anyway
   * @param up how far north of its ground a building's roof is drawn
   */
  public List<Icon> icons(
      List<CityMap.House> biggestFirst, double most, double over, double least,
      List<Box> taken, ToDoubleFunction<CityMap.House> up) {
    List<Icon> icons = new ArrayList<>();
    double cell = Math.max(most, over);
    int cells = (int) Math.ceil(size / cell) + 2;
    List<List<Box>> near = new ArrayList<>();
    for (int i = 0; i < cells * cells; i++) near.add(new ArrayList<>());
    for (CityMap.House h : biggestFirst) {
      double wide = wide(h.at()) / blocks * size;
      double half = Math.max(over, Math.min(most, wide * ON_ROOF)) / 2;
      double x = x(h.x());
      double y = y(h.z());
      if (h.height() == 0 || wide < least && over < least) continue;
      if (x < half || y < half || x > size - half || y > size - half) continue;
      y -= up.applyAsDouble(h);
      Box box = new Box(x - half, y - half, x + half, y + half);
      int column = (int) (x / cell) + 1;
      int row = (int) (Math.max(0, y) / cell) + 1;
      if (taken.stream().anyMatch(box::overlaps) || touches(near, cells, column, row, box))
        continue;
      near.get(row * cells + column).add(box);
      icons.add(new Icon(h, x, y, half));
    }
    return icons;
  }

  /** Only the cells around its own can have one that reaches it. */
  private static boolean touches(
      List<List<Box>> near, int cells, int column, int row, Box box) {
    for (int r = Math.max(0, row - 1); r <= Math.min(cells - 1, row + 1); r++)
      for (int c = Math.max(0, column - 1); c <= Math.min(cells - 1, column + 1); c++)
        if (near.get(r * cells + c).stream().anyMatch(box::overlaps)) return true;
    return false;
  }

  public static List<CityMap.House> biggestFirst(CityMap city) {
    return city.houses().stream()
        .sorted(Comparator.comparingDouble(CityMap.House::ground).reversed())
        .toList();
  }

  private static final Comparator<CityMap.Street> WIDEST_FIRST =
      Comparator.<CityMap.Street>comparingInt(s -> s.along() ? tall(s.at()) : wide(s.at()))
          .thenComparingInt(s -> s.along() ? wide(s.at()) : tall(s.at()))
          .reversed();

  private static int wide(BlockRect r) {
    return r.maxX() - r.minX();
  }

  private static int tall(BlockRect r) {
    return r.maxZ() - r.minZ();
  }
}
