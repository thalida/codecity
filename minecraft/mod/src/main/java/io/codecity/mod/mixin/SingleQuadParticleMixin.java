package io.codecity.mod.mixin;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.CityWorlds;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SuspendedParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What drifts through a city's air is a plain square up close, so none shows right at your eyes. */
@Mixin(SingleQuadParticle.class)
abstract class SingleQuadParticleMixin extends Particle {
  private SingleQuadParticleMixin(ClientLevel level, double x, double y, double z) {
    super(level, x, y, z);
  }

  @Inject(method = "extract", at = @At("HEAD"), cancellable = true)
  private void codecity$keepClear(
      QuadParticleRenderState state, Camera camera, float partial, CallbackInfo info) {
    if (!((Object) this instanceof SuspendedParticle) || !CityWorlds.isOurs(level)) return;
    double clear = SettingsLoader.streetAirClear();
    if (camera.position().distanceToSqr(x, y, z) < clear * clear) info.cancel();
  }
}
