package io.codecity.mod.mixin;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.CityAir;
import io.codecity.mod.CitySky;
import io.codecity.mod.GrassColor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives cities their own fog, light and grass, the way the game lets a biome or the weather. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
  @Inject(method = "addEnvironmentAttributeLayers", at = @At("RETURN"))
  private void codecity$air(
      EnvironmentAttributeSystem.Builder layers,
      CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> ci) {
    CityAir.addTo(ci.getReturnValue(), (ClientLevel) (Object) this);
  }

  @Inject(method = "calculateBlockTint", at = @At("HEAD"), cancellable = true)
  private void codecity$grass(
      BlockPos at, ColorResolver what, CallbackInfoReturnable<Integer> ci) {
    if (!CitySky.isOver((ClientLevel) (Object) this)) return;
    if (what == BiomeColors.GRASS_COLOR_RESOLVER) ci.setReturnValue(GrassColor.at(at));
    if (what == BiomeColors.FOLIAGE_COLOR_RESOLVER)
      ci.setReturnValue(SettingsLoader.wildLeaves());
  }
}
