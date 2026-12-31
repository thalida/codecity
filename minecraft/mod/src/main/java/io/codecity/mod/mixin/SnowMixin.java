package io.codecity.mod.mixin;

import io.codecity.mod.CityWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The snow on a city's winter trees never melts beside a lamp, since none falls to replace it. */
@Mixin(SnowLayerBlock.class)
abstract class SnowMixin {
  @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
  private void codecity$stays(
      BlockState snow, ServerLevel level, BlockPos at, RandomSource random, CallbackInfo ci) {
    if (CityWorlds.isOurs(level)) ci.cancel();
  }
}
