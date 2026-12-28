package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.render.WallSpace.Place;
import java.util.Arrays;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.Test;

class WallSpaceTest {
  private static final int OPEN = 15;
  private static final IntUnaryOperator SQUARE = w -> w;

  private static int[][] wall(int wide, int high, int depth) {
    int[][] out = new int[wide][high];
    for (int[] column : out) Arrays.fill(column, depth);
    return out;
  }

  @Test
  void aFlatWallGetsItInTheMiddleAndLow() {
    Place p = WallSpace.find(wall(30, 40, 2), OPEN, 20, w -> w / 2, 5, 1).orElseThrow();
    assertEquals(new Place(5, 5, 20, 10, 2), p);
  }

  @Test
  void nothingSticksThroughIt() {
    int[][] wall = wall(30, 40, 4);
    for (int x = 0; x < 30; x++) wall[x][20] = 1;
    Place p = WallSpace.find(wall, OPEN, 20, SQUARE, 5, 9).orElseThrow();
    assertEquals(1, p.depth());
  }

  @Test
  void itGetsSmallerToFitUnderARoof() {
    int[][] wall = wall(30, 40, 2);
    for (int[] column : wall) Arrays.fill(column, 15, 40, OPEN);
    Place p = WallSpace.find(wall, OPEN, 24, SQUARE, 5, 1).orElseThrow();
    assertTrue(p.high() < 24 && p.bottom() + p.high() < 18, p.toString());
    assertEquals(p.wide(), p.high());
  }

  @Test
  void itIsOnlyEverASizeItCanBe() {
    Place p =
        WallSpace.find(wall(30, 40, 0), OPEN, 20, w -> w % 7 == 0 ? w : 0, 0, 1).orElseThrow();
    assertEquals(14, p.wide());
  }

  @Test
  void itKeepsToTheSolidHalf() {
    int[][] wall = wall(30, 40, 0);
    for (int x = 15; x < 30; x++) Arrays.fill(wall[x], OPEN);
    Place p = WallSpace.find(wall, OPEN, 14, SQUARE, 0, 1).orElseThrow();
    assertTrue(p.left() + p.wide() <= 16, p.toString());
  }

  @Test
  void aRoofIsNoWall() {
    int[][] roof = wall(30, 12, 0);
    for (int[] column : roof) for (int y = 0; y < 12; y++) column[y] = y;
    IntUnaryOperator notTiny = w -> w < 4 ? 0 : w;
    assertTrue(WallSpace.find(roof, OPEN, 20, notTiny, 0, 1.5).isEmpty());
  }

  @Test
  void openAirHasNoRoom() {
    int[][] pillars = wall(30, 40, OPEN);
    for (int x = 0; x < 30; x += 5) Arrays.fill(pillars[x], 0);
    IntUnaryOperator notSmall = w -> w < 3 ? 0 : w;
    assertTrue(WallSpace.find(pillars, OPEN, 20, notSmall, 0, 0.5).isEmpty());
    assertTrue(WallSpace.find(wall(30, 4, 0), OPEN, 20, SQUARE, 4, 1).isEmpty());
  }
}
