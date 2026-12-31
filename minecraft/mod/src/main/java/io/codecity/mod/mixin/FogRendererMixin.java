package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.codecity.mod.CityAir;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game hides all that is farther away than chunks are shown, and counts height as that too. */
@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
  @ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
  private FogData codecity$fromAbove(
      FogData fog,
      @Local(argsOnly = true) Camera camera,
      @Local(argsOnly = true) ClientLevel level) {
    CityAir.seenFromAbove(fog, camera, level);
    return fog;
  }
}
