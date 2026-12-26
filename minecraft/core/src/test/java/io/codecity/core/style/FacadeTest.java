package io.codecity.core.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FacadeTest {
  private static CityBuilding building(String path, int width) {
    return new CityBuilding(
        path, new BlockRect(0, 0, width, width), 40, Facing.SOUTH, "wall", "trim", "document", false);
  }

  private static Facade facade(String path, double created, double modified) {
    return new Facade(
        building(path, 24),
        new BuildingLook(Style.VICTORIAN, Condition.PRISTINE, created, modified, 0));
  }

  private static List<Pane> panes(Facade f) {
    List<Pane> out = new ArrayList<>();
    for (Facing side : Facing.values()) {
      for (int floor = 0; floor < 10; floor++) {
        for (int c = 0; c < f.columns(side); c++) out.add(f.pane(side, c, floor));
      }
    }
    return out;
  }

  private static Map<Pane, Integer> count(double created, double modified) {
    Map<Pane, Integer> counts = new EnumMap<>(Pane.class);
    for (Pane p : Pane.values()) counts.put(p, 0);
    for (int i = 0; i < 2000; i++) {
      for (Pane p : panes(facade("src/file" + i + ".ts", created, modified))) {
        counts.merge(p, 1, Integer::sum);
      }
    }
    return counts;
  }

  private static double missing(double modified) {
    Map<Pane, Integer> n = count(0, modified);
    double cells = n.values().stream().mapToInt(i -> i).sum() - n.get(Pane.NONE);
    return n.get(Pane.MISSING) / cells;
  }

  private static double lit(double modified) {
    Map<Pane, Integer> n = count(0, modified);
    return n.get(Pane.LIT) / (double) (n.get(Pane.LIT) + n.get(Pane.UNLIT));
  }

  @Test
  void conditionSteps() {
    assertEquals(Condition.PRISTINE, Condition.of(0.6));
    assertEquals(Condition.LIVED_IN, Condition.of(0.59));
    assertEquals(Condition.WORN, Condition.of(0.39));
    assertEquals(Condition.ABANDONED, Condition.of(0.24));
  }

  @Test
  void columnsFollowWidth() {
    int[][] expected = {{4, 1}, {8, 2}, {16, 5}, {24, 8}, {32, 8}};
    for (int[] e : expected) {
      Facade f =
          new Facade(
              building("a", e[0]),
              new BuildingLook(Style.VICTORIAN, Condition.PRISTINE, 0, 0, 0));
      for (Facing side : Facing.values()) assertEquals(e[1], f.columns(side), "width " + e[0]);
    }
  }

  @Test
  void noWindowsBesideTheDoor() {
    for (int i = 0; i < 50; i++) {
      Facade f = facade("f" + i, 0.5, 0.5);
      for (Facing side : Facing.values()) {
        for (int c = 0; c < f.columns(side); c++) {
          assertEquals(side == Facing.SOUTH, f.pane(side, c, 0) == Pane.NONE);
          assertNotEquals(Pane.NONE, f.pane(side, c, 1));
        }
      }
    }
  }

  @Test
  void missingFollowsLastEdit() {
    assertEquals(0.25, missing(0), 0.02);
    assertEquals(0.75, missing(1), 0.02);
  }

  @Test
  void litFollowsLastEdit() {
    assertEquals(1, lit(0));
    assertEquals(0.25, lit(0.5), 0.02);
    assertEquals(0, lit(1));
  }

  @Test
  void oldFilesGlowAmber() {
    assertEquals(0, count(0.49, 0).get(Pane.LIT_AMBER));
    assertTrue(count(0.49, 0).get(Pane.LIT) > 0);
    assertEquals(0, count(0.5, 0).get(Pane.LIT));
    assertTrue(count(0.5, 0).get(Pane.LIT_AMBER) > 0);
  }

  @Test
  void grimeFollowsCreation() {
    assertEquals(0, grimy(0));
    assertEquals(0.55, grimy(1), 0.03);
  }

  private static double grimy(double created) {
    int grimy = 0;
    int bands = 0;
    for (int i = 0; i < 500; i++) {
      Facade f = facade("g" + i, created, 0);
      for (Facing side : Facing.values()) {
        for (int along = 0; along < 24; along++, bands++) if (f.grime(side, along) > 0) grimy++;
      }
    }
    return grimy / (double) bands;
  }

  @Test
  void samePathSameFacade() {
    assertEquals(panes(facade("a/b.ts", 0.5, 0.5)), panes(facade("a/b.ts", 0.5, 0.5)));
    assertNotEquals(panes(facade("a/b.ts", 0.5, 0.5)), panes(facade("a/c.ts", 0.5, 0.5)));
  }
}
