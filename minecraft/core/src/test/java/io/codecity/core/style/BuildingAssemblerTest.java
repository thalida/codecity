package io.codecity.core.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.ColorStep;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@Execution(ExecutionMode.CONCURRENT)
class BuildingAssemblerTest {
  private static final int[] WIDTHS = {4, 5, 6, 7, 8, 11, 16, 24, 32};
  private static final int[] FLOORS = {1, 2, 3, 10, 30, 64};

  private record Spot(int x, int y, int z) {}

  private record Shape(CityBuilding b, BuildingLook look, BuildingModel m) {
    @Override
    public String toString() {
      return look + " " + b;
    }
  }

  private static Shape shape(
      String path, Style style, Condition condition, int width, int depth, int floors, Facing door) {
    double age = condition.ordinal() / 3.0;
    ColorStep step =
        condition == Condition.PRISTINE
            ? ColorStep.VIVID
            : condition == Condition.ABANDONED ? ColorStep.FADED : ColorStep.MUTED;
    CityBuilding b =
        new CityBuilding(
            path,
            new BlockRect(-3, 5, -3 + width, 5 + depth),
            floors * 4,
            door,
            BuildingColors.ofFamily(7, step),
            BuildingColors.ofFamily(7, ColorStep.VIVID),
            "document",
            false);
    BuildingLook look = new BuildingLook(style, condition, age, age, 7);
    return new Shape(b, look, BuildingAssembler.build(b, look));
  }

  private static Shape medium(String path, Style style, Condition condition) {
    return shape(path, style, condition, 16, 16, 10, Facing.SOUTH);
  }

  private static void everyShape(Style style, BiConsumer<String, Shape> check) {
    int i = 0;
    for (int width : WIDTHS) {
      for (int floors : FLOORS) {
        for (Condition condition : Condition.values()) {
          Facing door = Facing.values()[i++ % 4];
          Shape s = shape("p" + i, style, condition, width, width, floors, door);
          check.accept(s.toString(), s);
        }
      }
    }
  }

  @ParameterizedTest
  @EnumSource
  void staysInItsBounds(Style style) {
    everyShape(
        style,
        (name, s) -> {
          assertEquals(s.b.base().grow(1), s.m.area(), name);
          int[] top = {0};
          s.m.render(
              new BlockRect(-100, -100, 100, 100),
              (x, y, z, block) -> {
                assertTrue(s.m.area().contains(x, z) && y >= 1 && y <= s.b.height(), name);
                top[0] = Math.max(top[0], y);
              });
          assertEquals(s.b.height(), top[0], name);
        });
  }

  @ParameterizedTest
  @EnumSource
  void nothingFloats(Style style) {
    everyShape(
        style,
        (name, s) -> {
          Map<Spot, String> all = blocks(s);
          Set<Spot> held = new HashSet<>();
          ArrayDeque<Spot> next = new ArrayDeque<>();
          for (Spot p : all.keySet()) if (p.y == 1 && held.add(p)) next.add(p);
          while (!next.isEmpty()) {
            for (Spot p : around(next.poll())) if (all.containsKey(p) && held.add(p)) next.add(p);
          }
          for (Map.Entry<Spot, String> e : all.entrySet()) {
            assertTrue(held.contains(e.getKey()), name + ": " + e);
          }
        });
  }

  @ParameterizedTest
  @EnumSource
  void noGapsInWalls(Style style) {
    everyShape(
        style,
        (name, s) -> {
          Map<Spot, String> all = blocks(s);
          BlockRect area = s.m.area().grow(1);
          Spot start = new Spot(area.minX(), 1, area.minZ());
          Set<Spot> air = new HashSet<>(Set.of(start));
          ArrayDeque<Spot> next = new ArrayDeque<>(air);
          while (!next.isEmpty()) {
            for (Spot p : around(next.poll())) {
              if (area.contains(p.x, p.z)
                  && p.y >= 1
                  && p.y <= s.b.height() + 1
                  && !solid(all.get(p))
                  && air.add(p)) next.add(p);
            }
          }
          // The middle of every floor below the roof is a room.
          BlockRect in = s.b.base();
          for (int f = 0; f < Math.max(1, s.b.height() / 8); f++) {
            Spot room = new Spot((in.minX() + in.maxX()) / 2, f * 4 + 2, (in.minZ() + in.maxZ()) / 2);
            assertFalse(solid(all.get(room)), name + " is filled in at floor " + f);
            assertFalse(air.contains(room), name + " is open at floor " + f);
          }
        });
  }

  private static boolean solid(String block) {
    return block != null && !block.matches(".*(vine|cobweb|carpet|litter|trapdoor|lichen).*");
  }

  @ParameterizedTest
  @EnumSource
  void doorIsUsable(Style style) {
    everyShape(
        style,
        (name, s) -> {
          Map<Spot, String> all = blocks(s);
          List<Spot> lower = new ArrayList<>();
          all.forEach(
              (p, block) -> {
                if (block.contains("_door[") && block.contains("half=lower")) lower.add(p);
              });
          assertTrue(lower.size() == 1 || lower.size() == 2, name + ": " + lower);
          int dx = s.b.door() == Facing.EAST ? 1 : s.b.door() == Facing.WEST ? -1 : 0;
          int dz = s.b.door() == Facing.SOUTH ? 1 : s.b.door() == Facing.NORTH ? -1 : 0;
          for (Spot p : lower) {
            assertEquals(1, p.y, name);
            assertTrue(all.get(new Spot(p.x, 2, p.z)).contains("half=upper"), name);
            for (int step : new int[] {-2, -1, 1, 2}) {
              for (int y = 1; y <= 2; y++) {
                String there = all.get(new Spot(p.x + dx * step, y, p.z + dz * step));
                boolean floorLitter = y == 1 && there != null && there.contains("leaf_litter");
                boolean wall = step == -2 && s.b.base().maxX() - s.b.base().minX() < 5;
                assertTrue(there == null || floorLitter || wall, name + ": " + there);
              }
            }
          }
        });
  }

  @ParameterizedTest
  @EnumSource
  void windowsMatchTheFacade(Style style) {
    for (int i = 0; i < 40; i++) {
      Shape s = shape("w" + i, style, Condition.LIVED_IN, 8, 8, 10, Facing.SOUTH);
      Facade facade = new Facade(s.b, s.look);
      for (Facing side : Facing.values()) {
        for (int floor = 1; floor < 6; floor++) {
          int glass = 0;
          int lights = 0;
          for (int along = 0; along < 8; along++) {
            Spot wall = wall(s.b, side, along, floor * 4 + 2, 0);
            Spot behind = wall(s.b, side, along, floor * 4 + 2, -1);
            if (isGlass(s.m.get(wall.x, wall.y, wall.z))) glass++;
            if (isLight(s.m.get(behind.x, behind.y, behind.z)) && along > 1 && along < 6) lights++;
          }
          int panes = 0;
          for (int c = 0; c < 2; c++) if (facade.pane(side, c, floor).isGlass()) panes++;
          assertEquals(panes > 0, glass > 0, s + " " + side + floor);
          assertTrue(glass >= panes && glass <= panes * 2, s + " " + side + floor);
          boolean lit = facade.pane(side, 0, floor).isLit() || facade.pane(side, 1, floor).isLit();
          if (lit) assertTrue(lights > 0, s + " " + side + floor);
        }
      }
    }
  }

  @ParameterizedTest
  @EnumSource
  void colourCoversTheWall(Style style) {
    everyShape(
        style,
        (name, s) -> {
          // Bricked-up windows are windows, not wall.
          Set<String> blank = new HashSet<>();
          for (int i = 0; i < 50; i++) {
            Materials materials = Kit.of(style).materials(i);
            blank.add(materials.block("blank", s.look.condition(), i));
          }
          int coloured = 0;
          int all = 0;
          int width = s.b.base().maxX() - s.b.base().minX();
          for (Facing side : Facing.values()) {
            for (int along = 0; along < width; along++) {
              for (int y = 1; y <= Math.max(4, s.b.height() * 2 / 3); y++) {
                Spot p = wall(s.b, side, along, y, 0);
                String block = s.m.get(p.x, p.y, p.z);
                if (block == null || isGlass(block) || block.contains("door") || blank.contains(block)) continue;
                all++;
                if (block.equals(s.b.wall()) || block.equals(s.b.trim()) || grime(s, block)) coloured++;
              }
            }
          }
          assertTrue(coloured * 2 > all, name + ": " + coloured + " of " + all);
        });
  }

  private static boolean grime(Shape s, String block) {
    return block.equals(BuildingAssembler.grime(s.b.wall(), s.look.hueFamily()));
  }

  @ParameterizedTest
  @EnumSource
  void vividLineAtTheRoof(Style style) {
    everyShape(
        style,
        (name, s) -> {
          int width = s.b.base().maxX() - s.b.base().minX();
          boolean found = false;
          for (int y = 1; y <= s.b.height() && !found; y++) {
            boolean whole = true;
            for (Facing side : Facing.values()) {
              for (int along = 0; along < width && whole; along++) {
                Spot p = wall(s.b, side, along, y, 0);
                whole = s.b.trim().equals(s.m.get(p.x, p.y, p.z));
              }
            }
            // A vivid wall would otherwise pass anywhere.
            found = whole && y >= s.b.height() / 2;
          }
          assertTrue(found, name);
        });
  }

  /** The walls stop where the roof starts, instead of standing up round it. */
  @ParameterizedTest
  @EnumSource
  void smallHousesHaveWholeRoofs(Style style) {
    for (int width : new int[] {4, 5, 6, 7}) {
      for (int floors = 2; floors <= 4; floors++) {
        for (int i = 0; i < 20; i++) {
          Shape s = shape("h" + i, style, Condition.WORN, width, width, floors, Facing.SOUTH);
          int line = 0;
          for (int y = 1; y <= s.b.height(); y++) {
            if (s.b.trim().equals(s.m.get(-3, y, 5))) line = y;
          }
          assertEquals(0, line % 4, s + " cuts a floor in half");
          for (int y = line + 1; y <= s.b.height(); y++) {
            for (Facing side : Facing.values()) {
              Spot p = wall(s.b, side, 1, y, 0);
              String block = s.m.get(p.x, p.y, p.z);
              assertFalse(isGlass(block) && !block.equals("minecraft:glass_pane"), s + " " + p);
            }
          }
        }
      }
    }
  }

  @ParameterizedTest
  @EnumSource
  void chunksJoinUp(Style style) {
    Shape s = shape("chunks", style, Condition.ABANDONED, 24, 20, 12, Facing.WEST);
    Map<Spot, String> joined = new HashMap<>();
    for (int cx = 3; cx >= -3; cx--) {
      for (int cz = -3; cz <= 3; cz++) {
        s.m.render(
            new BlockRect(cx * 16, cz * 16, cx * 16 + 16, cz * 16 + 16),
            (x, y, z, block) -> assertEquals(null, joined.put(new Spot(x, y, z), block)));
      }
    }
    assertEquals(blocks(s), joined);
    assertEquals(joined, blocks(shape("chunks", style, Condition.ABANDONED, 24, 20, 12, Facing.WEST)));
  }

  @ParameterizedTest
  @EnumSource
  void neighboursDiffer(Style style) {
    Set<Map<Spot, String>> different = new HashSet<>();
    for (int i = 0; i < 20; i++) {
      Map<Spot, String> fronts = new HashMap<>();
      // Same windows for all, so only the parts can differ.
      blocks(medium("n" + i, style, Condition.PRISTINE))
          .forEach(
              (p, block) -> {
                if (!isGlass(block) && !isLight(block) && !block.contains("concrete")) {
                  fronts.put(p, block);
                }
              });
      different.add(fronts);
    }
    assertTrue(different.size() >= 15, style + ": " + different.size());
  }

  @ParameterizedTest
  @EnumSource
  void wearShows(Style style) {
    String wear = ".*(cobweb|vine|moss_carpet|litter|cracked|mossy).*";
    for (int i = 0; i < 20; i++) {
      long old =
          blocks(medium("o" + i, style, Condition.ABANDONED)).values().stream()
              .filter(b -> b.matches(wear))
              .count();
      long fresh =
          blocks(medium("o" + i, style, Condition.PRISTINE)).values().stream()
              .filter(b -> b.matches(wear))
              .count();
      assertTrue(old > 20, style + ": " + old);
      assertEquals(0, fresh);
    }
  }

  @Test
  void placeholdersAreFilledIn() {
    for (Style style : Style.values()) {
      for (String block : blocks(medium("x", style, Condition.WORN)).values()) {
        assertFalse(block.contains("{"), block);
      }
    }
  }

  private static Map<Spot, String> blocks(Shape s) {
    Map<Spot, String> out = new HashMap<>();
    s.m.render(new BlockRect(-100, -100, 100, 100), (x, y, z, b) -> out.put(new Spot(x, y, z), b));
    return out;
  }

  private static List<Spot> around(Spot p) {
    return List.of(
        new Spot(p.x + 1, p.y, p.z), new Spot(p.x - 1, p.y, p.z),
        new Spot(p.x, p.y + 1, p.z), new Spot(p.x, p.y - 1, p.z),
        new Spot(p.x, p.y, p.z + 1), new Spot(p.x, p.y, p.z - 1));
  }

  private static Spot wall(CityBuilding b, Facing side, int along, int y, int out) {
    BlockRect r = b.base();
    return switch (side) {
      case NORTH -> new Spot(r.minX() + along, y, r.minZ() - out);
      case SOUTH -> new Spot(r.minX() + along, y, r.maxZ() - 1 + out);
      case WEST -> new Spot(r.minX() - out, y, r.minZ() + along);
      case EAST -> new Spot(r.maxX() - 1 + out, y, r.minZ() + along);
    };
  }

  private static boolean isGlass(String block) {
    return block != null && block.contains("glass");
  }

  private static boolean isLight(String block) {
    return block != null && (block.contains("sea_lantern") || block.contains("froglight"));
  }
}
