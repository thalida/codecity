package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;

/**
 * What the big map says about something, in the game's own tooltip. With as much room around it and
 * between its parts as cards have.
 *
 * @param parts from top to bottom. Lines of one part belong together
 */
@Environment(EnvType.CLIENT)
record MapTip(List<List<Component>> parts) implements ClientTooltipComponent {
  /** How high a line is, and how much of the room around it the game's tooltip already has. */
  private static final int LINE = 10;
  private static final int THERE = 3;
  private static final int ROOM = Card.EDGE - THERE;

  static void draw(
      GuiGraphicsExtractor g, Font font, List<List<Component>> parts, int x, int y) {
    MapTip tip = new MapTip(parts.stream().filter(p -> !p.isEmpty()).toList());
    g.nextStratum();
    g.tooltip(font, List.of(tip), x, y, DefaultTooltipPositioner.INSTANCE, null, 0);
  }

  private static int apart() {
    return (int) Math.round(LINE * SettingsLoader.fileCardRoom());
  }

  @Override
  public int getHeight(Font font) {
    int lines = parts.stream().mapToInt(List::size).sum();
    return 2 * ROOM + lines * LINE + (parts.size() - 1) * apart();
  }

  @Override
  public int getWidth(Font font) {
    return 2 * ROOM + parts.stream().flatMap(List::stream).mapToInt(font::width).max().orElse(0);
  }

  @Override
  public void extractText(GuiGraphicsExtractor g, Font font, int x, int y) {
    int at = y + ROOM;
    for (List<Component> part : parts) {
      for (Component line : part) {
        g.text(font, line, x + ROOM, at, 0xFFFFFFFF, true);
        at += LINE;
      }
      at += apart();
    }
  }
}
