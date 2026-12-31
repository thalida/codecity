package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.codecity.mod.CityTitle;
import io.codecity.mod.CityWorlds;
import net.minecraft.client.Minecraft;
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

  /** There is nowhere to find in the lobby, so its bar stays away even when friends are around. */
  @ModifyExpressionValue(
      method = "nextContextualInfoState",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/client/waypoints/ClientWaypointManager;hasWaypoints()Z"))
  private boolean codecity$notInTheLobby(boolean somewhere) {
    return somewhere && !CityWorlds.isLobby(Minecraft.getInstance().level);
  }
}
