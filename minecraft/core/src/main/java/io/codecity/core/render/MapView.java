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

  /** A street's name around its middle, reading upwards if it's turned. */
  public record Name(String text, double x, double y, boolean turned) {}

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
   * its street on the map is left out, as it would look like another street's.
   *
   * @param height how tall the names are
   * @param width how wide a name is at that height
   */
  public List<Name> names(
      List<CityMap.Street> streets, double height, ToDoubleFunction<String> width) {
    List<Name> names = new ArrayList<>();
    List<Box> taken = new ArrayList<>();
    for (CityMap.Street s : streets.stream().sorted(WIDEST_FIRST).toList()) {
      Box on = of(s.at()).orElse(null);
      if (on == null) continue;
      double half = width.applyAsDouble(s.name()) / 2;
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
            new Name(s.name(), s.along() ? at : across, s.along() ? across : at, !s.along()));
        break;
      }
    }
    return names;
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
