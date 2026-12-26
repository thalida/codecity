package io.codecity.editor.mixin;

import io.codecity.editor.Night;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the editor turn a city's night on and off without leaving its world. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
  @Inject(method = "addEnvironmentAttributeLayers", at = @At("RETURN"))
  private void codecity$night(
      EnvironmentAttributeSystem.Builder light,
      CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> ci) {
    Night.addTo(light, (ClientLevel) (Object) this);
  }
}
