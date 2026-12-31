package io.codecity.mod;

import io.codecity.core.settings.NameLook;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TitleLook;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

/** Writes the city's name across the screen of whoever arrives, in the letters it has in the sky. */
@Environment(EnvType.CLIENT)
public final class CityTitle {
  private static final String PART = "The city's name";
  /** Free on both sides, for a name that would be wider than the screen. */
  private static final int EDGE = 16;
  /** Where the middle of the name is, as a share of the screen, clear of what you look at. */
  private static final double DOWN = 0.36;
  private static final int UNDER = 8;
  /** Text the game would have to draw nearly clear it draws solid. */
  private static final int FAINTEST = 8;

  private static CityIcons next;
  private static CityIcons shown;
  private static int ticks;

  private CityTitle() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(mc -> Safely.run(PART, () -> tick(mc)));
    HudElementRegistry.attachElementAfter(
        VanillaHudElements.TITLE_AND_SUBTITLE, CodeCityMod.id("city_title"),
        g -> Safely.run(PART, () -> draw(g)));
  }

  public static boolean isShown() {
    return shown != null;
  }

  /** How much of the name over the gem shows, from 0 to 1. It only comes once this one is gone. */
  static double after() {
    if (shown != null || next != null && next == IconRenderer.here()) return 0;
    TitleLook look = SettingsLoader.title();
    double part = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    double at = (ticks + part) / SharedConstants.TICKS_PER_SECOND - 2 * look.fade() - look.stay();
    return look.fade() == 0 ? 1 : Math.clamp(at / look.fade(), 0, 1);
  }

  static void arrivedIn(CityIcons city) {
    next = city;
  }

  private static void tick(Minecraft mc) {
    CityIcons here = IconRenderer.here();
    if (!mc.isPaused()) ticks++;
    if (shown != here || clear(ticks) == 0 && ticks > 1) shown = null;
    // Behind a loading screen it would be gone before anyone sees it.
    if (next == null || next != here || mc.gui.screen() != null) return;
    next = null;
    if (!SettingsLoader.title().shown() || here.gem().name().isEmpty()) return;
    shown = here;
    ticks = 0;
  }

  /** How much of it shows by then, from 0 to 1. */
  private static double clear(double ticks) {
    TitleLook look = SettingsLoader.title();
    double at = ticks / SharedConstants.TICKS_PER_SECOND;
    double left = 2 * look.fade() + look.stay() - at;
    if (left <= 0) return 0;
    return look.fade() == 0 ? 1 : Math.min(1, Math.min(at, left) / look.fade());
  }

  private static void draw(GuiGraphicsExtractor g) {
    if (shown == null) return;
    Minecraft mc = Minecraft.getInstance();
    double at = ticks + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    int solid = (int) Math.round(255 * clear(at));
    if (solid < FAINTEST) return;
    TitleLook look = SettingsLoader.title();
    NameLook name = SettingsLoader.cityName();
    BlockLetters letters = CityName.letters(shown.gem().name());
    double dot = Math.min(look.size(), (g.guiWidth() - 2.0 * EDGE) / letters.wide());
    double top = g.guiHeight() * DOWN - dot * letters.dots().length / 2;
    double moved = at / SharedConstants.TICKS_PER_SECOND * name.speed();
    g.pose().pushMatrix();
    g.pose().translate((float) ((g.guiWidth() - dot * letters.wide()) / 2), (float) top);
    g.pose().scale((float) dot, (float) dot);
    letters(g, letters, name, new LetterColors(letters, name, SettingsLoader.gem(), moved), solid);
    g.pose().popMatrix();
    if (!look.about()) return;
    g.centeredText(
        mc.font, about(shown), g.guiWidth() / 2,
        (int) (top + dot * (letters.dots().length + name.deep())) + UNDER,
        ARGB.color(solid, 0xFFFFFF));
  }

  /** The dark edge, the letters' own undersides, then their fronts. */
  private static void letters(
      GuiGraphicsExtractor g, BlockLetters letters, NameLook look, LetterColors colors, int solid) {
    int deep = (int) Math.round(look.deep());
    int edge = ARGB.color(solid, look.edge());
    int tall = letters.dots().length;
    for (int row = 0; row < tall + deep; row++) {
      int from = -1;
      for (int x = 0; x <= letters.wide(); x++) {
        boolean dark = x < letters.wide() && isDark(letters, x, row, deep);
        if (dark && from < 0) from = x;
        if (dark || from < 0) continue;
        g.fill(from, row, x, row + 1, edge);
        from = -1;
      }
    }
    for (int row = 0; row < tall; row++)
      for (int x = 0; x < letters.wide(); x++)
        if (letters.has(x, row))
          g.fill(x, row, x + 1, row + 1, ARGB.color(solid, colors.at(x, row)));
  }

  /** Whether the edge shows there, and not a letter in front of it. */
  private static boolean isDark(BlockLetters letters, int x, int row, int deep) {
    if (letters.has(x, row)) return false;
    for (int up = 0; up <= deep; up++) if (letters.edged(x, row - up)) return true;
    return false;
  }

  private static String about(CityIcons city) {
    return many(city.icons().size(), "file") + " \u00b7 "
        + many(Math.max(0, city.streets().size() - 1), "folder");
  }

  private static String many(int count, String what) {
    return String.format("%,d %s%s", count, what, count == 1 ? "" : "s");
  }
}
