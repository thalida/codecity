package io.codecity.mod;

import io.codecity.core.city.CityLoader.Stage;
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
  /** Like the bar the game itself starts with. */
  private static final int EMPTY = 0xFF000000;
  private static final int DONE = 0xFF00FF00;
  private static final int BAR_WIDE = 200;
  private static final int BAR_HIGH = 12;
  private static final int ABOVE_MIDDLE = 110;
  private static final int GAP = 20;
  private static final int BETWEEN = 9;
  /** Over the button, however low the window is. */
  private static final int LEAST = 10;
  private static final int EDGE = 2;
  private static final int MARK = 5;
  private static final int LATER = 0xFF606060;
  private static final String CHECK = "✔";
  private static final int BUTTON = 100;
  private static final float NAME = 2;

  private LoadingLook() {}

  static Button cancel(int width, int height, Runnable then) {
    return Button.builder(Component.translatable("gui.cancel"), b -> then.run())
        .bounds((width - BUTTON) / 2, buttonAt(height), BUTTON, Button.DEFAULT_HEIGHT)
        .build();
  }

  private static int buttonAt(int height) {
    return height * 3 / 4;
  }

  static void draw(GuiGraphicsExtractor g, Font font, String name, Step step) {
    int middle = g.guiWidth() / 2;
    float size = Math.min(NAME, (float) (g.guiWidth() - 2 * GAP) / font.width(name));
    int high =
        Math.round(font.lineHeight * size) + 2 * GAP + GAP / 2 + BAR_HIGH + font.lineHeight
            + Stage.values().length * (font.lineHeight + BETWEEN) - BETWEEN;
    int lowest = buttonAt(g.guiHeight()) - LEAST - high;
    int y = Math.max(LEAST, Math.min(g.guiHeight() / 2 - ABOVE_MIDDLE, lowest));
    g.pose().pushMatrix();
    g.pose().translate(middle, y);
    g.pose().scale(size, size);
    g.centeredText(font, name, 0, 0, WHITE);
    g.pose().popMatrix();
    y += Math.round(font.lineHeight * size) + GAP;
    y = stages(g, font, step.stage(), middle, y) + GAP;
    if (step.percent() == null) {
      String says = step.detail().isEmpty() ? LoadingDotsText.get(Util.getMillis()) : step.detail();
      g.centeredText(font, says, middle, y, GRAY);
      return;
    }
    g.centeredText(font, step.detail(), middle, y, GRAY);
    y += font.lineHeight + GAP / 2;
    int left = middle - BAR_WIDE / 2;
    int right = left + BAR_WIDE;
    int inside = BAR_WIDE - 2 * EDGE;
    g.fill(left, y, right, y + BAR_HIGH, WHITE);
    g.fill(left + 1, y + 1, right - 1, y + BAR_HIGH - 1, EMPTY);
    g.fill(
        left + EDGE, y + EDGE, left + EDGE + inside * step.percent() / 100, y + BAR_HIGH - EDGE,
        DONE);
  }

  /** Every stage under the other, the one it is at in white and those behind it checked off. */
  private static int stages(GuiGraphicsExtractor g, Font font, Stage at, int middle, int y) {
    int wide = 0;
    for (Stage s : Stage.values()) wide = Math.max(wide, font.width(s.label));
    int left = middle - wide / 2;
    for (Stage s : Stage.values()) {
      int order = s.compareTo(at);
      if (order < 0) g.text(font, CHECK, left - font.width(CHECK) - MARK, y, DONE, true);
      g.text(font, s.label, left, y, order == 0 ? WHITE : order < 0 ? GRAY : LATER, true);
      y += font.lineHeight + BETWEEN;
    }
    return y - BETWEEN;
  }
}
