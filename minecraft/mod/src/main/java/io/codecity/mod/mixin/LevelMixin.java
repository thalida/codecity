package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.codecity.mod.CityDay;
import io.codecity.mod.CitySky;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Some shader packs go by the clock, which has to agree with the sky even when that stands still. */
@Mixin(Level.class)
abstract class LevelMixin {
  @ModifyReturnValue(method = "getDefaultClockTime", at = @At("RETURN"))
  private long codecity$asTheSkyShows(long ticks) {
    return (Object) this instanceof ClientLevel level && CitySky.isOver(level)
        ? CityDay.ticks()
        : ticks;
  }
}
