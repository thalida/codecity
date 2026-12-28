package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.CityStreet;
import io.codecity.core.layout.Axis;
import io.codecity.core.settings.SettingsLoader;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Lets people run faster the wider the street is. It's never saved with them. */
final class StreetPace {
  static final Identifier ID = CodeCityMod.id("big_street");

  private StreetPace() {}

  static void tick(ServerPlayer player) {
    AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
    if (speed == null) return;
    AttributeModifier has = speed.getModifier(ID);
    double now = has == null ? 0 : has.amount();
    double most = SettingsLoader.bigStreetPace();
    double more = isRunning(player) ? towards(now, most * bigness(player)) : 0;
    if (now == more) return;
    if (more == 0) speed.removeModifier(ID);
    else
      speed.addOrUpdateTransientModifier(
          new AttributeModifier(ID, more, Operation.ADD_MULTIPLIED_BASE));
  }

  /** Jumping while running counts too, or the view would widen and narrow with every jump. */
  private static boolean isRunning(ServerPlayer player) {
    return player.isSprinting()
        && !player.getAbilities().flying
        && !player.isFallFlying()
        && !player.isSwimming();
  }

  /** The game widens the view with speed, so a sudden change would jolt it. */
  private static double towards(double now, double want) {
    double ease = SettingsLoader.bigStreetEase() * SharedConstants.TICKS_PER_SECOND;
    double step = ease == 0 ? Double.MAX_VALUE : SettingsLoader.bigStreetPace() / ease;
    return now + Math.clamp(want - now, -step, step);
  }

  /** From 0, off the street or on the city's narrowest, to 1 on its widest. */
  private static double bigness(ServerPlayer player) {
    if (!(player.level().getChunkSource().getGenerator() instanceof CityChunkGenerator made))
      return 0;
    return made.drawing()
        .map(d -> bigness(d.city(), player.getBlockX(), player.getBlockZ()))
        .orElse(0.0);
  }

  private static double bigness(City city, int x, int z) {
    int least = Integer.MAX_VALUE;
    int most = 0;
    int here = 0;
    for (CityStreet s : city.streets()) {
      int wide =
          s.axis() == Axis.X ? s.base().maxZ() - s.base().minZ() : s.base().maxX() - s.base().minX();
      least = Math.min(least, wide);
      most = Math.max(most, wide);
      if (wide > here && s.base().distance(x, z) == 0) here = wide;
    }
    return here <= least ? 0 : (double) (here - least) / (most - least);
  }
}
