package io.codecity.mod.mixin;

import io.codecity.mod.Hover;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the line around what someone looks at in a city behind what they hold, not over it. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
  @Shadow private boolean currentFrameRendersEntityOutline;

  @Shadow
  public abstract void blitEntityOutline();

  @Inject(method = "render", at = @At("TAIL"))
  private void codecity$lineFirst(CallbackInfo ci) {
    if (!Hover.isLit()) return;
    blitEntityOutline();
    currentFrameRendersEntityOutline = false;
  }
}
