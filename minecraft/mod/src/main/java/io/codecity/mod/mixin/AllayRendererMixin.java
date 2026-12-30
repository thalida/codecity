package io.codecity.mod.mixin;

import io.codecity.mod.Allays;
import io.codecity.mod.ColoredAllay;
import net.minecraft.client.renderer.entity.AllayRenderer;
import net.minecraft.client.renderer.entity.state.AllayRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Draws a colored allay from a gray picture, as a color over the blue one would mix with it. */
@Mixin(AllayRenderer.class)
abstract class AllayRendererMixin {
  @Inject(
      method =
          "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/AllayRenderState;)"
              + "Lnet/minecraft/resources/Identifier;",
      at = @At("HEAD"),
      cancellable = true)
  private void codecity$gray(AllayRenderState state, CallbackInfoReturnable<Identifier> is) {
    if (state instanceof ColoredAllay) is.setReturnValue(Allays.pale());
  }
}
