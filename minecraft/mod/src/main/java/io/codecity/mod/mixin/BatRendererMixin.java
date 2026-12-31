package io.codecity.mod.mixin;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.CitySky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.BatRenderer;
import net.minecraft.client.renderer.entity.state.BatRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.ambient.Bat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A bat is as dark as a city's sky, so without some light it would only be a smudge on it. */
@Mixin(BatRenderer.class)
abstract class BatRendererMixin {
  @Inject(
      method =
          "extractRenderState(Lnet/minecraft/world/entity/ambient/Bat;"
              + "Lnet/minecraft/client/renderer/entity/state/BatRenderState;F)V",
      at = @At("TAIL"))
  private void codecity$lit(Bat bat, BatRenderState state, float part, CallbackInfo done) {
    if (!(bat.level() instanceof ClientLevel level) || !CitySky.isOver(level)) return;
    state.lightCoords =
        LightCoordsUtil.max(state.lightCoords, LightCoordsUtil.pack(SettingsLoader.batsLight(), 0));
  }
}
