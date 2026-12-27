package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;

/** A slow, see-through puff near the ground. */
@Environment(EnvType.CLIENT)
final class MistParticle extends SingleQuadParticle {
  /** How many ticks a puff lasts, on average. */
  static final int LASTS = 300;

  private static final double DRIFT = 0.012;

  private final float strength = (float) SettingsLoader.mistStrength();

  MistParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
    super(level, x, y, z, sprite);
    lifetime = LASTS / 2 + random.nextInt(LASTS);
    quadSize = 1.5f + random.nextFloat() * 1.5f;
    roll = random.nextFloat() * (float) (2 * Math.PI);
    oRoll = roll;
    gravity = 0;
    friction = 1;
    hasPhysics = false;
    setParticleSpeed(
        (random.nextDouble() - 0.5) * DRIFT, 0, (random.nextDouble() - 0.5) * DRIFT);
    int color =
        ARGB.srgbLerp(
            (float) SettingsLoader.mistPaleness(),
            ARGB.opaque(SettingsLoader.worldFog().color()), 0xFFFFFFFF);
    setColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color));
    setAlpha(0);
  }

  @Override
  public void tick() {
    super.tick();
    setAlpha(strength * (float) Math.sin(Math.PI * Math.min(1, (double) age / lifetime)));
  }

  @Override
  protected int getLightCoords(float partial) {
    return LightCoordsUtil.FULL_BRIGHT;
  }

  @Override
  protected Layer getLayer() {
    return Layer.TRANSLUCENT;
  }
}
