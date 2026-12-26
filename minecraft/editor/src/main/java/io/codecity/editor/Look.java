package io.codecity.editor;

import io.codecity.core.pack.Palette;
import io.codecity.core.render.BlockGrid;
import io.codecity.mod.pack.Building;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The editor's colors, and the outlines it draws around blocks in the world. */
final class Look {
  static final int PANEL = 0xFF1D2127;
  static final int TOP = 0xFF2A3038;
  static final int RAIL = 0xFF23282F;
  static final int MIDDLE = 0xFF262C34;
  static final int ROW = 0xFF303741;
  static final int ROW_HOVER = 0xFF39414D;
  static final int ROW_ON = 0xFF454D59;
  static final int FIELD = 0xFF12151A;
  static final int LINE = 0xFF3A424D;
  static final int BAR = 0xFF5E6877;
  static final int TEXT = 0xFFEEF1F5;
  static final int QUIET = 0xFFB4BDC9;
  static final int HINT = 0xFF7F8997;
  static final int YELLOW = 0xFFFFD84A;
  static final int SKY = 0xFF8FB8F5;

  private static final AABB FULL = new AABB(0, 0, 0, 1, 1, 1);

  /** One entry in the list of what fills a spot, which CodeCity knows and no palette does. */
  static final List<String> FROM_THE_FILE = List.of(Palette.WALL, Palette.WINDOW);

  /** The color of each way a building can grow. */
  static final Map<Building.Way, Integer> WAYS =
      Map.of(
          Building.Way.ACROSS, 0xFF6BE07A, Building.Way.BACK, 0xFFFFA24A, Building.Way.UP,
          0xFF5AB0FF);

  static final int FLOOR = 0xFFFFFFFF;

  private Look() {}

  /** Spreads labels round the color wheel, so neighbors in the list look different. */
  static int color(List<String> labels, String label) {
    int n = labels.indexOf(label);
    if (n < 0) n = labels.size() + FROM_THE_FILE.indexOf(label);
    return wheel(n);
  }

  private static int wheel(int n) {
    return 0xFF000000 | Mth.hsvToRgb((n * .618034f + .08f) % 1f, .7f, 1f);
  }

  static void labels(ClientLevel level, Workshop.Place place, Building building, List<String> labels) {
    Map<String, Set<BlockPos>> full = new java.util.HashMap<>();
    building.marks()
        .forEach(
            (spot, mark) -> {
              BlockPos at = spot.offset(place.at());
              String label = mark.getStringOr(Building.LABEL, null);
              if (label == null) return;
              var shape = level.getBlockState(at).getShape(level, at);
              if (shape.isEmpty() || shape.bounds().equals(FULL))
                full.computeIfAbsent(label, k -> new HashSet<>()).add(at);
              else
                Gizmos.cuboid(
                    shape.bounds().move(at).inflate(.01),
                    GizmoStyle.stroke(color(labels, label), 3));
            });
    full.forEach((label, spots) -> outline(spots, color(labels, label), 3));
  }

  /** Every thing in a yard in a color of its own. */
  static void pieces(Workshop.Place place, Building yard) {
    Map<Integer, Set<BlockPos>> all = new java.util.HashMap<>();
    for (BlockPos p : yard.blocks().keySet())
      yard.piece(p)
          .ifPresent(
              n -> all.computeIfAbsent(n, k -> new HashSet<>()).add(p.offset(place.at())));
    all.forEach((n, spots) -> outline(spots, wheel(n), 3));
  }

  static void box(Workshop.Place place) {
    Gizmos.cuboid(around(place).inflate(.04), GizmoStyle.stroke(0x99FFFFFF, 2));
  }

  /** CodeCity's sizes, in blocks. */
  static int blocks(double units) {
    return BlockGrid.edge(units);
  }

  /** Like a ruler round the building: which columns and rows repeat, and where floors start. */
  static void growth(Workshop.Place place, Building b) {
    AABB all = around(place);
    for (Building.Way way : Building.Way.values())
      for (var span : b.repeats(way)) {
        double from = span.from() + .1;
        double to = span.to() + .9;
        AABB bar =
            switch (way) {
              case ACROSS ->
                  new AABB(
                      all.minX + from, all.minY, all.maxZ + .5, all.minX + to, all.minY + .3,
                      all.maxZ + .8);
              case BACK ->
                  new AABB(
                      all.maxX + .5, all.minY, all.minZ + from, all.maxX + .8, all.minY + .3,
                      all.minZ + to);
              case UP ->
                  new AABB(
                      all.minX - .8, all.minY + from, all.maxZ - .3, all.minX - .5, all.minY + to,
                      all.maxZ);
            };
        Gizmos.cuboid(bar, GizmoStyle.fill(WAYS.get(way)));
      }
    for (int row : b.floors()) {
      double y = all.minY + row;
      Gizmos.line(
          new Vec3(all.minX - 1.6, y, all.maxZ), new Vec3(all.minX - .3, y, all.maxZ), FLOOR, 4);
    }
  }

  static AABB around(Workshop.Place place) {
    Vec3i s = place.size();
    return AABB.encapsulatingFullBlocks(
        place.at(), place.at().offset(s.getX() - 1, s.getY() - 1, s.getZ() - 1));
  }

  /** Hugs the block's own shape: a full box round a thin trapdoor makes it look thick. */
  static void picked(ClientLevel level, BlockPos p) {
    var shape = level.getBlockState(p).getShape(level, p);
    AABB box = shape.isEmpty() ? FULL : shape.bounds();
    Gizmos.cuboid(
        box.move(p).inflate(.02), GizmoStyle.strokeAndFill(0xFFFFFFFF, 6, 0x40FFFFFF));
  }

  /** Draws only the outer edges, so blocks that share a label read as one piece. */
  private static void outline(Set<BlockPos> spots, int color, float width) {
    Set<List<Integer>> seen = new HashSet<>();
    for (BlockPos p : spots)
      for (Direction.Axis along : Direction.Axis.values()) {
        Direction.Axis[] side =
            java.util.Arrays.stream(Direction.Axis.values())
                .filter(a -> a != along)
                .toArray(Direction.Axis[]::new);
        for (int i = 0; i < 4; i++) {
          BlockPos e = p.relative(side[0], i & 1).relative(side[1], i >> 1);
          if (seen.add(List.of(along.ordinal(), e.getX(), e.getY(), e.getZ())))
            edge(spots, e, along, side, color, width);
        }
      }
  }

  private static void edge(
      Set<BlockPos> spots, BlockPos e, Direction.Axis along, Direction.Axis[] side, int color,
      float width) {
    int n = 0;
    int u = 0;
    int v = 0;
    for (int i = 0; i < 4; i++)
      if (spots.contains(e.relative(side[0], (i & 1) - 1).relative(side[1], (i >> 1) - 1))) {
        n++;
        u += (i & 1) * 2 - 1;
        v += (i >> 1) * 2 - 1;
      }
    // Two side by side make one flat face, and four are all inside: neither has an edge here.
    if (n == 4 || n == 2 && (u != 0 || v != 0)) return;
    Vec3 out =
        Vec3.ZERO
            .relative(up(side[0]), -.01 * Integer.signum(u))
            .relative(up(side[1]), -.01 * Integer.signum(v));
    Vec3 from = Vec3.atLowerCornerOf(e).add(out);
    Gizmos.line(from, from.relative(up(along), 1), color, width);
  }

  private static Direction up(Direction.Axis a) {
    return Direction.fromAxisAndDirection(a, Direction.AxisDirection.POSITIVE);
  }
}
