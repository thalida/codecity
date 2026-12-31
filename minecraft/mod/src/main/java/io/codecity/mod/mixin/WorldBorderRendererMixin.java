package io.codecity.mod.mixin;

import io.codecity.mod.CityWorlds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.WorldBorderRenderer;
import net.minecraft.client.renderer.state.level.WorldBorderRenderState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The wall around an island stops people without being seen. */
@Mixin(WorldBorderRenderer.class)
abstract class WorldBorderRendererMixin {
  @Inject(method = "extract", at = @At("TAIL"))
  private void codecity$unseen(
      WorldBorder border, float part, Vec3 eye, double far, WorldBorderRenderState state,
      CallbackInfo info) {
    if (Minecraft.getInstance().level != null && CityWorlds.isOurs(Minecraft.getInstance().level))
      state.alpha = 0;
  }
}
