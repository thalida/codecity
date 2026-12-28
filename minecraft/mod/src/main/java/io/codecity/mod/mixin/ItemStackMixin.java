package io.codecity.mod.mixin;

import io.codecity.mod.CityGuests;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nothing wears out in a city, such as the wings of someone gliding. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
  @Inject(
      method =
          "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;"
              + "Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
      at = @At("HEAD"),
      cancellable = true)
  private void codecity$keep(
      int wear, ServerLevel level, ServerPlayer player, Consumer<Item> broken, CallbackInfo ci) {
    if (CityGuests.apart(level)) ci.cancel();
  }
}
