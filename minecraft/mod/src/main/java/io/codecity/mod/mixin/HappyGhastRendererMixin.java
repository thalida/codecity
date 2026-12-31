package io.codecity.mod.mixin;

import io.codecity.mod.RideRenderer;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives a city's own ghasts another coat. Every other one keeps the game's. */
@Mixin(HappyGhastRenderer.class)
abstract class HappyGhastRendererMixin {
  @Inject(
      method =
          "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/HappyGhastRenderState;)"
              + "Lnet/minecraft/resources/Identifier;",
      at = @At("HEAD"),
      cancellable = true)
  private void codecity$coat(HappyGhastRenderState state, CallbackInfoReturnable<Identifier> is) {
    Identifier coat = RideRenderer.coat(state);
    if (coat != null) is.setReturnValue(coat);
  }
}
