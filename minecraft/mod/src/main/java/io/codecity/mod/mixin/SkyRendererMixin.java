package io.codecity.mod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.commands.RenderPass;
import io.codecity.mod.CityDay;
import io.codecity.mod.CitySky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws CodeCity's sky over a city instead of Minecraft's, with Minecraft's own sun and moon. */
@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
  @Unique private boolean codecity$overCity;

  @Shadow
  private void renderSun(RenderPass pass, float bright, PoseStack pose) {}

  @Shadow
  private void renderMoon(RenderPass pass, MoonPhase phase, float bright, PoseStack pose) {}

  @Inject(method = "extractRenderState", at = @At("HEAD"))
  private void codecity$look(
      ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo ci) {
    codecity$overCity = CitySky.isOver(level);
    if (codecity$overCity) CitySky.prepare();
  }

  @Inject(method = "prepare", at = @At("HEAD"))
  private void codecity$underShaders(SkyRenderState state, CallbackInfo ci) {
    if (codecity$overCity) CitySky.underShaders();
  }

  @Inject(method = "render", at = @At("HEAD"), cancellable = true)
  private void codecity$draw(
      SkyRenderState state, RenderPass pass, Vector4f fogColor, CallbackInfo ci) {
    if (!codecity$overCity) return;
    CitySky.draw(pass);
    PoseStack pose = new PoseStack();
    pose.rotateDegrees(Axis.YP, -90);
    pose.pushPose();
    pose.rotate(Axis.XP, state.sunAngle);
    renderSun(pass, CityDay.sun(), pose);
    pose.popPose();
    pose.rotate(Axis.XP, state.moonAngle);
    renderMoon(pass, state.moonPhase, CityDay.moon(), pose);
    ci.cancel();
  }
}
