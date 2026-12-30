package io.codecity.mod.mixin;

import io.codecity.mod.CityTitle;
import io.codecity.mod.ComingIn;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leaves the hearts and hotbar out behind our loading screen, as the game does behind its own. */
@Mixin(Hud.class)
abstract class HudMixin {
  @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
  private void codecity$leaveOut(GuiGraphicsExtractor g, CallbackInfo info) {
    if (ComingIn.isWaiting()) info.cancel();
  }

  /** The name of the map they were just given would say the city's a second time. */
  @Inject(method = "extractSelectedItemName", at = @At("HEAD"), cancellable = true)
  private void codecity$oneNameAtATime(GuiGraphicsExtractor g, CallbackInfo ci) {
    if (CityTitle.isShown()) ci.cancel();
  }
}
