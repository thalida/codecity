package io.codecity.mod.mixin;

import io.codecity.core.settings.FogSettings;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.CityLife;
import io.codecity.mod.CitySky;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives a city CodeCity's fog: its strength is how much of it there is as far as you can see. The
 * game's own fog also closes in on streets that were left alone.
 */
@Mixin(AtmosphericFogEnvironment.class)
abstract class FogMixin {
  /** How far you see in the thickest fog on a street, in blocks. */
  private static final double CODECITY$NEAREST = 24;

  @Inject(method = "setupFog", at = @At("TAIL"))
  private void codecity$haze(
      FogData fog, Camera camera, ClientLevel level, float renderDistance, DeltaTracker time,
      CallbackInfo ci) {
    if (!CitySky.isOver(level)) return;
    FogSettings city = SettingsLoader.worldFog();
    double street = CityLife.fog();
    double pale = SettingsLoader.streetFogPaleness() * Math.min(1, 2 * street);
    int c = ARGB.srgbLerp((float) pale, ARGB.opaque(city.color()), 0xFFFFFFFF);
    fog.color.set(ARGB.redFloat(c), ARGB.greenFloat(c), ARGB.blueFloat(c), 1);
    fog.environmentalStart = 0;
    double each = city.strength() / renderDistance + street / CODECITY$NEAREST;
    fog.environmentalEnd = each == 0 ? Float.MAX_VALUE : (float) (1 / each);
  }
}
