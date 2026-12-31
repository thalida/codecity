package io.codecity.core.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

  /**
   * A street's name around a spot in the city, reading upwards if it's turned.
   *
   * @param high how tall it is on the map
   * @param on what it takes up on the map it was picked for
   */
  public record Name(String text, double x, double z, double high, boolean turned, Box on) {}

  public static MapView whole(CityMap city, double size) {
    BlockRect r = city.land();
    double across = Math.max(r.maxX() - r.minX(), r.maxZ() - r.minZ());
    return new MapView((r.minX() + r.maxX()) / 2.0, (r.minZ() + r.maxZ()) / 2.0, across, size);
  }

  /**
   * So many times closer, with what is at a spot on the map staying there. It never gets closer than
   * least, and all the way out it is all of the city again, wherever it was before.
   */
  public MapView closer(double times, double atX, double atY, double least, MapView all) {
    double across = Math.clamp(blocks / times, Math.min(least, all.blocks), all.blocks);
    if (across == all.blocks) return all;
    double less = blocks - across;
    return new MapView(
            x + (atX / size - 0.5) * less, z + (atY / size - 0.5) * less, across, size)
        .within(all);
  }

  /** Slid along by so much of the map, with some of the city always in its middle. */
  public MapView slid(double right, double down, MapView all) {
    return new MapView(x - right / size * blocks, z - down / size * blocks, blocks, size)
        .within(all);
  }

  private MapView within(MapView all) {
    double spare = all.blocks / 2;
    return new MapView(
        Math.clamp(x, all.x - spare, all.x + spare), Math.clamp(z, all.z - spare, all.z + spare),
        Math.min(blocks, all.blocks), size);
  }

  /** As many blocks across, or all of the city where there are no more. */
  public MapView out(double across, MapView all) {
    double more = all.blocks - blocks;
    if (more <= 0) return this;
    double by = Math.clamp((across - blocks) / more, 0, 1);
    // Sliding over as it grows, what was in the middle stays on the map all the way.
    return new MapView(x + (all.x - x) * by, z + (all.z - z) * by, blocks + more * by, size);
  }

  /** How far in it is between two others, from 0 for the wide one to 1 for the close one. */
  public double near(double wide, double close) {
    if (close >= wide) return 0;
    return Math.clamp(Math.log(wide / blocks) / Math.log(wide / close), 0, 1);
  }

  public double x(double blockX) {
    return ((blockX - x) / blocks + 0.5) * size;
  }

  public double y(double blockZ) {
    return ((blockZ - z) / blocks + 0.5) * size;
  }

  /** Which block is at a spot on the map, from west to east. */
  public double blockX(double at) {
    return x + (at / size - 0.5) * blocks;
  }

  /** The same from north to south. */
  public double blockZ(double at) {
    return z + (at / size - 0.5) * blocks;
  }

  /** The part of some ground that's on the map, if any is. */
  public Optional<Box> of(BlockRect r) {
    Box b =
        new Box(
            Math.max(0, x(r.minX())), Math.max(0, y(r.minZ())),
            Math.min(size, x(r.maxX())), Math.min(size, y(r.maxZ())));
    return b.left < b.right && b.top < b.bottom ? Optional.of(b) : Optional.empty();
  }

  /** Some ground on the map, even where that is past its edges. */
  private Box all(BlockRect r) {
    return new Box(x(r.minX()), y(r.minZ()), x(r.maxX()), y(r.maxZ()));
  }

  /**
   * How much of something that is this far to each side of a spot is on the map: 1 for all of it, and
   * 0 once its middle is at the edge.
   */
  public double within(double x, double y, double half) {
    double edge = Math.min(Math.min(x, size - x), Math.min(y, size - y));
    return Math.clamp(edge / half, 0, 1);
  }

  /**
   * As many names as fit in the whole city without touching, the widest streets' first. Where they
   * go doesn't depend on which part of the city is on the map, so they stay put as it moves. A long
   * street has its name once for every map's width of it.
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
    Taken taken = new Taken(size / 10);
    for (CityMap.Street s : streets.stream().sorted(WIDEST_FIRST).toList()) {
      Box on = all(s.at());
      int road = s.along() ? tall(s.at()) : wide(s.at());
      double long_ = s.along() ? on.right - on.left : on.bottom - on.top;
      int times = (int) Math.max(1, Math.round(long_ / size));
      double part = long_ / times;
      double wide = width.applyAsDouble(s.name());
      double height = Math.clamp(road / blocks * size * WITHIN, Math.min(usual, most), most);
      height = Math.min(height, part / wide);
      if (height < least) continue;
      double half = wide * height / 2;
      double across = s.along() ? (on.top + on.bottom) / 2 : (on.left + on.right) / 2;
      for (int i = 0; i < times; i++) {
        double from = (s.along() ? on.left : on.top) + i * part + half;
        for (double spot : SPOTS) {
          double at = from + (part - 2 * half) * spot;
          Box box =
              s.along()
                  ? new Box(at - half, across - height / 2, at + half, across + height / 2)
                  : new Box(across - height / 2, at - half, across + height / 2, at + half);
          if (!taken.take(box)) continue;
          double x = s.along() ? at : across;
          double y = s.along() ? across : at;
          names.add(new Name(s.name(), blockX(x), blockZ(y), height, !s.along(), box));
          break;
        }
      }
    }
    return names;
  }

  /** What is taken so far, by where it is, as a big city has too much to try one by one. */
  private static final class Taken {
    private record Cell(int x, int y) {}

    private final Map<Cell, List<Box>> near = new HashMap<>();
    private final double cell;

    Taken(double cell) {
      this.cell = cell;
    }

    /** Whether it was still free. */
    boolean take(Box b) {
      List<Cell> on = new ArrayList<>();
      for (int x = at(b.left); x <= at(b.right); x++)
        for (int y = at(b.top); y <= at(b.bottom); y++) on.add(new Cell(x, y));
      for (Cell c : on)
        if (near.getOrDefault(c, List.of()).stream().anyMatch(b::overlaps)) return false;
      on.forEach(c -> near.computeIfAbsent(c, k -> new ArrayList<>()).add(b));
      return true;
    }

    private int at(double x) {
      return (int) Math.floor(x / cell);
    }
  }

  /** A file's icon, half as wide as this to each side of its middle. */
  public record Icon(CityMap.House house, double half) {}

  /**
   * As many icons as fit in the whole city without touching each other or a name, the biggest
   * buildings' first. Like the names, they don't depend on what is on the map.
   *
   * @param most how wide one can get
   * @param over how wide it is at least, even where its building is narrower
   * @param least a building narrower than this has none, unless icons are wider than that anyway
   * @param up how far north of its ground a building's roof is drawn
   */
  public List<Icon> icons(
      List<CityMap.House> biggestFirst, double most, double over, double least,
      List<Name> names, ToDoubleFunction<CityMap.House> up) {
    List<Icon> icons = new ArrayList<>();
    Taken taken = new Taken(Math.max(most, over));
    names.forEach(n -> taken.take(n.on));
    for (CityMap.House h : biggestFirst) {
      double wide = wide(h.at()) / blocks * size;
      double half = Math.max(over, Math.min(most, wide * ON_ROOF)) / 2;
      if (h.height() == 0 || wide < least && over < least) continue;
      double x = x(h.x());
      double y = y(h.z()) - up.applyAsDouble(h);
      if (taken.take(new Box(x - half, y - half, x + half, y + half))) icons.add(new Icon(h, half));
    }
    return icons;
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
