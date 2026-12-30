package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.WindowLook;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the stained glass of cities as lit as the hidden light behind it says it is. */
@Environment(EnvType.CLIENT)
final class WindowGlow {
  /** How far in the glow lies, so from afar it doesn't flicker through the glass. */
  private static final float DEPTH = 0.1f;

  /** The same for a thin pane, which stands in the middle of its block. */
  private static final float THIN = 0.6f;

  /** The world and look the windows were last drawn for. */
  private static ClientLevel shown;

  private static WindowLook drawn;

  private WindowGlow() {}

  static void start() {
    ModelLoadingPlugin.register(
        plugin ->
            plugin
                .modifyBlockModelAfterBake()
                .register(
                    (model, context) ->
                        switch (context.state().getBlock()) {
                          case StainedGlassBlock glass -> new Pane(model, glass.getColor());
                          case StainedGlassPaneBlock glass -> new Pane(model, glass.getColor());
                          default -> model;
                        }));
    ClientTickEvents.END_CLIENT_TICK.register(mc -> Safely.run("The windows", () -> check(mc)));
  }

  /** The game only draws a block again when it changes, so a new look has to ask for it. */
  private static void check(Minecraft mc) {
    WindowLook now = SettingsLoader.windows();
    boolean changed = shown == mc.level && !now.equals(drawn);
    shown = mc.level;
    drawn = now;
    if (changed && shown != null && CityWorlds.isCity(shown.dimension()))
      mc.levelExtractor.allChanged();
  }

  private record Pane(BlockStateModel plain, int color) implements BlockStateModel {
    @Override
    public void emitQuads(
        QuadEmitter out, BlockAndTintGetter level, BlockPos at, BlockState state,
        RandomSource random, Predicate<Direction> hidden) {
      ClientLevel world = Minecraft.getInstance().level;
      WindowLook look = SettingsLoader.windows();
      int[] lit = new int[Direction.values().length];
      if (world == null
          || !CityWorlds.isCity(world.dimension())
          || look.glow() == 0
          || !light(level, at, state, lit)) {
        plain.emitQuads(out, level, at, state, random, hidden);
        return;
      }
      for (Direction d : Direction.values())
        if (lit[d.ordinal()] > 0 && !hidden.test(d))
          glow(out, d, lit[d.ordinal()], thin(state), look);
      // Drawn as bright from every side, where the game darkens some walls.
      out.pushTransform(
          q -> {
            q.shadeDirectionOverride(Direction.UP).ambientOcclusion(TriState.FALSE);
            return true;
          });
      plain.emitQuads(out, level, at, state, random, hidden);
      out.popTransform();
    }

    /** Finds how much light is behind each side. A corner of a window takes its neighbor's. */
    private static boolean light(
        BlockAndTintGetter level, BlockPos at, BlockState state, int[] lit) {
      boolean any = false;
      for (Direction d : Direction.values()) {
        if (!faces(state, d)) continue;
        lit[d.ordinal()] = behind(level, at.relative(d.getOpposite()));
        any |= lit[d.ordinal()] > 0;
      }
      if (any) return true;
      for (Direction d : Direction.values())
        for (Direction beside : Direction.values()) {
          if (beside.getAxis() == d.getAxis() || !faces(state, d)) continue;
          int there = behind(level, at.relative(d.getOpposite()).relative(beside));
          lit[d.ordinal()] = Math.max(lit[d.ordinal()], there);
          any |= there > 0;
        }
      return any;
    }

    private static boolean thin(BlockState state) {
      return state.getBlock() instanceof StainedGlassPaneBlock;
    }

    /** Whether there is glass to see from this side. A thin pane has none along its edges. */
    private static boolean faces(BlockState state, Direction d) {
      if (!thin(state)) return true;
      return d.getAxis().isHorizontal()
          && !state.getValue(CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(d));
    }

    private static int behind(BlockAndTintGetter level, BlockPos at) {
      BlockState there = level.getBlockState(at);
      return there.is(Blocks.LIGHT) ? there.getLightEmission() : 0;
    }

    private void glow(QuadEmitter out, Direction d, int light, boolean thin, WindowLook look) {
      int full = ARGB.srgbLerp((float) look.pale(), ARGB.opaque(color), 0xFFFFFFFF);
      int glow =
          ARGB.scaleRGB(full, (float) (look.glow() * light / Blocks.LIGHT.defaultBlockState()
              .getLightEmission()));
      TextureAtlasSprite flat =
          Minecraft.getInstance()
              .getModelManager()
              .getBlockStateModelSet()
              .getParticleMaterial(Blocks.SNOW_BLOCK.defaultBlockState())
              .sprite();
      out.square(d, 0, 0, 1, 1, thin ? THIN : DEPTH);
      for (int corner = 0; corner < 4; corner++) {
        out.uv(corner, flat.getU(0.5f), flat.getV(0.5f));
        out.color(corner, glow);
      }
      out.cullFace(d)
          .chunkLayer(ChunkSectionLayer.SOLID)
          .emissive(true)
          .shadeDirectionOverride(Direction.UP)
          .ambientOcclusion(TriState.FALSE)
          .emit();
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> out) {
      plain.collectParts(random, out);
    }

    @Override
    public Material.Baked particleMaterial() {
      return plain.particleMaterial();
    }

    @Override
    public int materialFlags() {
      return plain.materialFlags();
    }
  }
}
