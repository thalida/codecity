package io.codecity.core.style;

import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;

/** Everything above the top full floor. A roof always fits inside the building's height. */
final class Roofs {
  private static final int CLOCK_TOWER_FROM = 20;
  private static final int SETBACK_FROM = 12;
  private static final int ROOF = 20;

  private final BuildingAssembler a;
  private final BlockRect base;
  private final int height;
  private final int width;
  private final String kind;
  private final int rise;

  Roofs(BuildingAssembler a) {
    this.a = a;
    this.base = a.building.base();
    this.height = a.building.height();
    this.width = Math.min(base.maxX() - base.minX(), base.maxZ() - base.minZ());
    this.kind = a.kit.roof(Dice.seed(a.seed, ROOF));
    this.rise = rise();
  }

  /** Always whole floors, so no row of windows is cut in half. */
  private int rise() {
    int floor = BuildingAssembler.FLOOR;
    boolean sloped = a.look.style() == Style.VICTORIAN;
    if (a.floors == 1 || (a.floors == 2 && !sloped)) return 0;
    if (a.floors == 2) return floor;
    boolean clock = sloped && a.floors > CLOCK_TOWER_FROM && width >= 16;
    int wanted =
        switch (kind) {
          case "gable", "hip" -> clock ? 5 * floor : (width + 1) / 2;
          case "mansard" -> clock ? 5 * floor : 2 * floor;
          case "stepped" -> width / 2 + 4;
          default -> floor;
        };
    return Math.clamp((wanted + 2) / floor, 1, a.floors / 3) * floor;
  }

  /** The first height the roof takes over from the walls; the vivid line sits just below it. */
  int start() {
    return height - rise + 1;
  }

  /** Tall art deco buildings step inwards as they go up. */
  BlockRect wallsAt(int floor) {
    if (a.look.style() != Style.ART_DECO || a.floors <= SETBACK_FROM || width < 16) return base;
    double up = floor / (double) a.floors;
    return base.grow(up > 0.8 ? -4 : up > 0.55 ? -2 : 0);
  }

  void build() {
    int eave = height - rise;
    BlockRect walls = wallsAt((eave - 1) / BuildingAssembler.FLOOR);
    terraces();
    fill(walls, eave, "roof");
    ring(base.equals(walls) ? base : walls, eave, a.building.trim());
    if (rise == 0) return;
    if (rise == 5 * BuildingAssembler.FLOOR && a.look.style() == Style.VICTORIAN) {
      pitched(walls, eave + 1, 5);
      clockTower(walls, eave + 1);
      return;
    }
    switch (kind) {
      case "gable" -> gable(walls, eave + 1);
      case "hip" -> pitched(walls, eave + 1, rise);
      case "mansard" -> mansard(walls, eave + 1);
      case "stepped" -> stepped(walls, eave + 1);
      case "crown" -> crown(walls, eave + 1);
      case "tank" -> tank(walls, eave + 1);
      case "plant" -> plantRoom(walls, eave + 1);
      case "garden" -> garden(walls, eave + 1);
      case "solar" -> solar(walls, eave + 1);
      case "terrace" -> terrace(walls, eave + 1);
      default -> throw new IllegalStateException("No roof called " + kind);
    }
  }

  /** Roofs over the ledges left by setbacks, with the vivid line round the lowest. */
  private void terraces() {
    BlockRect below = base;
    for (int floor = 1; floor * BuildingAssembler.FLOOR + 1 < start(); floor++) {
      BlockRect here = wallsAt(floor);
      if (!here.equals(below)) {
        int y = floor * BuildingAssembler.FLOOR;
        for (Facing side : Facing.values()) {
          Canvas c = a.side(below, side);
          for (int along = 0; along < c.width(); along++) {
            c.set(along, y, 0, a.building.trim());
            c.set(along, y + 1, 0, a.block("rail", along, y));
          }
        }
        below = here;
      }
    }
  }

  private void fill(BlockRect r, int y, String role) {
    for (int z = r.minZ(); z < r.maxZ(); z++) {
      for (int x = r.minX(); x < r.maxX(); x++) {
        if (!a.isLight(a.model.get(x, y, z))) a.model.set(x, y, z, a.block(role, x, y, z));
      }
    }
  }

  private void ring(BlockRect r, int y, String block) {
    for (Facing side : Facing.values()) {
      Canvas c = a.side(r, side);
      for (int along = 0; along < c.width(); along++) c.set(along, y, 0, block);
    }
  }

  private void ringOf(BlockRect r, int y, String role) {
    for (Facing side : Facing.values()) {
      Canvas c = a.side(r, side);
      for (int along = 0; along < c.width(); along++) {
        c.set(along, y, 0, a.block(role, side.ordinal(), along, y));
      }
    }
  }

  private static boolean isEmpty(BlockRect r) {
    return r.maxX() <= r.minX() || r.maxZ() <= r.minZ();
  }

  /** Slopes on all four sides, one in for one up, cut off flat if it runs out of height. */
  private void pitched(BlockRect walls, int from, int rows) {
    BlockRect r = walls;
    for (int row = 0; row < rows; row++, r = r.grow(-1)) {
      int y = from + row;
      if (isEmpty(r)) {
        finial(from + row);
        return;
      }
      boolean last = row == rows - 1;
      if (last) fill(r, y, "roof");
      ringOf(r, y, "roof_stairs");
      // Backs up the slope above, which only touches this one at its edge.
      if (!last && !isEmpty(r.grow(-1))) ringOf(r.grow(-1), y, "roof");
    }
  }

  private void finial(int y) {
    int x = (base.minX() + base.maxX()) / 2;
    int z = (base.minZ() + base.maxZ()) / 2;
    while (y > 1 && a.model.get(x, y - 1, z) == null) y--;
    for (; y <= height; y++) a.model.set(x, y, z, a.block("finial"));
  }

  private void gable(BlockRect walls, int from) {
    boolean alongX = a.building.door() == Facing.EAST || a.building.door() == Facing.WEST;
    BlockRect r = walls;
    for (int row = 0; row < rise; row++) {
      int y = from + row;
      boolean last = row == rise - 1;
      for (int z = r.minZ(); z < r.maxZ(); z++) {
        for (int x = r.minX(); x < r.maxX(); x++) {
          int inset = alongX ? Math.min(z - r.minZ(), r.maxZ() - 1 - z) : Math.min(x - r.minX(), r.maxX() - 1 - x);
          boolean end = alongX ? x == r.minX() || x == r.maxX() - 1 : z == r.minZ() || z == r.maxZ() - 1;
          if (end && inset > 0) a.model.set(x, y, z, a.building.wall());
          else if (inset == 1 || last) a.model.set(x, y, z, a.block("roof", x, y, z));
        }
      }
      for (Facing side : alongX ? new Facing[] {Facing.NORTH, Facing.SOUTH} : new Facing[] {Facing.EAST, Facing.WEST}) {
        Canvas c = a.side(r, side);
        for (int along = 0; along < c.width(); along++) c.set(along, y, 0, a.block("roof_stairs", along, y));
      }
      BlockRect next =
          alongX
              ? new BlockRect(r.minX(), r.minZ() + 1, r.maxX(), r.maxZ() - 1)
              : new BlockRect(r.minX() + 1, r.minZ(), r.maxX() - 1, r.maxZ());
      if (isEmpty(next)) break;
      r = next;
    }
    chimney(walls, from);
    // A round window in the gable, where a real house would have its attic.
    if (rise >= 5) {
      Canvas front = a.side(walls, a.building.door());
      int middle = front.width() / 2;
      for (int along = middle - 1; along <= middle; along++) {
        for (int y = from + 1; y <= from + 2; y++) front.set(along, y, 0, "minecraft:gray_stained_glass");
      }
    }
    finial(from + rise - 1);
  }

  private void chimney(BlockRect walls, int from) {
    if (width < 8) return;
    int x = walls.minX() + 2 + Dice.pick(2, a.seed, ROOF, 1);
    int z = walls.minZ() + 2 + Dice.pick(3, a.seed, ROOF, 2);
    for (int y = from; y <= height; y++) a.model.set(x, y, z, a.block("chimney", x, y, z));
  }

  private void mansard(BlockRect walls, int from) {
    BlockRect steep = walls.grow(-1);
    for (int row = 0; row < rise - 1; row++) {
      if (row == 0) ringOf(walls, from, "roof_stairs");
      ringOf(steep, from + row, "roof");
    }
    dormers(steep, from);
    int top = from + rise - 2;
    fill(steep, Math.max(from, top), "roof");
    ringOf(steep, Math.max(from, top) + 1, "rail");
    chimney(walls, from);
  }

  private void dormers(BlockRect steep, int from) {
    if (rise < 5) return;
    for (Facing side : Facing.values()) {
      Canvas c = a.side(steep, side);
      int every = 4;
      int count = Math.max(1, (c.width() - 2) / every);
      int start = (c.width() - count * every) / 2 + 1;
      for (int d = 0; d < count; d++) {
        int along = start + d * every;
        for (int i = 0; i < 2; i++) {
          c.set(along + i, from + 1, 0, "minecraft:gray_stained_glass_pane");
          c.set(along + i, from + 2, 0, "minecraft:gray_stained_glass_pane");
          c.set(along + i, from, 1, a.block("trim", along, d));
          c.set(along + i, from + 3, 1, a.block("lintel", along, d));
          c.set(along + i, from + 3, 0, a.block("trim", along, d));
        }
      }
    }
  }

  private void clockTower(BlockRect walls, int from) {
    int size = Math.max(7, width / 3 | 1);
    int x = (walls.minX() + walls.maxX() - size) / 2;
    int z = (walls.minZ() + walls.maxZ() - size) / 2;
    BlockRect tower = new BlockRect(x, z, x + size, z + size);
    int body = height - from + 1 - size / 2 - 3;
    for (int row = 0; row < body; row++) {
      ring(tower, from + row, a.building.wall());
      for (int cx : new int[] {tower.minX(), tower.maxX() - 1}) {
        for (int cz : new int[] {tower.minZ(), tower.maxZ() - 1}) {
          a.model.set(cx, from + row, cz, a.block("trim", cx, row, cz));
        }
      }
    }
    for (Facing side : Facing.values()) {
      Canvas c = a.side(tower, side);
      int middle = size / 2;
      int face = from + body - 4;
      for (int dx = -2; dx <= 2; dx++) {
        for (int dy = -2; dy <= 2; dy++) {
          boolean round = Math.abs(dx) + Math.abs(dy) < 4;
          boolean hand = dx == 0 && dy >= 0 && dy < 2 || dy == 0 && dx > 0 && dx < 2;
          if (round) {
            c.set(middle + dx, face + dy, 0, hand ? "minecraft:black_concrete" : "minecraft:quartz_block");
          }
        }
      }
      for (int along = -1; along <= size; along++) {
        c.set(along, from + body - 1, 1, a.block("cornice", along));
      }
    }
    fill(tower, from + body - 1, "roof");
    ring(tower, from + body - 1, a.building.trim());
    pitched(tower, from + body, size / 2 + 1);
    finial(from + body + size / 2 + 1);
  }

  private void stepped(BlockRect walls, int from) {
    BlockRect r = walls;
    int y = from;
    int tiers = Math.max(1, Math.min(3, rise / 3));
    int tall = Math.max(1, Math.min(3, (rise - 1) / tiers));
    for (int tier = 0; tier < tiers; tier++) {
      BlockRect next = r.grow(-Math.max(1, width / 8));
      if (next.maxX() - next.minX() < 2 || next.maxZ() - next.minZ() < 2) break;
      r = next;
      for (int row = 0; row < tall && y <= height; row++, y++) {
        ringOf(r, y, tier % 2 == 0 ? "trim" : "accent");
        if (row == tall - 1) fill(r, y, "roof");
      }
      ring(r, y - 1, a.building.trim());
    }
    finial(y);
  }

  private void crown(BlockRect walls, int from) {
    for (Facing side : Facing.values()) {
      Canvas c = a.side(walls, side);
      int width = c.width();
      for (int along = 0; along < width; along++) {
        int fromEdge = Math.min(along, width - 1 - along);
        int tall = fromEdge % 4 == 0 ? rise : fromEdge % 4 == 2 ? rise - 1 : Math.max(1, rise - 2);
        for (int row = 0; row < tall; row++) {
          c.set(along, from + row, 0, a.block(fromEdge % 4 == 0 ? "trim" : "accent", along, row));
        }
      }
    }
  }

  private void parapet(BlockRect walls, int from) {
    ringOf(walls, from, "sill");
  }

  private void tank(BlockRect walls, int from) {
    parapet(walls, from);
    if (rise < 3) {
      mast(walls, from);
      return;
    }
    int x = walls.minX() + 1 + Dice.pick(Math.max(1, width - 5), a.seed, ROOF, 3);
    int z = walls.minZ() + 1 + Dice.pick(Math.max(1, width - 5), a.seed, ROOF, 4);
    for (int dx = 0; dx < 3; dx++) {
      for (int dz = 0; dz < 3; dz++) {
        if (dx != 1 && dz != 1) a.model.set(x + dx, from, z + dz, a.block("tank_legs"));
        for (int y = from + 1; y < height; y++) a.model.set(x + dx, y, z + dz, a.block("tank"));
        a.model.set(x + dx, height, z + dz, a.block("roof_slab"));
      }
    }
  }

  private void mast(BlockRect walls, int from) {
    int x = (walls.minX() + walls.maxX()) / 2;
    int z = (walls.minZ() + walls.maxZ()) / 2;
    for (int y = from; y <= height; y++) a.model.set(x, y, z, a.block("finial"));
  }

  private void plantRoom(BlockRect walls, int from) {
    parapet(walls, from);
    if (width < 8 || rise < 3) {
      mast(walls, from);
      return;
    }
    int inset = width / 4;
    BlockRect room = walls.grow(-inset);
    for (int y = from; y < height; y++) ringOf(room, y, "plant");
    fill(room, height, "roof_slab");
    ringOf(room, height - 1, "plant");
    for (Facing side : Facing.values()) {
      Canvas c = a.side(room, side);
      for (int along = 1; along < c.width() - 1; along += 2) c.set(along, from + 1, 0, a.block("trim"));
    }
  }

  private void garden(BlockRect walls, int from) {
    BlockRect bed = walls.grow(-1);
    ringOf(walls, from, "rail");
    if (!isEmpty(bed)) {
      for (int z = bed.minZ(); z < bed.maxZ(); z++) {
        for (int x = bed.minX(); x < bed.maxX(); x++) {
          a.model.set(x, from - 1, z, a.block("garden", x, z));
          double roll = Dice.roll(a.seed, ROOF, 5, x, z);
          boolean path = z == (bed.minZ() + bed.maxZ()) / 2 || x == (bed.minX() + bed.maxX()) / 2;
          if (path) a.model.set(x, from - 1, z, a.block("deck", x, z));
          else if (roll < 0.35) a.model.set(x, from, z, a.block("plants", x, z));
        }
      }
    }
    stairHut(bed, from);
  }

  private void solar(BlockRect walls, int from) {
    ringOf(walls, from, "sill");
    BlockRect bed = walls.grow(-2);
    for (int z = bed.minZ(); z < bed.maxZ(); z++) {
      if ((z - bed.minZ()) % 3 == 2) continue;
      for (int x = bed.minX(); x < bed.maxX(); x++) a.model.set(x, from, z, a.block("solar"));
    }
    stairHut(walls.grow(-1), from);
  }

  private void terrace(BlockRect walls, int from) {
    ringOf(walls, from, "rail");
    BlockRect deck = walls.grow(-1);
    if (!isEmpty(deck)) fill(deck, from - 1, "deck");
    for (int x : new int[] {deck.minX(), deck.maxX() - 1}) {
      for (int z : new int[] {deck.minZ(), deck.maxZ() - 1}) {
        if (width >= 7) a.model.set(x, from, z, a.block("plants", x, z));
      }
    }
    stairHut(deck, from);
  }

  /** The way up from inside, which also brings a flat roof up to the building's full height. */
  private void stairHut(BlockRect roof, int from) {
    if (width < 8) {
      mast(roof, from);
      return;
    }
    int x = roof.minX() + 1 + Dice.pick(Math.max(1, width - 7), a.seed, ROOF, 6);
    int z = roof.minZ() + 1 + Dice.pick(Math.max(1, width - 7), a.seed, ROOF, 7);
    BlockRect hut = new BlockRect(x, z, x + 3, z + 3);
    for (int y = from; y < height; y++) fill(hut, y, "trim");
    fill(hut, height, "roof_slab");
  }
}
