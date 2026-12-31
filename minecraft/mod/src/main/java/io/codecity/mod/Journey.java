package io.codecity.mod;

import io.codecity.core.render.Shortened;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * The way to a repo's city, from picking it until arriving there. How far it is shows the whole
 * time as the game shows a boss, with a light that always moves so nobody thinks it's stuck.
 */
@Environment(EnvType.CLIENT)
final class Journey {
  private static final int WIDE = 182;
  private static final int BAR = 5;
  /** From the top of the words to the top of the bar, and to the top of the screen. */
  private static final int WORDS = 9;
  private static final int TOP = 3;
  static final int HIGH = WORDS + BAR;
  private static final Identifier EMPTY = sprite("purple_background");
  private static final Identifier FULL = sprite("purple_progress");
  private static final Identifier LIGHT = sprite("white_progress");
  /** How long the light takes from one end to the other, in milliseconds, and its share of it. */
  private static final int SWEEP = 1600;
  private static final double GLINT = 0.2;

  /** The repo someone is on their way to, or empty. */
  private static String to = "";
  private static String says = "";
  private static double done = -1;

  private Journey() {}

  static void start() {
    ClientPlayNetworking.registerGlobalReceiver(
        Atlas.Says.TYPE, (news, context) -> hears(news, context.client()));
    ClientPlayConnectionEvents.DISCONNECT.register((from, mc) -> mc.execute(() -> to = ""));
    HudElementRegistry.attachElementAfter(
        VanillaHudElements.CROSSHAIR, CodeCityMod.id("journey"),
        g -> {
          if (Minecraft.getInstance().gui.screen() instanceof AtlasScreen) return;
          draw(g, g.guiWidth() / 2, TOP, g.guiWidth() / 2);
        });
  }

  private static Identifier sprite(String part) {
    return Identifier.withDefaultNamespace("boss_bar/" + part);
  }

  /** Where someone is going, or empty. */
  static String to() {
    return to;
  }

  static void leaves(String repo) {
    to = repo;
    says = "On the way\u2026";
    done = -1;
  }

  /** Old news may still arrive after picking another repo. */
  private static void hears(Atlas.Says news, Minecraft mc) {
    if (to.isEmpty() && !news.over()) to = news.repo();
    if (!news.repo().equalsIgnoreCase(to)) return;
    says = news.text();
    done = news.done();
    if (!news.over()) return;
    to = "";
    if (mc.gui.screen() instanceof AtlasScreen open) open.stuck(news.text());
  }

  /** Draws nothing while nobody is going anywhere. @param room how wide the words can be */
  static void draw(GuiGraphicsExtractor g, int middle, int top, int room) {
    if (to.isEmpty()) return;
    Font font = Minecraft.getInstance().font;
    String step = " \u00b7 " + says;
    g.centeredText(
        font, Shortened.of(to, room - font.width(step), font::width) + step, middle, top, -1);
    int left = middle - WIDE / 2;
    int bar = top + WORDS;
    g.blitSprite(GuiPipeline.TEXTURED, EMPTY, left, bar, WIDE, BAR);
    int full = (int) (WIDE * Math.clamp(done, 0, 1));
    if (full > 0)
      g.blitSprite(GuiPipeline.TEXTURED, FULL, WIDE, BAR, 0, 0, left, bar, full, BAR);
    double at = Util.getMillis() % SWEEP / (double) SWEEP * (1 + GLINT) - GLINT;
    int light = (int) (WIDE * Math.max(0, at));
    int end = (int) (WIDE * Math.min(1, at + GLINT));
    g.blitSprite(
        GuiPipeline.TEXTURED, LIGHT, WIDE, BAR, light, 0, left + light, bar, end - light, BAR);
  }
}
