package io.codecity.mod.mixin;

import io.codecity.mod.StartScreen;
import net.minecraft.client.gui.screens.worldselection.PresetEditor;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives CodeCity worlds a Customize button, which asks for the repo. */
@Mixin(WorldCreationUiState.class)
abstract class WorldCreationUiStateMixin {
  @Shadow
  public abstract WorldCreationUiState.WorldTypeEntry getWorldType();

  @Inject(method = "getPresetEditor", at = @At("HEAD"), cancellable = true)
  private void codecity$repo(CallbackInfoReturnable<PresetEditor> ci) {
    if (getWorldType().preset() != null && getWorldType().preset().is(StartScreen.PRESET))
      ci.setReturnValue((screen, settings) -> new StartScreen(screen));
  }
}
