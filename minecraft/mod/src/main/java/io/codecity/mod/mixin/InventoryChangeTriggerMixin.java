package io.codecity.mod.mixin;

import io.codecity.mod.CityGuests;
import io.codecity.mod.CityMaps;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps what people are given from counting as something they found, and from saying so. */
@Mixin(InventoryChangeTrigger.class)
abstract class InventoryChangeTriggerMixin {
  @Inject(
      method =
          "trigger(Lnet/minecraft/server/level/ServerPlayer;"
              + "Lnet/minecraft/world/entity/player/Inventory;"
              + "Lnet/minecraft/world/item/ItemStack;)V",
      at = @At("HEAD"),
      cancellable = true)
  private void codecity$notForGifts(
      ServerPlayer player, Inventory inventory, ItemStack changed, CallbackInfo ci) {
    if (CityMaps.isOne(changed) || CityGuests.isGift(changed)) ci.cancel();
  }
}
