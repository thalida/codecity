package io.codecity.mod.mixin;

import io.codecity.core.client.RepoAddress;
import io.codecity.mod.StartInCity;
import io.codecity.mod.StartScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers which city a new CodeCity world starts in, and asks if nobody has said. */
@Mixin(CreateWorldScreen.class)
abstract class CreateWorldScreenMixin {
  @Shadow
  public abstract WorldCreationUiState getUiState();

  @Shadow
  private void onCreate() {}

  @Inject(method = "onCreate", at = @At("HEAD"), cancellable = true)
  private void codecity$start(CallbackInfo ci) {
    var made = getUiState().getWorldType().preset();
    if (made == null || !made.is(StartScreen.PRESET)) return;
    RepoAddress repo = StartScreen.repo();
    if (repo != null) {
      StartInCity.in(repo, getUiState().getTargetFolder());
      return;
    }
    var screen = (CreateWorldScreen) (Object) this;
    Minecraft.getInstance()
        .gui
        .setScreen(new StartScreen(screen, "selectWorld.create", this::onCreate));
    ci.cancel();
  }
}
