package io.codecity.mod;

import com.mojang.serialization.Codec;
import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.ItemEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * What everyone in a CodeCity world gets: wings, a rocket that never runs out, and no hunger or harm.
 * It's all for looking around, so only who plays in Creative changes anything.
 */
public final class CityGuests {
  private static final int FULL = 20;
  /** Marks what we gave, as only our rocket never runs out. */
  private static final String OURS = "codecity.gift";

  private static final AttachmentType<Boolean> KNOWN =
      AttachmentRegistry.create(
          CodeCityMod.id("known"), made -> made.persistent(Codec.BOOL).copyOnDeath());

  /** Set while a command hurts someone. */
  private static boolean told;

  private CityGuests() {}

  /** Only the first time they are here, so whoever picks another way to play keeps that. */
  static void looksAround(ServerPlayer player) {
    if (player.setAttached(KNOWN, true) != null) return;
    if (player.gameMode() == GameType.SURVIVAL) player.setGameMode(GameType.ADVENTURE);
  }

  static void register() {
    ServerPlayerEvents.AFTER_RESPAWN.register(
        (before, player, alive) -> {
          if (!alive) CityTravel.arrivesAgain(player);
        });
    // There is nothing to heal with. What someone asks for with a command still works.
    ServerLivingEntityEvents.ALLOW_DAMAGE.register(
        (entity, source, amount) ->
            !(entity instanceof Player)
                || !CityWorlds.isOurs(entity.level())
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || SettingsLoader.peopleGetHurt()
                || told
                || isAskedFor(source, ((ServerLevel) entity.level()).getGameRules()));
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

  /** Lets a command hurt whoever it's for. */
  public static <T> T telling(Supplier<T> hurts) {
    told = true;
    try {
      return hurts.get();
    } finally {
      told = false;
    }
  }

  /** What only comes from an effect someone was given, or from a rule of the game turned back on. */
  private static boolean isAskedFor(DamageSource source, GameRules rules) {
    return source.is(DamageTypes.MAGIC)
        || source.is(DamageTypes.INDIRECT_MAGIC)
        || source.is(DamageTypes.WITHER)
        || source.is(DamageTypes.STARVE)
        || source.is(DamageTypeTags.IS_FALL) && rules.get(GameRules.FALL_DAMAGE)
        || source.is(DamageTypeTags.IS_DROWNING) && rules.get(GameRules.DROWNING_DAMAGE)
        || source.is(DamageTypeTags.IS_FIRE) && rules.get(GameRules.FIRE_DAMAGE)
        || source.is(DamageTypeTags.IS_FREEZING) && rules.get(GameRules.FREEZE_DAMAGE);
  }

  private static void spare(Player player, ItemStack item) {
    // Only the server takes one away, so someone's own game would go on showing two.
    if (player instanceof ServerPlayer
        && !player.hasInfiniteMaterials()
        && isOurs(item, Items.FIREWORK_ROCKET)) item.setCount(2);
  }

  static void tick(ServerPlayer player) {
    if (!SettingsLoader.peopleGetHungry() && !player.hasEffect(MobEffects.HUNGER))
      player.getFoodData().setFoodLevel(FULL);
    for (ItemStack item : player.getInventory()) {
      if (!isOurs(item, Items.FIREWORK_ROCKET)) continue;
      item.setCount(1);
      // Someone may still have a weaker one from before.
      if (!pushes().equals(item.get(DataComponents.FIREWORKS)))
        item.set(DataComponents.FIREWORKS, pushes());
    }
  }

  private static boolean isOurs(ItemStack item, Item what) {
    return item.is(what) && isGift(item);
  }

  public static boolean isGift(ItemStack item) {
    CustomData data = item.get(DataComponents.CUSTOM_DATA);
    return data != null && data.copyTag().contains(OURS);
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
    rocket.set(DataComponents.FIREWORKS, pushes());
    inventory.add(rocket);
  }

  private static Fireworks pushes() {
    return new Fireworks(SettingsLoader.rocketLasts(), List.of());
  }

  private static ItemStack gift(Item what) {
    CompoundTag ours = new CompoundTag();
    ours.putBoolean(OURS, true);
    ItemStack item = new ItemStack(what);
    item.set(DataComponents.CUSTOM_DATA, CustomData.of(ours));
    return item;
  }
}
