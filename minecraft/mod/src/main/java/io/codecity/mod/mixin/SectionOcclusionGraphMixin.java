package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.codecity.mod.CitySky;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game draws no farther down than to the sides, so a city would be gone from high above it. */
@Mixin(SectionOcclusionGraph.class)
abstract class SectionOcclusionGraphMixin {
  @ModifyExpressionValue(
      method = "getRelativeFrom",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;abs(I)I"))
  private int codecity$anyHeight(int down) {
    return CitySky.isOver(Minecraft.getInstance().level) ? 0 : down;
  }
}
