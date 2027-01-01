package io.codecity.mod.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import io.codecity.mod.CitySky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws CodeCity's sky over a city instead of Minecraft's. */
@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
  @Unique private boolean codecity$overCity;

  @Inject(method = "extractRenderState", at = @At("HEAD"))
  private void codecity$look(
      ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo ci) {
    codecity$overCity = CitySky.isOver(level);
    if (codecity$overCity) CitySky.prepare();
  }

  @Inject(method = "render", at = @At("HEAD"), cancellable = true)
  private void codecity$draw(
      SkyRenderState state, RenderPass pass, Vector4f fogColor, CallbackInfo ci) {
    if (!codecity$overCity) return;
    CitySky.draw(pass);
    ci.cancel();
  }
}
