package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalDouble;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AheadTest {
  /** A street from north to south, 6 wide and 100 long. */
  private static final BlockRect ROAD = new BlockRect(-3, 0, 3, 100);
  private static final double STEP = 0.05;
  private static final double FAR = 200;

  @ParameterizedTest
  @CsvSource({
    // From either end, from beside any part of it, and on it.
    "0, -20, 0, 20", "0, 120, 180, 20", "-50, 5, -90, 47", "-50, 95, -90, 47", "0, 50, 90, 0"
  })
  void isAsFarAsTheSpotYouFace(double x, double z, double yaw, double away) {
    assertEquals(away, Ahead.to(ROAD, x, z, yaw).orElseThrow(), 1e-6);
  }

  @ParameterizedTest
  @CsvSource({"0, -20, 180", "-50, 5, 90", "-50, -5, -90", "4, -20, 0"})
  void isNothingForWhatYouWouldWalkPast(double x, double z, double yaw) {
    assertTrue(Ahead.to(ROAD, x, z, yaw).isEmpty());
  }

  @Test
  void isWhereSomeoneWouldGetByWalking() {
    SplittableRandom luck = new SplittableRandom(7);
    int reached = 0;
    for (int i = 0; i < 3000; i++) {
      int left = luck.nextInt(-80, 80);
      int top = luck.nextInt(-80, 80);
      BlockRect ground =
          new BlockRect(left, top, left + luck.nextInt(3, 60), top + luck.nextInt(3, 60));
      double x = luck.nextDouble(-80, 80);
      double z = luck.nextDouble(-80, 80);
      double yaw = luck.nextDouble(-360, 360);
      OptionalDouble walked = walk(ground, x, z, yaw);
      OptionalDouble says = Ahead.to(ground, x, z, yaw);
      // Someone can step over the very tip of a corner.
      if (walked.isEmpty() && says.isPresent() && cutsCorner(ground, x, z, yaw, says)) continue;
      assertEquals(walked.isPresent(), says.isPresent(), ground + " from " + x + ", " + z);
      if (walked.isEmpty()) continue;
      assertEquals(walked.getAsDouble(), says.getAsDouble(), STEP + 1e-6);
      reached++;
    }
    assertTrue(reached > 300, "only got to " + reached);
  }

  private static OptionalDouble walk(BlockRect ground, double x, double z, double yaw) {
    for (int i = 0; i * STEP < 2 * FAR; i++)
      if (isThere(ground, x, z, yaw, i * STEP)) return OptionalDouble.of(i * STEP);
    return OptionalDouble.empty();
  }

  private static boolean cutsCorner(
      BlockRect ground, double x, double z, double yaw, OptionalDouble at) {
    return !isThere(ground, x, z, yaw, at.getAsDouble() + STEP);
  }

  private static boolean isThere(BlockRect ground, double x, double z, double yaw, double far) {
    double look = Math.toRadians(yaw);
    return Ahead.isOn(ground, x - Math.sin(look) * far, z + Math.cos(look) * far);
  }
}
