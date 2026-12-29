package io.codecity.mod;

import io.codecity.core.city.CityLoader.Step;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.LoadingDotsText;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** How a wait for a city looks, laid out like the game's own screen for a world that loads. */
@Environment(EnvType.CLIENT)
final class LoadingLook {
  private static final int WHITE = 0xFFFFFFFF;
  private static final int GRAY = 0xFFA0A0A0;
  /** The game's own bar. */
  private static final int EMPTY = 0xFF000000;
  private static final int DONE = 0xFF00FF00;
  private static final int BAR_WIDE = 200;
  private static final int BAR_HIGH = 2;
  private static final int ABOVE_MIDDLE = 50;
  private static final int GAP = 14;
  private static final int BUTTON = 100;
  private static final float NAME = 2;

  private LoadingLook() {}

  static Button cancel(int width, int height, Runnable then) {
    return Button.builder(Component.translatable("gui.cancel"), b -> then.run())
        .bounds((width - BUTTON) / 2, height * 3 / 4, BUTTON, Button.DEFAULT_HEIGHT)
        .build();
  }

  static void draw(GuiGraphicsExtractor g, Font font, String name, Step step) {
    int middle = g.guiWidth() / 2;
    int y = g.guiHeight() / 2 - ABOVE_MIDDLE;
    float size = Math.min(NAME, (float) (g.guiWidth() - 2 * GAP) / font.width(name));
    g.pose().pushMatrix();
    g.pose().translate(middle, y);
    g.pose().scale(size, size);
    g.centeredText(font, name, 0, 0, WHITE);
    g.pose().popMatrix();
    y += Math.round(font.lineHeight * size) + GAP;
    g.centeredText(font, step.says(), middle, y, GRAY);
    y += font.lineHeight + GAP;
    if (step.percent() == null) {
      g.centeredText(font, LoadingDotsText.get(Util.getMillis()), middle, y, GRAY);
      return;
    }
    int left = middle - BAR_WIDE / 2;
    g.fill(left, y, left + BAR_WIDE, y + BAR_HIGH, EMPTY);
    g.fill(left, y, left + BAR_WIDE * step.percent() / 100, y + BAR_HIGH, DONE);
  }
}
