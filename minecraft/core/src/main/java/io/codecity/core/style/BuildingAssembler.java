package io.codecity.core.style;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.ColorStep;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.render.BlockRect;

/** Stacks a style's parts into a finished building: floors, then the roof, the door and wear. */
public final class BuildingAssembler {
  static final int FLOOR = BlockGrid.BLOCKS_PER_FLOOR;
  private static final int NARROW = 7;
  private static final int MAX_DOOR = 6;
  private static final double WIDTH_PER_DOOR_BLOCK = 5;
  private static final int SECTIONS = 10;
  private static final int BLOCKS = 11;
  private static final int WEAR = 12;
  private static final int BANDS = 13;
  private static final int MATERIALS = 14;

  // Glass by colour family, red first, as in colour-families.json.
  private static final String[] GLASS = {
    "red", "orange", "yellow", "lime", "green", "cyan",
    "cyan", "light_blue", "blue", "purple", "magenta", "pink"
  };

  final CityBuilding building;
  final BuildingLook look;
  final Kit kit;
  final Materials materials;
  final BuildingModel model;
  final long seed;
  final int floors;
  final boolean narrow;
  private final Facade facade;

  private BuildingAssembler(CityBuilding building, BuildingLook look) {
    this.building = building;
    this.look = look;
    this.kit = Kit.of(look.style());
    this.seed = Dice.seed(building.path());
    this.materials = kit.materials(Dice.seed(seed, MATERIALS));
    this.facade = new Facade(building, look);
    this.model = new BuildingModel(building.base().grow(1), building.height());
    this.floors = Math.max(1, building.height() / FLOOR);
    BlockRect base = building.base();
    this.narrow = Math.min(base.maxX() - base.minX(), base.maxZ() - base.minZ()) < NARROW;
  }

  public static BuildingModel build(CityBuilding building, BuildingLook look) {
    BuildingAssembler a = new BuildingAssembler(building, look);
    Roofs roof = new Roofs(a);
    for (int floor = 0; floor < a.floors; floor++) {
      if (floor * FLOOR + 1 < roof.start()) a.floor(floor, roof.wallsAt(floor), roof.start());
    }
    roof.build();
    a.door();
    a.wear(roof.start());
    return a.model;
  }

  /** The darker block that grime streaks are made of. */
  static String grime(String wall, int family) {
    String faded = BuildingColors.ofFamily(family, ColorStep.FADED);
    if (wall.equals(faded)) return "minecraft:brown_terracotta";
    String muted = BuildingColors.ofFamily(family, ColorStep.MUTED);
    return wall.equals(muted) ? faded : muted;
  }

  Canvas side(BlockRect rect, Facing side) {
    return new Canvas(model, rect, side);
  }

  String block(String role, long... spot) {
    return materials.block(role, look.condition(), Dice.seed(Dice.seed(seed, BLOCKS), spot));
  }

  private void floor(int floor, BlockRect walls, int roofStart) {
    int bottom = floor * FLOOR + 1;
    for (int z = walls.minZ(); z < walls.maxZ(); z++) {
      for (int x = walls.minX(); x < walls.maxX(); x++) {
        model.set(x, bottom + FLOOR - 1, z, block("floor", x, floor, z));
      }
    }
    SectionKind kind =
        narrow
            ? SectionKind.NARROW
            : floor == 0 && floors > 1
                ? SectionKind.GROUND
                : bottom + FLOOR >= roofStart ? SectionKind.TOP : SectionKind.WINDOW;
    for (Facing side : Facing.values()) wall(side(walls, side), floor, kind);
  }

  /** Buildings keep one window for a stretch of floors, then change, so 50 floors aren't alike. */
  private int band(int floor) {
    int each = 5 + Dice.pick(4, seed, BANDS);
    return (floor / each) % 2;
  }

  private void wall(Canvas wall, int floor, SectionKind kind) {
    int width = wall.width();
    int bottom = floor * FLOOR + 1;
    Section corner = kit.section(SectionKind.CORNER, Dice.seed(seed, SECTIONS));
    Section section = kit.section(kind, Dice.seed(seed, SECTIONS, band(floor)));
    int inner = width - 2;
    // A setback has room for fewer windows; the middle ones stay.
    int all = facade.columns(wall.side());
    int columns = Math.min(all, Math.max(1, inner / 2));
    int skipped = (all - columns) / 2;
    // On a small wall, corner stones would leave little of the file type's colour.
    boolean plain = width < 12 || floors <= 2;

    for (int up = 0; up < FLOOR; up++) {
      for (int along : new int[] {0, width - 1}) {
        String role = plain ? Section.WALL : corner.role(0, up, 0, 1);
        put(wall, along, bottom + up, 0, role, Pane.NONE);
      }
    }
    for (int c = 0; c < columns; c++) {
      int from = edge(c, columns, inner);
      int bay = edge(c + 1, columns, inner) - from;
      Pane pane = facade.pane(wall.side(), c + skipped, floor);
      boolean mirrored = c * 2 >= columns;
      for (int i = 0; i < bay; i++) {
        int drawn = mirrored ? bay - 1 - i : i;
        for (int up = 0; up < FLOOR; up++) {
          int along = 1 + from + i;
          put(wall, along, bottom + up, 0, section.role(drawn, up, 0, bay), pane);
          String outside = section.role(drawn, up, 1, bay);
          if (outside != null) put(wall, along, bottom + up, 1, outside, pane);
        }
      }
    }
    turnCorners(wall, bottom);
  }

  /** Rounds down from the left and up from the right, so both halves of a wall match. */
  private static int edge(int column, int columns, int inner) {
    return column * 2 <= columns
        ? column * inner / columns
        : inner - (columns - column) * inner / columns;
  }

  /** Ledges run on round the corners instead of stopping short. */
  private static void turnCorners(Canvas wall, int bottom) {
    int width = wall.width();
    for (int up = 0; up < FLOOR; up++) {
      int y = bottom + up;
      String left = wall.get(1, y, 1);
      String right = wall.get(width - 2, y, 1);
      if (!isLedge(left) || !isLedge(right)) continue;
      wall.set(0, y, 1, left);
      wall.set(width - 1, y, 1, right);
      wall.set(-1, y, 1, left);
      wall.set(width, y, 1, right);
    }
  }

  boolean isLight(String block) {
    return block != null && (block.equals(block("light")) || block.equals(block("light_amber")));
  }

  private static boolean isLedge(String block) {
    return block != null && (block.contains("_slab") || block.contains("_stairs"));
  }

  private void put(Canvas wall, int along, int y, int out, String role, Pane pane) {
    long side = wall.side().ordinal();
    String block =
        switch (role) {
          case Section.WALL -> building.wall();
          case Section.VIVID -> building.trim();
          case Section.PANE -> glass(wall, along, y, out, pane);
          default -> block(role, side, along, y, out);
        };
    wall.set(along, y, out, block);
  }

  private String glass(Canvas wall, int along, int y, int out, Pane pane) {
    if (pane == Pane.NONE) return out == 0 ? building.wall() : null;
    if (pane == Pane.MISSING) {
      if (out > 0) return null;
      boolean boarded = look.condition().compareTo(Condition.WORN) >= 0;
      if (boarded && wall.get(along, y, 1) == null) {
        wall.set(along, y, 1, block("boards", along, y));
      }
      return block("blank", along, y);
    }
    if (out == 0 && pane.isLit()) {
      // Lights behind the glass would fill a small building up, so there they go in the ceiling.
      int light = narrow ? (y - 1) / FLOOR * FLOOR + FLOOR : y;
      wall.set(along, light, -1, block(pane == Pane.LIT ? "light" : "light_amber"));
    }
    boolean flush = look.style() == Style.CONTEMPORARY;
    String shape = flush ? "" : "_pane";
    return switch (pane) {
      case LIT -> "minecraft:" + GLASS[look.hueFamily()] + "_stained_glass" + shape;
      case LIT_AMBER -> "minecraft:orange_stained_glass" + shape;
      default -> "minecraft:gray_stained_glass" + shape;
    };
  }

  private void door() {
    Canvas wall = side(building.base(), building.door());
    int width = wall.width();
    int span = Math.clamp(Math.round(width / WIDTH_PER_DOOR_BLOCK), 1, MAX_DOOR);
    int from = (width - span) / 2;
    int doors = span % 2 == 0 ? 2 : 1;
    int first = from + (span - doors) / 2;

    for (int along = Math.max(0, from - 1); along <= Math.min(width - 1, from + span); along++) {
      boolean frame = along < from || along >= from + span;
      for (int y = 1; y < FLOOR; y++) {
        wall.set(along, y, 1, null);
        // Behind the two ends is the wall round the corner, not the room.
        if (along > 0 && along < width - 1) wall.set(along, y, -1, null);
        wall.set(along, y, 0, frame && !narrow ? block("trim", along, y) : building.wall());
      }
      if (building.height() > FLOOR && !narrow) wall.set(along, FLOOR, 1, block("canopy", along));
    }
    for (int along = from; along < from + span; along++) {
      wall.set(along, 3, 0, "minecraft:glass");
      boolean isDoor = along >= first && along < first + doors;
      String hinge = along == first ? "left" : "right";
      for (int y = 1; y <= 2; y++) {
        String half = y == 1 ? "lower" : "upper";
        wall.set(
            along,
            y,
            0,
            isDoor
                ? block("door") + "[facing={in},half=" + half + ",hinge=" + hinge + "]"
                : "minecraft:glass");
      }
    }
    if (!narrow && building.height() > FLOOR && look.condition() != Condition.ABANDONED) {
      String lamp = block("lamp");
      String hung = lamp.contains("lantern") ? lamp + "[hanging=true]" : lamp;
      wall.set(from - 1, FLOOR - 1, 1, hung);
      wall.set(from + span, FLOOR - 1, 1, hung);
    }
  }

  private void wear(int roofStart) {
    Condition condition = look.condition();
    double overgrown =
        condition == Condition.ABANDONED ? 0.22 : condition == Condition.WORN ? 0.05 : 0;
    // Older styles have had longer to grow over.
    overgrown *= 1.3 - 0.2 * look.style().ordinal();
    String grime = grime(building.wall(), look.hueFamily());
    int top = Math.min(roofStart - 1, building.height());

    for (Facing face : Facing.values()) {
      Canvas wall = side(building.base(), face);
      int width = wall.width();
      int doorway = face == building.door() ? MAX_DOOR / 2 + 2 : -1;
      for (int along = 0; along < width; along++) {
        double streak = facade.grime(face, along);
        for (int y = top; y > top * (1 - streak); y--) {
          double faded = (top - y) / Math.max(1, top * streak);
          if (building.wall().equals(wall.get(along, y, 0))
              && Dice.roll(seed, WEAR, face.ordinal(), along, y) > faded) {
            wall.set(along, y, 0, grime);
          }
        }
        if (Dice.roll(seed, WEAR, face.ordinal(), along, -1) < overgrown) {
          boolean atDoor = Math.abs(along - width / 2) <= doorway;
          vine(wall, along, top, atDoor ? FLOOR + 2 : 1);
        }
      }
      if (condition.compareTo(Condition.WORN) < 0) continue;
      for (int along = 0; along < width; along++) {
        cobwebs(wall, along, top);
        if (Math.abs(along - width / 2) > doorway
            && wall.get(along, 1, 1) == null
            && Dice.roll(seed, WEAR, face.ordinal(), along, -2) < overgrown * 2) {
          wall.set(along, 1, 1, "minecraft:leaf_litter[segment_amount=" + (1 + along % 4) + "]");
        }
      }
    }
  }

  /** Hangs down the wall from a ledge or the roof, stopping at the first thing in its way. */
  private void vine(Canvas wall, int along, int top, int lowest) {
    int start = top - Dice.pick(Math.max(1, top / 2), seed, WEAR, wall.side().ordinal(), along, -3);
    int length = 3 + Dice.pick(12, seed, WEAR, wall.side().ordinal(), along, -4);
    for (int y = start; y > start - length && y >= lowest; y--) {
      if (wall.get(along, y, 1) != null) continue;
      String behind = wall.get(along, y, 0);
      if (behind == null || behind.contains("pane") || behind.contains("door")) continue;
      wall.set(along, y, 1, "minecraft:vine[{in}=true]");
    }
  }

  private void cobwebs(Canvas wall, int along, int top) {
    double often = look.condition() == Condition.ABANDONED ? 0.05 : 0.015;
    for (int y = FLOOR + 1; y < top; y++) {
      if (wall.get(along, y, 1) == null
          && isLedge(wall.get(along, y + 1, 1))
          && Dice.roll(seed, WEAR, wall.side().ordinal(), along, y, -5) < often) {
        wall.set(along, y, 1, "minecraft:cobweb");
      }
    }
  }
}
