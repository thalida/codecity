package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.render.NameSpot.Look;
import io.codecity.core.render.NameSpot.Walls;
import org.junit.jupiter.api.Test;

class NameSpotTest {
  private static final Walls WALLS = new Walls(new BlockRect(0, 0, 20, 10), 2, 30);

  private static NameSpot from(double x, double y, double z, double toX, double toY, double toZ) {
    double length = Math.sqrt(Math.pow(toX - x, 2) + Math.pow(toY - y, 2) + Math.pow(toZ - z, 2));
    return NameSpot.of(
        WALLS,
        new Look(x, y, z, (toX - x) / length, (toY - y) / length, (toZ - z) / length), 3, 0);
  }

  @Test
  void isWhereSomeoneLooksOnTheSideTheySee() {
    assertEquals(new NameSpot(10, 8, 0), rounded(from(10, 8, -20, 10, 8, 5)));
    assertEquals(new NameSpot(20, 8, 5), rounded(from(50, 8, 5, 10, 8, 5)));
    assertEquals(new NameSpot(14, 12, 10), rounded(from(14, 2, 20, 14, 12, 10)));
  }

  @Test
  void staysOnTheWall() {
    // It goes no lower than by the door, and no higher than the roof.
    assertEquals(new NameSpot(10, 2, 0), rounded(from(10, 1, -20, 10, 1, 5)));
    assertEquals(new NameSpot(10, 30, 0), rounded(from(10, 45, -20, 10, 45, 5)));
  }

  @Test
  void neverSticksOutPastACorner() {
    for (double toX = 0.5; toX < 20; toX += 0.5)
      for (double eyeX : new double[] {-30, 5, 19.5, 45}) {
        NameSpot at = from(eyeX, 8, -20, toX, 8, 5);
        double far = Math.hypot(at.x() - eyeX, at.z() + 20);
        double asideX = -(at.z() + 20) / far;
        double asideZ = (at.x() - eyeX) / far;
        for (int side : new int[] {-3, 3}) {
          double yaw =
              Heading.turn(at.x() + side * asideX - eyeX, at.z() + side * asideZ + 20, 0);
          // Not quite all of it, as a name is a bit farther away than the look at it was.
          double inside = Heading.turn(at.x() - eyeX, at.z() + 20, 0) * 0.15 + yaw * 0.85;
          assertTrue(Ahead.to(WALLS.ground(), eyeX, -20, inside).isPresent(), eyeX + " " + toX);
        }
      }
  }

  @Test
  void isNowhereForWhoLooksPastItOrStandsThere() {
    assertNull(from(10, 8, -20, 60, 8, 5));
    assertNull(from(10, 8, -20, 10, 8, -40));
    assertNull(from(10, 8, 5, 10, 8, 50));
  }

  private static NameSpot rounded(NameSpot at) {
    return new NameSpot(round(at.x()), round(at.y()), round(at.z()));
  }

  private static double round(double x) {
    return Math.rint(x * 1e6) / 1e6;
  }
}
