package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.codecity.mod.CityWorlds;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Minecraft closes whatever is open in a portal, and one of ours asks for a repo. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
  @ModifyExpressionValue(
      method = "handlePortalTransitionEffect",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/client/gui/screens/Screen;isAllowedInPortal()Z"))
  private boolean codecity$staysOpen(boolean allowed) {
    return allowed || CityWorlds.isOurs(((LocalPlayer) (Object) this).level());
  }
}
