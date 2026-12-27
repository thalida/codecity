package io.codecity.mod;

import io.codecity.core.city.FileIcons;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Heading;
import io.codecity.core.settings.SettingsLoader;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A card at the top of the screen about the file whose building someone looks at. */
@Environment(EnvType.CLIENT)
public final class FileCard {
  private static final int BACK = 0xD0100C1C;
  private static final int WHITE = 0xFFFFFFFF;
  private static final int QUIET = 0xFFB8B2C8;
  private static final int PAD = 6;
  private static final int ICON = 24;
  private static final int LINE = 11;
  private static final int EDGE = 2;
  /** Sets the line about the door apart from what is about the file. */
  private static final int GAP = 6;
  /** One icon's part of the sheet, in pixels of any size, since only its share of it counts. */
  private static final int CELL = 128;

  private static final String BETWEEN = "  ·  ";

  private static CityIcons.Icon seen;
  private static List<CityIcons.Icon> seenIn = List.of();

  /** A line on the card. */
  private record Line(String says, int color) {}

  /**
   * The way to a front door.
   *
   * @param turn how far to turn clockwise to face it, in degrees
   * @param hidden whether the building itself is in the way
   */
  public record Door(double turn, boolean hidden) {
    private String says() {
      return hidden ? "Front door on another side" : "Front door";
    }
  }

  private static final String PART = "The file card";

  private FileCard() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(
        mc -> Safely.run(PART, () -> seen = lookedAt(mc)));
    HudElementRegistry.attachElementAfter(
        VanillaHudElements.CROSSHAIR, CodeCityMod.id("file_card"),
        g -> Safely.run(PART, () -> draw(g)));
  }

  /** The file whose plot holds the block in the middle of the screen, or null. */
  static CityIcons.Icon lookedAt(Minecraft mc) {
    double most = SettingsLoader.fileCardDistance();
    Entity eye = mc.getCameraEntity();
    List<CityIcons.Icon> city = IconRenderer.inCity();
    boolean same = city == seenIn;
    seenIn = city;
    if (most == 0 || eye == null || city.isEmpty()) return null;
    HitResult hit = eye.pick(most, 1, false);
    if (hit.getType() != HitResult.Type.BLOCK) return null;
    var at = ((BlockHitResult) hit).getBlockPos();
    // Mostly the same one as a moment ago, and a city can have very many.
    if (same && seen != null && seen.base().contains(at.getX(), at.getZ())) return seen;
    for (CityIcons.Icon i : city)
      if (i.base().contains(at.getX(), at.getZ())) return i;
    return null;
  }

  private static void draw(GuiGraphicsExtractor g) {
    Minecraft mc = Minecraft.getInstance();
    Entity eye = mc.getCameraEntity();
    if (seen == null || eye == null) return;
    Door door = toDoor(seen, eye.getEyePosition(1), eye.getViewYRot(1));
    draw(g, seen, door, g.guiWidth() / 2, PAD, g.guiWidth() - 2 * PAD);
  }

  /** Where its front door is from here. */
  static Door toDoor(CityIcons.Icon file, Vec3 eye, double yaw) {
    Vec3 door = new Vec3(file.doorX(), eye.y, file.doorZ());
    BlockRect r = file.base();
    AABB plot = new AABB(r.minX(), eye.y - 1, r.minZ(), r.maxX(), eye.y + 1, r.maxZ());
    return new Door(
        Heading.turn(door.x - eye.x, door.z - eye.z, yaw),
        plot.deflate(1, 0, 1).clip(eye, door).isPresent());
  }

  /**
   * Draws a card, made smaller if it's wider than its room.
   *
   * @param middle where its middle goes
   */
  public static void draw(
      GuiGraphicsExtractor g, CityIcons.Icon file, Door door, int middle, int top, int room) {
    Font font = Minecraft.getInstance().font;
    List<Line> lines = lines(file);
    boolean points = SettingsLoader.fileCardPointsToDoor();
    int arrow = 0;
    if (points) {
      lines.add(new Line(door.says(), WHITE));
      arrow = font.width(door.says()) + PAD;
    }
    int text = lines.stream().mapToInt(l -> font.width(l.says)).max().orElse(0);
    text = Math.max(text, arrow + LINE);
    int wide = EDGE + PAD + ICON + PAD + text + PAD;
    int high = 2 * PAD + lines.size() * LINE - (LINE - font.lineHeight) + (points ? GAP : 0);
    float size = Math.min(1, (float) room / wide);
    int color = IconRenderer.color(file);
    g.pose().pushMatrix();
    g.pose().translate(middle - wide * size / 2, top);
    g.pose().scale(size, size);
    g.fill(0, 0, wide, high, BACK);
    g.fill(0, 0, EDGE, high, color);
    icon(g, file, EDGE + PAD, PAD, color);
    int y = PAD;
    for (Line l : lines) {
      if (points && l == lines.getLast()) y += GAP;
      g.text(font, l.says, EDGE + PAD + ICON + PAD, y, l.color, false);
      y += LINE;
    }
    if (points) arrow(g, door, EDGE + PAD + ICON + PAD + arrow + LINE / 2, y - LINE / 2 - 2);
    g.pose().popMatrix();
  }

  private static List<Line> lines(CityIcons.Icon file) {
    List<Line> out = new ArrayList<>();
    out.add(new Line(file.file(), IconRenderer.color(file)));
    if (!file.folder().isEmpty()) out.add(new Line(file.folder(), QUIET));
    List<String> about = new ArrayList<>(file.facts().contents());
    String age = file.facts().age(LocalDate.now());
    if (age != null) about.add(age);
    out.add(new Line(String.join(BETWEEN, about), WHITE));
    List<String> dates = file.facts().dates();
    if (!dates.isEmpty()) out.add(new Line(String.join(BETWEEN, dates), QUIET));
    return out;
  }

  /** An arrowhead with a stem, around its middle. */
  private static void arrow(GuiGraphicsExtractor g, Door door, int x, int y) {
    g.pose().pushMatrix();
    g.pose().translate(x, y);
    g.pose().rotate((float) Math.toRadians(door.turn));
    for (int i = 0; i < 4; i++) g.fill(-i, i - 4, i + 1, i - 3, WHITE);
    g.fill(0, 0, 1, 5, WHITE);
    g.pose().popMatrix();
  }

  private static void icon(GuiGraphicsExtractor g, CityIcons.Icon file, int x, int y, int color) {
    FileIcons.Spot s = FileIcons.spot(file.name());
    int sheetWide = Math.round(CELL / (s.right() - s.left()));
    int sheetHigh = Math.round(CELL / (s.bottom() - s.top()));
    g.blit(
        GuiPipeline.TEXTURED, IconRenderer.SHEET, x, y, s.left() * sheetWide, s.top() * sheetHigh,
        ICON, ICON, CELL, CELL, sheetWide, sheetHigh, color);
  }
}
