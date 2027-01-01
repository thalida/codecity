package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Skin;
import io.codecity.core.render.Trees;
import io.codecity.core.settings.SettingsLoader;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A line around the whole shape of a thing, drawn by the game as around a glowing mob. */
@Environment(EnvType.CLIENT)
final class Outline {
  private static final RenderType GLOWING =
      RenderTypes.outline(Identifier.withDefaultNamespace("textures/misc/white.png"));

  /** Blocks can still load or change while someone looks at them. */
  private static final long AGAIN = 1000;
  /** Anything this thin on the ground, like moss or snow, is part of the ground. */
  private static final double THIN = 0.25;
  private static final float ROAD = 0.5f;

  private static final Map<Object, Shape> SHAPES = new HashMap<>();

  /** @param from where its sides are counted from */
  private record Sides(Vec3 from, float[] corners) {}

  private static final class Shape {
    private Sides now;
    private CompletableFuture<Sides> next;
    private long asked;
  }

  private Outline() {}

  /** Lets go of every shape but these. */
  static void keepOnly(Set<Object> lit) {
    SHAPES.keySet().retainAll(lit);
  }

  static void draw(LevelSubmitContext frame, Object what, int color) {
    Shape shape = SHAPES.computeIfAbsent(what, w -> new Shape());
    if (shape.next != null && shape.next.isDone()) {
      if (!shape.next.isCompletedExceptionally()) shape.now = shape.next.join();
      shape.next = null;
    }
    long time = Util.getMillis();
    if (shape.next == null && (shape.now == null || time - shape.asked > AGAIN)) {
      shape.asked = time;
      shape.next = sides(what);
    }
    Sides sides = shape.now;
    if (sides == null) return;
    Vec3 at = sides.from.subtract(frame.levelState().cameraRenderState.pos);
    int solid = ARGB.opaque(color);
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(), GLOWING,
            (p, to) ->
                all(p, to, sides.corners, (float) at.x, (float) at.y, (float) at.z, solid));
  }

  private static CompletableFuture<Sides> sides(Object what) {
    Level level = Minecraft.getInstance().level;
    return switch (what) {
      case CityIcons.Icon file -> building(level, file);
      case CityIcons.Street street -> street(level, street);
      case CityForest.Standing tree -> tree(tree);
      default -> CompletableFuture.completedFuture(null);
    };
  }

  private static CompletableFuture<Sides> tree(CityForest.Standing t) {
    var look = SettingsLoader.trees();
    Vec3 from = new Vec3(t.tree().x(), t.foot() + 1, t.tree().z());
    return CompletableFuture.supplyAsync(
        () -> new Sides(from, Trees.skin(t.tree(), look)), Util.backgroundExecutor());
  }

  private static CompletableFuture<Sides> building(Level level, CityIcons.Icon file) {
    BlockRect r = file.base();
    int ground = Mth.floor(file.doorY());
    int high = Math.max(1, top(level, r) - ground);
    Skin skin = new Skin(r.maxX() - r.minX(), high, r.maxZ() - r.minZ());
    blocks(level, r, ground, high, skin, r.minX(), r.minZ(), true);
    return later(new Vec3(r.minX(), ground, r.minZ()), skin);
  }

  /** Its ground, and what stands over the start of it. */
  private static CompletableFuture<Sides> street(Level level, CityIcons.Street s) {
    BlockRect gate = s.entrance();
    int ground = Mth.floor(s.ground());
    int high = Math.max(1, Math.min(top(level, gate), Mth.floor(s.y()) + 1) - ground);
    Skin skin = new Skin(gate.maxX() - gate.minX(), high, gate.maxZ() - gate.minZ());
    int x = gate.minX();
    int z = gate.minZ();
    blocks(level, gate, ground, high, skin, x, z, false);
    for (BlockRect r : s.grounds().parts())
      skin.add(r.minX() - x, -ROAD, r.minZ() - z, r.maxX() - x, 0, r.maxZ() - z);
    return later(new Vec3(x, ground, z), skin);
  }

  private static CompletableFuture<Sides> later(Vec3 from, Skin skin) {
    return CompletableFuture.supplyAsync(
        () -> new Sides(from, skin.sides()), Util.backgroundExecutor());
  }

  private static int top(Level level, BlockRect r) {
    int top = level.getMinY();
    for (int x = r.minX(); x < r.maxX(); x++)
      for (int z = r.minZ(); z < r.maxZ(); z++)
        top = Math.max(top, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
    return top;
  }

  /**
   * Whether a block is part of what stands on some ground, not the ground or a plant there.
   *
   * @param ground the lowest blocks over it
   */
  static boolean stands(Level level, BlockPos at, int ground) {
    BlockState state = level.getBlockState(at);
    if (at.getY() < ground || state.isAir()) return false;
    if (state.getRenderShape() == RenderShape.INVISIBLE) return false;
    var solid = state.getCollisionShape(level, at);
    return !solid.isEmpty() && (at.getY() > ground || solid.max(Direction.Axis.Y) > THIN);
  }

  /** Whether it is too slim to be part of a wall or an arch, like a lamp or its chain. */
  private static boolean slim(Level level, BlockPos at, BlockState state) {
    var shape = state.getShape(level, at);
    if (shape.isEmpty()) return true;
    AABB b = shape.bounds();
    return b.getXsize() < 1 && b.getZsize() < 1;
  }

  /**
   * Everything that stands on some ground.
   *
   * @param hanging whether that goes for lamps and the like that only hang from it too
   */
  private static void blocks(
      Level level, BlockRect r, int ground, int high, Skin skin, int left, int back,
      boolean hanging) {
    BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
    for (int x = r.minX(); x < r.maxX(); x++)
      for (int z = r.minZ(); z < r.maxZ(); z++) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        boolean held = true;
        for (int y = ground; y < Math.min(top, ground + high); y++) {
          BlockState state = level.getBlockState(at.set(x, y, z));
          // Slim things stand on what is under them, or else they hang from what is above.
          held = !state.isAir() && (held || !slim(level, at, state));
          if (!stands(level, at, ground) || !hanging && !held) continue;
          int up = y - ground;
          if (state.isCollisionShapeFullBlock(level, at)) {
            skin.add(x - left, up, z - back);
            continue;
          }
          for (AABB b : state.getShape(level, at).toAabbs())
            skin.add(
                x - left + b.minX, up + b.minY, z - back + b.minZ,
                x - left + b.maxX, up + b.maxY, z - back + b.maxZ);
        }
      }
  }

  private static void all(
      PoseStack.Pose p, VertexConsumer to, float[] sides, float x, float y, float z, int color) {
    for (int i = 0; i < sides.length; i += 3)
      to.addVertex(p, x + sides[i], y + sides[i + 1], z + sides[i + 2])
          .setColor(color)
          .setUv(0, 0);
  }
}
