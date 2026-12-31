package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.codecity.mod.CitySky;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Octree;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What can be seen is kept in a box as big as the render distance. A city's world is taller than that. */
@Mixin(Octree.class)
abstract class OctreeMixin {
  @ModifyExpressionValue(
      method = "<init>",
      at =
          @At(
              value = "INVOKE",
              target = "Lnet/minecraft/util/Mth;smallestEncompassingPowerOfTwo(I)I"))
  private int codecity$asTallAsTheWorld(
      int size, @Local(argsOnly = true, ordinal = 1) int worldTall) {
    if (!CitySky.isOver(Minecraft.getInstance().level)) return size;
    return Math.max(size, Mth.smallestEncompassingPowerOfTwo(worldTall));
  }
}
