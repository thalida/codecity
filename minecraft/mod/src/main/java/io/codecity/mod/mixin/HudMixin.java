package io.codecity.mod.mixin;

import io.codecity.mod.CityTitle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class HudMixin {
  /** The name of the map they were just given would say the city's a second time. */
  @Inject(method = "extractSelectedItemName", at = @At("HEAD"), cancellable = true)
  private void codecity$oneNameAtATime(GuiGraphicsExtractor g, CallbackInfo ci) {
    if (CityTitle.isShown()) ci.cancel();
  }
}
