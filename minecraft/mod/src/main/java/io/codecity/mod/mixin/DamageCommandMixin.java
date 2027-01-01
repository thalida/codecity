package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.codecity.mod.CityGuests;
import net.minecraft.server.commands.DamageCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Nothing hurts anyone in a city, except when a command says so. */
@Mixin(DamageCommand.class)
abstract class DamageCommandMixin {
  @WrapOperation(
      method = "damage",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/world/entity/Entity;hurtServer("
                      + "Lnet/minecraft/server/level/ServerLevel;"
                      + "Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
  private static boolean codecity$asTold(
      Entity who, ServerLevel level, DamageSource source, float much, Operation<Boolean> hurt) {
    return CityGuests.telling(() -> hurt.call(who, level, source, much));
  }
}
