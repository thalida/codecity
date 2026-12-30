package io.codecity.mod.mixin;

import io.codecity.mod.ColoredAllay;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives a colored allay its color. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
  @Inject(method = "getModelTint", at = @At("HEAD"), cancellable = true)
  private void codecity$color(LivingEntityRenderState state, CallbackInfoReturnable<Integer> is) {
    if (state instanceof ColoredAllay allay) is.setReturnValue(allay.color);
  }
}
