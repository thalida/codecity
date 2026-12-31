package io.codecity.mod;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Unfolds the map someone holds, with the way out of the city under it. */
@Environment(EnvType.CLIENT)
final class MapScreen extends Screen {
  private static final int WIDE = 150;
  private static final int HIGH = 20;
  private static final int APART = 4;

  MapScreen(Component name) {
    super(name);
  }

  @Override
  protected void init() {
    int y = height - HIGH - APART;
    addRenderableWidget(
        Button.builder(Component.literal("Back to the lobby"), b -> go())
            .bounds(width / 2 - WIDE - APART / 2, y, WIDE, HIGH)
            .build());
    addRenderableWidget(
        Button.builder(Component.literal("Fold it up"), b -> onClose())
            .bounds(width / 2 + APART / 2, y, WIDE, HIGH)
            .build());
  }

  private void go() {
    ClientPlayNetworking.send(CityTravel.Left.INSTANCE);
    onClose();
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
