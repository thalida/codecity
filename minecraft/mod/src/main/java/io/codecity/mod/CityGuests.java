package io.codecity.mod;

import com.mojang.serialization.Codec;
import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.ItemEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.GameType;

/**
 * What everyone in a CodeCity world gets: wings, a rocket that never runs out, and no hunger. Cities
 * are for looking around, so nobody in Survival changes one.
 */
final class CityGuests {
  private static final int FULL = 20;
  /** Marks what we gave, as only our rocket never runs out. */
  private static final String OURS = "codecity.gift";

  /** On who played in Survival before they came to a city, even if they die there. */
  private static final AttachmentType<Boolean> SURVIVES =
      AttachmentRegistry.create(
          CodeCityMod.id("survives"), b -> b.persistent(Codec.BOOL).copyOnDeath());

  private CityGuests() {}

  static void explores(ServerPlayer player) {
    if (player.gameMode() != GameType.SURVIVAL) return;
    player.setAttached(SURVIVES, true);
    player.setGameMode(GameType.ADVENTURE);
  }

  static void explored(ServerPlayer player) {
    if (player.removeAttached(SURVIVES) != null && player.gameMode() == GameType.ADVENTURE)
      player.setGameMode(GameType.SURVIVAL);
  }

  static void register() {
    ServerPlayerEvents.AFTER_RESPAWN.register(
        (before, player, alive) -> {
          if (!alive) CityTravel.arrivesAgain(player);
        });
    // The game takes one away right after these.
    ItemEvents.USE.register(
        (level, player, hand) -> {
          if (player.isFallFlying()) spare(player, player.getItemInHand(hand));
          return null;
        });
    ItemEvents.USE_ON.register(
        use -> {
          Player player = use.getPlayer();
          if (player != null && !player.isFallFlying()) spare(player, use.getItemInHand());
          return null;
        });
  }

  private static void spare(Player player, ItemStack item) {
    if (!player.hasInfiniteMaterials() && isOurs(item, Items.FIREWORK_ROCKET)) item.setCount(2);
  }

  static void tick(ServerPlayer player) {
    if (!SettingsLoader.peopleGetHungry()) player.getFoodData().setFoodLevel(FULL);
    for (ItemStack item : player.getInventory())
      if (item.getCount() > 1 && isOurs(item, Items.FIREWORK_ROCKET)) item.setCount(1);
  }

  private static boolean isOurs(ItemStack item, Item what) {
    CustomData data = item.get(DataComponents.CUSTOM_DATA);
    return item.is(what) && data != null && data.copyTag().contains(OURS);
  }

  /** Gives whatever of it someone doesn't have, each time they come into the lobby. */
  static void welcome(ServerPlayer player) {
    if (!SettingsLoader.givesWings()) return;
    var inventory = player.getInventory();
    if (!inventory.contains(i -> isOurs(i, Items.ELYTRA))) {
      ItemStack wings = gift(Items.ELYTRA);
      wings.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
      if (player.getItemBySlot(EquipmentSlot.CHEST).isEmpty())
        player.setItemSlot(EquipmentSlot.CHEST, wings);
      else inventory.add(wings);
    }
    if (inventory.contains(i -> isOurs(i, Items.FIREWORK_ROCKET))) return;
    ItemStack rocket = gift(Items.FIREWORK_ROCKET);
    rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of()));
    inventory.add(rocket);
  }

  private static ItemStack gift(Item what) {
    CompoundTag ours = new CompoundTag();
    ours.putBoolean(OURS, true);
    ItemStack item = new ItemStack(what);
    item.set(DataComponents.CUSTOM_DATA, CustomData.of(ours));
    return item;
  }
}
