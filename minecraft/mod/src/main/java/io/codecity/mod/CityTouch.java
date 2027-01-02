package io.codecity.mod;

import io.codecity.core.pack.Air;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.AirNames;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A street answers whoever walks it: what its pack names sounds and sparkles as they come close,
 * and dim lights wake. Only their own game knows, so the city itself never changes.
 */
@Environment(EnvType.CLIENT)
final class CityTouch {
  /** Seen by the player's own game only, and nothing around it needs to hear of it. */
  private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

  private static final int BRIGHTEST = 15;
  /** In ticks. */
  private static final int DIMS_EVERY = 2;
  /** Together they would be noise. */
  private static final int SOUNDS_AT_ONCE = 3;
  private static final int SPARKLES = 5;
  /** Steps of a five note scale, so any two of them sound well together. */
  private static final int[] NOTES = {-5, -3, 0, 2, 4, 7};

  private static final Function<Air.Touch, Optional<Answer>> ANSWERS =
      Util.memoize(t -> CityLife.found(t, CityTouch::answer));

  private static ClientLevel level;
  private static BlockPos stood;
  private static Set<BlockPos> close = Set.of();
  /** By the block that shines. */
  private static final Map<BlockPos, Glow> glows = new HashMap<>();
  private static int answered;

  private record Answer(
      Predicate<BlockState> blocks, Optional<Holder<SoundEvent>> sound,
      Optional<ParticleOptions> particle, double loud) {}

  /** An invisible light beside a dim one. */
  private static final class Glow {
    private final BlockPos at;
    private final int least;
    private final int most;
    private int now;

    private Glow(BlockPos at, int least, int most) {
      this.at = at;
      this.least = least;
      this.most = most;
      now = least;
    }
  }

  private CityTouch() {}

  /** How many blocks have answered so far. */
  static int answered() {
    return answered;
  }

  static int glowing() {
    return glows.size();
  }

  private static Answer answer(Air.Touch t) {
    return new Answer(
        AirNames.blocks(t.blocks()),
        t.sound().isBlank() ? Optional.empty() : Optional.of(AirNames.sound(t.sound())),
        t.particle().isBlank() ? Optional.empty() : Optional.of(AirNames.particle(t.particle())),
        t.loud());
  }

  /** @param here the street around the player, or empty away from any */
  static void tick(Minecraft mc, Optional<CityLife.Living> here) {
    if (mc.level != level) {
      level = mc.level;
      stood = null;
      close = Set.of();
      glows.clear();
    }
    if (mc.player == null) return;
    BlockPos at = mc.player.blockPosition();
    if (!at.equals(stood)) {
      stood = at;
      touch(at, here);
      wake(at, here.isPresent());
    }
    if (level.getGameTime() % DIMS_EVERY == 0) shine(at, here.isPresent());
  }

  private static void touch(BlockPos at, Optional<CityLife.Living> here) {
    List<Answer> answers =
        here.map(s -> s.street().air().touches()).orElse(List.of()).stream()
            .flatMap(t -> ANSWERS.apply(t).stream())
            .toList();
    int reach = (int) SettingsLoader.touchReach();
    double loud = SettingsLoader.touchLoudness() * here.map(CityLife.Living::left).orElse(1.0);
    Set<BlockPos> now = new HashSet<>();
    int sounds = 0;
    if (!answers.isEmpty() && reach > 0)
      for (BlockPos p : around(at, reach)) {
        BlockState s = level.getBlockState(p);
        if (s.isAir()) continue;
        for (Answer a : answers) {
          if (!a.blocks.test(s)) continue;
          BlockPos kept = p.immutable();
          now.add(kept);
          if (!close.contains(kept)) answer(a, kept, sounds++ < SOUNDS_AT_ONCE ? loud : 0);
          break;
        }
      }
    close = now;
  }

  private static void answer(Answer a, BlockPos p, double most) {
    answered++;
    RandomSource random = level.getRandom();
    // Always the same note for the same block, so a street has a tune of its own.
    int note = NOTES[Math.floorMod(Mth.murmurHash3Mixer(p.hashCode()), NOTES.length)];
    float loud = (float) (most * a.loud);
    Vec3 middle = Vec3.atCenterOf(p);
    if (loud > 0)
      a.sound.ifPresent(
          s -> level.playLocalSound(
              middle.x, middle.y, middle.z, s.value(), SoundSource.AMBIENT, loud,
              (float) Math.pow(2, note / 12.0), false));
    a.particle.ifPresent(
        o -> {
          for (int i = 0; i < SPARKLES; i++)
            level.addParticle(
                o, middle.x + random.nextGaussian() * 0.3, middle.y + random.nextGaussian() * 0.3,
                middle.z + random.nextGaussian() * 0.3, 0, 0.02, 0);
        });
  }

  /** Finds the dim lights that are close now. */
  private static void wake(BlockPos at, boolean onStreet) {
    int reach = (int) SettingsLoader.wakeReach();
    int rise = (int) SettingsLoader.wakeRise();
    if (!onStreet || reach == 0 || rise == 0) return;
    for (BlockPos p : around(at, reach)) {
      BlockState s = level.getBlockState(p);
      int has = s.getLightEmission();
      // The windows' own lights are invisible too, and say how old a building is.
      if (has == 0 || has == BRIGHTEST || s.is(Blocks.LIGHT) || glows.containsKey(p)) continue;
      for (Direction d : Direction.values()) {
        BlockPos beside = p.relative(d);
        if (!level.getBlockState(beside).isAir()) continue;
        glows.put(p.immutable(), new Glow(beside, has, Math.min(BRIGHTEST, has + rise)));
        break;
      }
    }
  }

  /** Brings each light a step nearer to how bright it should be. */
  private static void shine(BlockPos at, boolean onStreet) {
    double reach = SettingsLoader.wakeReach();
    for (Iterator<Map.Entry<BlockPos, Glow>> all = glows.entrySet().iterator(); all.hasNext(); ) {
      var e = all.next();
      Glow g = e.getValue();
      BlockState there = level.getBlockState(g.at);
      if (!there.isAir() && !there.is(Blocks.LIGHT)) {
        all.remove();
        continue;
      }
      boolean near = onStreet && Math.sqrt(e.getKey().distSqr(at)) <= reach;
      int next = Math.clamp(g.now + (near ? 2 : -1), g.least, g.most);
      if (!near && next == g.least) {
        level.setBlock(g.at, Blocks.AIR.defaultBlockState(), QUIETLY);
        all.remove();
      } else if (next != g.now) {
        g.now = next;
        level.setBlock(
            g.at, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, next), QUIETLY);
      }
    }
  }

  private static Iterable<BlockPos> around(BlockPos at, int reach) {
    return BlockPos.betweenClosed(
        at.offset(-reach, -reach, -reach), at.offset(reach, reach, reach));
  }
}
