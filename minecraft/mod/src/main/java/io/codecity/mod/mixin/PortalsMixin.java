package io.codecity.mod.mixin;

import io.codecity.mod.CityWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Portals in the lobby and the cities never lead to the Nether or the End. */
@Mixin({NetherPortalBlock.class, EndPortalBlock.class})
abstract class PortalsMixin {
  @Inject(method = "getPortalDestination", at = @At("HEAD"), cancellable = true)
  private void codecity$nowhere(
      ServerLevel level, Entity entity, BlockPos at, CallbackInfoReturnable<TeleportTransition> to) {
    if (CityWorlds.isOurs(level)) to.setReturnValue(null);
  }
}
