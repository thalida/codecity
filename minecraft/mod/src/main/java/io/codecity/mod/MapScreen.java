package io.codecity.mod;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Unfolds the map someone holds, to show the whole city. */
@Environment(EnvType.CLIENT)
final class MapScreen extends Screen {
  MapScreen(Component name) {
    super(name);
  }

  @Override
  public void added() {
    super.added();
    MapDrawer.unfold(true);
  }

  @Override
  public void removed() {
    MapDrawer.unfold(false);
    super.removed();
  }

  /** The click that unfolded it folds it up again. */
  @Override
  public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
    if (click.button() != InputConstants.MOUSE_BUTTON_RIGHT) return super.mouseClicked(click, twice);
    onClose();
    return true;
  }

  /** What it's about is in the player's hands, so nothing may cover those. */
  @Override
  public void extractBackground(GuiGraphicsExtractor g) {}

  @Override
  public boolean isPauseScreen() {
    return false;
  }
}
