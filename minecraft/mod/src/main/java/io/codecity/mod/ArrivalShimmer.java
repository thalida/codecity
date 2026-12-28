package io.codecity.mod;

import io.codecity.core.settings.ArrivalGlow;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.SettingsLoader;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;

/** Ribbons of the gem's light that drift over the screen on the way into a city, then clear. */
@Environment(EnvType.CLIENT)
final class ArrivalShimmer {
  private static final String PART = "The light on arrival";
  private static final int RIBBON = 3;
  /** How many waves of light are on the screen at once, and how fast they pass. */
  private static final double WAVES = 2.5;
  private static final double SPEED = 0.35;

  private static CityIcons next;
  private static CityIcons in;
  private static double since;

  private ArrivalShimmer() {}

  static void start() {
    HudElementRegistry.attachElementBefore(
        VanillaHudElements.CROSSHAIR, CodeCityMod.id("arrival"),
        g -> Safely.run(PART, () -> draw(g)));
  }

  static void arrivedIn(CityIcons city) {
    next = city;
  }

  static boolean isShown() {
    return in != null;
  }

  private static void draw(GuiGraphicsExtractor g) {
    CityIcons here = IconRenderer.here();
    double now = Util.getMillis() / 1000.0;
    // Behind a loading screen it would be over before anyone sees it.
    if (next != null && next == here && Minecraft.getInstance().gui.screen() == null) {
      in = next;
      next = null;
      since = now;
    }
    if (in == null) return;
    ArrivalGlow glow = SettingsLoader.arrivalGlow();
    double left = in == here ? glow.left(now - since) : 0;
    if (left == 0 || glow.strength() == 0) {
      in = null;
      return;
    }
    GemLook gem = SettingsLoader.gem();
    int high = g.guiHeight();
    for (int x = 0; x < g.guiWidth(); x += RIBBON) {
      double across = (double) x / g.guiWidth();
      double wave = Math.sin(2 * Math.PI * (across * WAVES + (now - since) * SPEED));
      double thick = left * glow.strength() * (0.6 + 0.4 * wave);
      int color = gem.light(now, across);
      int top = ARGB.color((int) (255 * thick), color);
      int low = ARGB.color((int) (255 * thick * 0.35), color);
      g.fillGradient(x, 0, x + RIBBON, high, top, low);
    }
  }
}
