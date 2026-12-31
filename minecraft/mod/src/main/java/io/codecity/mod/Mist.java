package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;

/** The mist a waterfall turns into below an island, around the unseen blocks that end the water. */
@Environment(EnvType.CLIENT)
final class Mist {
  /** From farther than this it would only be a dot. */
  private static final double SEEN_FROM = 220;
  /** How often one end gives off a puff, each tick. */
  private static final double OFTEN = 0.09;
  /** How far up the water, down and to the sides it hangs. */
  private static final double UP = 14;
  private static final double DOWN = 5;
  private static final double ASIDE = 1.6;
  private static final double DRIFT = 0.02;
  /** In ticks. The game fades each out over its last 60, so none is ever solid for long. */
  private static final int LASTS = 60;
  private static final float SMALLEST = 1.5f;
  private static final float BIGGER = 2;
  /** Blue enough to stay cool in the warm light under the fall. */
  private static final float RED = 0.55f;
  private static final float GREEN = 0.78f;

  private static final Map<ChunkPos, List<BlockPos>> ENDS = new HashMap<>();

  private Mist() {}

  static void start() {
    ClientChunkEvents.CHUNK_LOAD.register(
        (level, chunk) -> Safely.run("The mist", () -> look(level, chunk)));
    ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> ENDS.remove(chunk.getPos()));
    ClientTickEvents.END_CLIENT_TICK.register(mc -> Safely.run("The mist", () -> tick(mc)));
  }

  private static void look(ClientLevel level, LevelChunk chunk) {
    ENDS.remove(chunk.getPos());
    if (!CitySky.isOver(level)) return;
    List<BlockPos> found = new ArrayList<>();
    chunk.findBlocks(
        state -> state.is(Blocks.STRUCTURE_VOID), (at, state) -> found.add(at.immutable()));
    if (!found.isEmpty()) ENDS.put(chunk.getPos(), found);
  }

  private static void tick(Minecraft mc) {
    if (mc.level == null) ENDS.clear();
    double much = SettingsLoader.mist() * OFTEN;
    if (mc.level == null || mc.isPaused() || much == 0) return;
    BlockPos from = mc.gameRenderer.mainCamera().blockPosition();
    RandomSource random = mc.level.getRandom();
    for (List<BlockPos> ends : ENDS.values())
      for (BlockPos at : ends) {
        if (random.nextDouble() >= much || !at.closerThan(from, SEEN_FROM)) continue;
        // Thickest at the very end of the water, and thinner the farther up.
        double up = random.nextDouble() * random.nextDouble() * (UP + DOWN) - DOWN;
        // The world itself leaves out any particle that isn't right beside the player.
        Particle puff =
            mc.particleEngine.createParticle(
                ParticleTypes.CAMPFIRE_COSY_SMOKE,
                at.getX() + 0.5 + random.nextGaussian() * ASIDE, at.getY() + up,
                at.getZ() + 0.5 + random.nextGaussian() * ASIDE,
                random.nextGaussian() * DRIFT, -DRIFT, random.nextGaussian() * DRIFT);
        if (puff == null) continue;
        puff.setLifetime(LASTS);
        puff.scale(SMALLEST + random.nextFloat() * BIGGER);
        if (puff instanceof SingleQuadParticle quad) quad.setColor(RED, GREEN, 1);
      }
  }
}
