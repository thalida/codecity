package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.codecity.mod.CodeCityMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ambient.Bat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Bats fly to one random spot after another. Those of a city pick theirs around their building. */
@Mixin(Bat.class)
abstract class BatMixin {
  @ModifyExpressionValue(
      method = "customServerAiStep",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/core/BlockPos;"
                      + "containing(DDD)Lnet/minecraft/core/BlockPos;"))
  private BlockPos codecity$aroundHome(
      BlockPos picked, @Local(argsOnly = true) ServerLevel level) {
    return CodeCityMod.batFliesTo((Bat) (Object) this, level, picked);
  }
}
