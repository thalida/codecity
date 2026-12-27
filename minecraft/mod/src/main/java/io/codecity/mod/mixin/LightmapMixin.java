package io.codecity.mod.mixin;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.CitySky;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dims what isn't lit by a lamp under CodeCity's sky, so the lamps stand out. */
@Mixin(LightmapRenderStateExtractor.class)
abstract class LightmapMixin {
  @Inject(method = "extract", at = @At("TAIL"))
  private void codecity$dim(LightmapRenderState state, float partialTicks, CallbackInfo ci) {
    var level = Minecraft.getInstance().level;
    // Without an update the state still holds the last one, dimmed already.
    if (!state.needsUpdate || level == null || !CitySky.isOver(level)) return;
    float brightness = (float) SettingsLoader.nightBrightness();
    state.ambientColor = new Vector3f(state.ambientColor).mul(brightness);
    state.skyFactor *= brightness;
  }
}
