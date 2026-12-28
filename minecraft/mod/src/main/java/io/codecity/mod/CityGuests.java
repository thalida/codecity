package io.codecity.mod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.ItemEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/**
 * Keeps a city apart from each player's own game: they can fly, nothing there hurts them or uses up
 * what they carry, and they leave exactly as they came.
 */
public final class CityGuests {
  private static final int FULL = 20;

  /** How a player was when they arrived. */
  private record Before(
      float health,
      float absorption,
      CompoundTag food,
      int air,
      int fire,
      int frozen,
      int sinceRest,
      List<MobEffectInstance> effects) {
    static final Codec<Before> CODEC =
        RecordCodecBuilder.create(
            i ->
                i.group(
                        Codec.FLOAT.fieldOf("health").forGetter(Before::health),
                        Codec.FLOAT.fieldOf("absorption").forGetter(Before::absorption),
                        CompoundTag.CODEC.fieldOf("food").forGetter(Before::food),
                        Codec.INT.fieldOf("air").forGetter(Before::air),
                        Codec.INT.fieldOf("fire").forGetter(Before::fire),
                        Codec.INT.fieldOf("frozen").forGetter(Before::frozen),
                        Codec.INT.fieldOf("since_rest").forGetter(Before::sinceRest),
                        MobEffectInstance.CODEC.listOf().fieldOf("effects").forGetter(
                            Before::effects))
                    .apply(i, Before::new));
  }

  // Both are saved with the player, so quitting in a city changes nothing.
  private static final AttachmentType<Before> BEFORE =
      AttachmentRegistry.createPersistent(CodeCityMod.id("before_city"), Before.CODEC);
  private static final AttachmentType<Boolean> GIVEN =
      AttachmentRegistry.createPersistent(CodeCityMod.id("city_abilities"), Codec.BOOL);

  private CityGuests() {}

  static void register() {
    ServerLivingEntityEvents.ALLOW_DAMAGE.register(
        (who, how, much) -> !(who instanceof ServerPlayer && apart(who.level())));
    ItemEvents.USE.register(
        (level, player, hand) -> {
          ItemStack held = player.getItemInHand(hand);
          boolean looks = held.has(DataComponents.MAP_ID) || held.is(Items.SPYGLASS);
          return apart(level) && !looks ? InteractionResult.FAIL : null;
        });
  }

  /** Whether nothing in this world may change a player's own game. */
  public static boolean apart(Level level) {
    return CityWorlds.isCity(level.dimension()) && SettingsLoader.citiesAreApart();
  }

  static void tick(ServerPlayer player) {
    if (CityWorlds.isCity(player.level().dimension())) inside(player);
    else outside(player);
  }

  private static void inside(ServerPlayer player) {
    if (apart(player.level()) && !player.hasAttached(BEFORE)) {
      player.setAttached(BEFORE, before(player));
      player.removeAllEffects();
      player.setHealth(player.getMaxHealth());
      // Someone hungry can't run.
      player.getFoodData().setFoodLevel(FULL);
      player.clearFire();
      player.setTicksFrozen(0);
      player.setAirSupply(player.getMaxAirSupply());
    }
    Abilities has = player.getAbilities();
    boolean fly = SettingsLoader.citiesLetYouFly() && !has.mayfly;
    // The game never makes anyone it calls this hungry.
    boolean safe = apart(player.level()) && !has.invulnerable;
    if (!fly && !safe) return;
    has.mayfly |= fly;
    has.invulnerable |= safe;
    player.setAttached(GIVEN, true);
    player.onUpdateAbilities();
  }

  private static void outside(ServerPlayer player) {
    if (player.removeAttached(GIVEN) != null) {
      player.gameMode.getGameModeForPlayer().updatePlayerAbilities(player.getAbilities());
      player.onUpdateAbilities();
    }
    Before was = player.removeAttached(BEFORE);
    if (was == null) return;
    CityMaps.takeBack(player);
    player.removeAllEffects();
    // First, as some of these change how much health there can be.
    for (MobEffectInstance e : was.effects) player.addEffect(new MobEffectInstance(e));
    player.setAbsorptionAmount(was.absorption);
    player.setHealth(was.health);
    player
        .getFoodData()
        .readAdditionalSaveData(
            TagValueInput.create(
                ProblemReporter.DISCARDING, player.registryAccess(), was.food));
    player.setAirSupply(was.air);
    player.setRemainingFireTicks(was.fire);
    player.setTicksFrozen(was.frozen);
    player.getStats().setValue(player, sinceRest(), was.sinceRest);
  }

  private static Before before(ServerPlayer player) {
    TagValueOutput food = TagValueOutput.createWithoutContext(ProblemReporter.DISCARDING);
    player.getFoodData().addAdditionalSaveData(food);
    return new Before(
        player.getHealth(),
        player.getAbsorptionAmount(),
        food.buildResult(),
        player.getAirSupply(),
        player.getRemainingFireTicks(),
        player.getTicksFrozen(),
        player.getStats().getValue(sinceRest()),
        player.getActiveEffects().stream().map(MobEffectInstance::new).toList());
  }

  private static Stat<?> sinceRest() {
    return Stats.CUSTOM.get(Stats.TIME_SINCE_REST);
  }

  /** Gives back what someone drops, as a city's world is deleted when it's built again. */
  static boolean givesBack(ItemEntity dropped) {
    if (!(dropped.getOwner() instanceof ServerPlayer player) || !apart(player.level())) return false;
    if (!player.getInventory().add(dropped.getItem().copy())) return false;
    player.containerMenu.sendAllDataToRemote();
    return true;
  }
}
