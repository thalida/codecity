package io.codecity.core.render;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;

/** The pieces of ground that together are one place, its main one first. */
public record Grounds(List<BlockRect> parts) {
  public static Grounds of(BlockRect... parts) {
    return new Grounds(List.of(parts));
  }

  public BlockRect main() {
    return parts.getFirst();
  }

  /** Whether someone is on any of it, at any height. */
  public boolean isOn(double x, double z) {
    return parts.stream().anyMatch(r -> Ahead.isOn(r, x, z));
  }

  /** The part that is closest to someone. */
  public BlockRect closest(double x, double z) {
    return parts.stream().min(Comparator.comparingDouble(r -> away(r, x, z))).orElseThrow();
  }

  /** How many blocks it is to the closest bit of it, or 0 for someone on it. */
  public double away(double x, double z) {
    return away(closest(x, z), x, z);
  }

  private static double away(BlockRect r, double x, double z) {
    return Math.hypot(
        x - Math.clamp(x, r.minX(), r.maxX()), z - Math.clamp(z, r.minZ(), r.maxZ()));
  }

  /** How far it is straight ahead, as {@link Ahead#to} has it for one piece of ground. */
  public OptionalDouble ahead(double x, double z, double yaw) {
    return parts.stream()
        .map(r -> Ahead.to(r, x, z, yaw))
        .filter(OptionalDouble::isPresent)
        .mapToDouble(OptionalDouble::getAsDouble)
        .min();
  }
}
