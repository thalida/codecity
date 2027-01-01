package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.codecity.core.settings.RainSky;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.CityWorlds;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Gives CodeCity's worlds Minecraft's weather, as often as asked, with lightning that harms nothing. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
  @Unique
  private boolean codecity$ours() {
    return CityWorlds.isOurs((ServerLevel) (Object) this);
  }

  @ModifyExpressionValue(
      method = "advanceWeatherCycle",
      at = @At(value = "INVOKE", target = "Ljava/lang/Boolean;booleanValue()Z"))
  private boolean codecity$onlyOnce(boolean moves) {
    return moves && CityWorlds.movesWeather((ServerLevel) (Object) this);
  }

  @ModifyExpressionValue(
      method = "advanceWeatherCycle",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/util/valueproviders/IntProvider;"
                      + "sample(Lnet/minecraft/util/RandomSource;)I",
              ordinal = 1))
  private int codecity$untilThunder(int ticks) {
    return codecity$ours() ? RainSky.until(ticks, SettingsLoader.rainSky().storms()) : ticks;
  }

  @ModifyExpressionValue(
      method = "advanceWeatherCycle",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/util/valueproviders/IntProvider;"
                      + "sample(Lnet/minecraft/util/RandomSource;)I",
              ordinal = 3))
  private int codecity$untilRain(int ticks) {
    return codecity$ours() ? RainSky.until(ticks, SettingsLoader.rainSky().often()) : ticks;
  }

  @ModifyArg(
      method = "advanceWeatherCycle",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/world/level/saveddata/WeatherData;setThundering(Z)V"))
  private boolean codecity$neverThunder(boolean thunders) {
    return thunders && (!codecity$ours() || SettingsLoader.rainSky().storms() > 0);
  }

  @ModifyArg(
      method = "advanceWeatherCycle",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/world/level/saveddata/WeatherData;setRaining(Z)V"))
  private boolean codecity$neverRain(boolean rains) {
    return rains && (!codecity$ours() || SettingsLoader.rainSky().often() > 0);
  }

  /** What comes with some lightning, a horse that turns into riders. */
  @ModifyExpressionValue(
      method = "tickThunder",
      at = @At(value = "INVOKE", target = "Ljava/lang/Boolean;booleanValue()Z"))
  private boolean codecity$noRiders(boolean spawns) {
    return spawns && !codecity$ours();
  }

  @ModifyArg(
      method = "tickThunder",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/world/entity/LightningBolt;setVisualOnly(Z)V"))
  private boolean codecity$harmless(boolean onlySeen) {
    return onlySeen || codecity$ours();
  }
}
