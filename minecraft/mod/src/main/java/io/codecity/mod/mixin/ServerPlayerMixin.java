package io.codecity.mod.mixin;

import io.codecity.mod.CityGuests;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A city never counts in someone's statistics, nor as time without sleep, which brings phantoms. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
  @Inject(method = "awardStat", at = @At("HEAD"), cancellable = true)
  private void codecity$forget(Stat<?> what, int much, CallbackInfo ci) {
    if (CityGuests.apart(((ServerPlayer) (Object) this).level())) ci.cancel();
  }
}
