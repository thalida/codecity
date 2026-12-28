package io.codecity.mod;

import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TitleLook;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Writes the city's name across the screen of whoever arrives, as one of the game's own titles. */
@Environment(EnvType.CLIENT)
final class CityTitle {
  /** How many times bigger than other text the game writes a title. */
  private static final int BIG = 4;

  private static CityIcons next;
  private static boolean shown;

  private CityTitle() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(mc -> Safely.run("The city's name", () -> tick(mc)));
  }

  static boolean isShown() {
    return shown;
  }

  static void arrivedIn(CityIcons city) {
    next = city;
  }

  private static void tick(Minecraft mc) {
    CityIcons here = IconRenderer.here();
    if (shown && here == null) {
      shown = false;
      mc.gui.hud.clearTitles();
    }
    // Behind a loading screen it would be gone before anyone sees it.
    if (next == null || next != here || mc.gui.screen() != null) return;
    next = null;
    show(here);
  }

  private static void show(CityIcons city) {
    TitleLook look = SettingsLoader.title();
    String path = city.gem().name();
    if (!look.shown() || path.isEmpty()) return;
    Minecraft mc = Minecraft.getInstance();
    int slash = path.lastIndexOf('/');
    Component name = colored(path.substring(slash + 1), SettingsLoader.gem());
    MutableComponent about = Component.empty().withStyle(ChatFormatting.WHITE);
    if (look.about()) {
      if (slash > 0) about.append(path.substring(0, slash) + " \u00b7 ");
      about.append(
          many(city.icons().size(), "file") + " \u00b7 "
              + many(Math.max(0, city.streets().size() - 1), "folder"));
    }
    int fade = ticks(look.fade());
    mc.gui.hud.setTimes(fade, ticks(look.stay()), fade);
    // The game cuts off a title wider than the screen, and the line under it is half as big.
    boolean fits = mc.font.width(name) * BIG <= mc.getWindow().getGuiScaledWidth();
    mc.gui.hud.setSubtitle(fits ? about : name);
    mc.gui.hud.setTitle(fits ? name : Component.empty());
    shown = true;
  }

  /** Each letter in the next of the gem's colors. */
  private static Component colored(String name, GemLook gem) {
    MutableComponent out = Component.empty().withStyle(ChatFormatting.BOLD);
    int[] letters = name.codePoints().toArray();
    for (int i = 0; i < letters.length; i++)
      out.append(
          Component.literal(Character.toString(letters[i]))
              .withColor(gem.across((double) i / letters.length)));
    return out;
  }

  private static String many(int count, String what) {
    return String.format("%,d %s%s", count, what, count == 1 ? "" : "s");
  }

  private static int ticks(double seconds) {
    return (int) Math.round(seconds * SharedConstants.TICKS_PER_SECOND);
  }
}
