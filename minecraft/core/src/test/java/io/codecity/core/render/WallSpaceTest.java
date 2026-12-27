package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.render.WallSpace.Place;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class WallSpaceTest {
  private static final int OPEN = 15;

  private static int[][] wall(int wide, int high, int depth) {
    int[][] out = new int[wide][high];
    for (int[] column : out) Arrays.fill(column, depth);
    return out;
  }

  @Test
  void aFlatWallGetsItInTheMiddleAndLow() {
    Place p = WallSpace.find(wall(30, 40, 2), OPEN, 20, 0.5, 5, 1).orElseThrow();
    assertEquals(new Place(5, 5, 20, 10, 2), p);
  }

  @Test
  void nothingSticksThroughIt() {
    int[][] wall = wall(30, 40, 4);
    for (int x = 0; x < 30; x++) wall[x][20] = 1;
    Place p = WallSpace.find(wall, OPEN, 20, 1.2, 5, 9).orElseThrow();
    assertEquals(1, p.depth());
  }

  @Test
  void itGetsSmallerToFitUnderARoof() {
    int[][] wall = wall(30, 40, 2);
    for (int[] column : wall) Arrays.fill(column, 15, 40, OPEN);
    Place p = WallSpace.find(wall, OPEN, 24, 1, 5, 1).orElseThrow();
    assertTrue(p.high() > 7 && p.bottom() + p.high() < 18, p.toString());
    assertEquals(p.wide(), p.high());
  }

  @Test
  void itKeepsToTheSolidHalf() {
    int[][] wall = wall(30, 40, 0);
    for (int x = 15; x < 30; x++) Arrays.fill(wall[x], OPEN);
    Place p = WallSpace.find(wall, OPEN, 14, 1, 0, 1).orElseThrow();
    assertTrue(p.left() + p.wide() <= 16, p.toString());
  }

  @Test
  void openAirHasNoRoom() {
    int[][] pillars = wall(30, 40, OPEN);
    for (int x = 0; x < 30; x += 5) Arrays.fill(pillars[x], 0);
    assertTrue(WallSpace.find(pillars, OPEN, 20, 1, 0, 1).isEmpty());
    assertTrue(WallSpace.find(wall(30, 4, 0), OPEN, 20, 1, 4, 1).isEmpty());
  }
}
