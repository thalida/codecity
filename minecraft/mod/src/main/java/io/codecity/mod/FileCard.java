package io.codecity.mod;

import io.codecity.core.city.FileIcons;
import io.codecity.core.layout.LayoutEngine;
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
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A card along the top of the screen about the file whose building someone looks at, or else the
 * folder whose street they're on.
 */
@Environment(EnvType.CLIENT)
public final class FileCard {
  private static final int WHITE = 0xFFFFFFFF;
  private static final int QUIET = 0xFFB8B2C8;
  private static final int PAD = 6;
  private static final int ICON = 24;
  private static final int LINE = 11;
  /** Between its three parts: what it is, what is in it, and the way to its door. */
  private static final int GAP = 6;
  /** One icon's part of the sheet, in pixels of any size, since only its share of it counts. */
  private static final int CELL = 128;
  /** A door this close is one you're at, whichever way you look. */
  private static final double AT_DOOR = 5;
  /** How far aside a door can be and still be right ahead, in degrees. */
  private static final double AHEAD = 25;

  private static final String BETWEEN = "  ·  ";
  private static final String PART = "The card";

  private static CityIcons.Icon seen;
  private static CityIcons.Street on;
  /** What someone looks at, which the card is about once that stays the same for long enough. */
  private static Object next;
  private static int ticks;
  private static List<CityIcons.Icon> seenIn = List.of();

  /** A line on the card. */
  private record Line(String says, int color) {}

  /**
   * What a card says.
   *
   * @param in the folder it's in, or its own path, and empty when the name says it all
   * @param last a line at the bottom, or null
   * @param door where that line's arrow points, or null for no arrow
   */
  private record Says(
      String icon, int color, String name, String in, List<Line> lines, Line last, Door door) {}

  /**
   * The way to a front door.
   *
   * @param turn how far to turn clockwise to face it, in degrees
   * @param hidden whether the building itself is in the way
   * @param away in blocks
   */
  public record Door(double turn, boolean hidden, double away) {
    private String says() {
      return hidden ? "Front door on another side" : "Front door";
    }

    /** Nobody needs to be told where it is. */
    boolean found() {
      return !hidden && (away < AT_DOOR || Math.abs(turn) < AHEAD);
    }
  }

  private FileCard() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(mc -> Safely.run(PART, () -> look(mc)));
    HudElementRegistry.attachElementAfter(
        VanillaHudElements.CROSSHAIR, CodeCityMod.id("file_card"),
        g -> Safely.run(PART, () -> draw(g)));
  }

  private static void look(Minecraft mc) {
    List<CityIcons.Icon> city = IconRenderer.inCity();
    boolean flying = mc.player != null && mc.player.getAbilities().flying;
    double most = SettingsLoader.fileCardDistance(flying);
    Entity eye = mc.getCameraEntity();
    if (city != seenIn || most == 0 || eye == null || city.isEmpty()) {
      seenIn = city;
      next = null;
      seen = null;
      on = null;
      return;
    }
    Object now = target(city, eye, most);
    ticks = now == next ? ticks + 1 : 0;
    next = now;
    // The last card stays until then, so it doesn't flicker as someone looks around.
    if (ticks < SettingsLoader.fileCardDelay() * SharedConstants.TICKS_PER_SECOND) return;
    seen = now instanceof CityIcons.Icon file ? file : null;
    on = now instanceof CityIcons.Street street ? street : null;
  }

  /** The file or street someone looks at, or else the street they're on, or null. */
  private static Object target(List<CityIcons.Icon> city, Entity eye, double most) {
    Vec3 from = eye.getEyePosition(1);
    HitResult hit = eye.pick(most, 1, false);
    BlockPos at =
        hit.getType() == HitResult.Type.BLOCK ? ((BlockHitResult) hit).getBlockPos() : null;
    CityIcons.Icon file = at == null ? null : file(city, at);
    CityIcons.Street street = street(from, hit.getLocation(), at);
    // Whichever is nearer, and a street's name hangs in front of the buildings on it.
    if (file == null || street != null && isSign(street, from, hit.getLocation())) return street;
    return file;
  }

  /** The file or street someone looks at now, which the card may still be waiting for, or null. */
  static Object lookedAt() {
    return next;
  }

  /** The file the card is about, or null. */
  static CityIcons.Icon file() {
    return seen;
  }

  /** The folder the card is about, or null. */
  static CityIcons.Street street() {
    return on;
  }

  private static CityIcons.Icon file(List<CityIcons.Icon> city, BlockPos at) {
    // Mostly the same one as a moment ago, and a city can have very many.
    if (seen != null && seen.base().contains(at.getX(), at.getZ())) return seen;
    for (CityIcons.Icon i : city) if (i.base().contains(at.getX(), at.getZ())) return i;
    return null;
  }

  private static CityIcons.Street street(Vec3 eye, Vec3 to, BlockPos at) {
    CityIcons.Street under = null;
    for (CityIcons.Street s : IconRenderer.streets()) {
      if (isSign(s, eye, to) || at != null && isEntrance(s, at)) return s;
      boolean over = s.road().contains((int) Math.floor(eye.x), (int) Math.floor(eye.z));
      if (over && eye.y < s.y() + s.width()) under = s;
    }
    return under;
  }

  private static boolean isSign(CityIcons.Street s, Vec3 eye, Vec3 to) {
    // Measuring a name is slow, and most of a city's streets are far past what someone looks at.
    double away = eye.distanceTo(new Vec3(s.x(), s.y(), s.z()));
    return away - s.width() - s.deep() <= eye.distanceTo(to)
        && StreetNameRenderer.isSeen(s, eye, to);
  }

  /** Whether a block is part of what stands at the start of a street, not the ground there. */
  private static boolean isEntrance(CityIcons.Street s, BlockPos at) {
    double away = Math.max(Math.abs(at.getX() + 0.5 - s.x()), Math.abs(at.getZ() + 0.5 - s.z()));
    return at.getY() > s.ground()
        && at.getY() <= s.y()
        && away <= s.width() / 2
        && s.road().contains(at.getX(), at.getZ());
  }

  private static void draw(GuiGraphicsExtractor g) {
    Minecraft mc = Minecraft.getInstance();
    Entity eye = mc.getCameraEntity();
    if (eye == null) return;
    // From up in the air there is no way to a door to follow.
    boolean flying = mc.player.getAbilities().flying;
    int room = g.guiWidth() - 2 * PAD;
    if (seen != null)
      draw(
          g, seen, flying ? null : toDoor(seen, eye.getEyePosition(1), eye.getViewYRot(1)), PAD,
          PAD, room);
    else if (on != null) draw(g, on, PAD, PAD, room);
  }

  /** Where its front door is from here. */
  static Door toDoor(CityIcons.Icon file, Vec3 eye, double yaw) {
    Vec3 door = new Vec3(file.doorX(), eye.y, file.doorZ());
    BlockRect r = file.base();
    AABB plot = new AABB(r.minX(), eye.y - 1, r.minZ(), r.maxX(), eye.y + 1, r.maxZ());
    return new Door(
        Heading.turn(door.x - eye.x, door.z - eye.z, yaw),
        plot.deflate(1, 0, 1).clip(eye, door).isPresent(),
        eye.distanceTo(door));
  }

  /**
   * Draws a file's card where the settings put it in its room, made smaller if it's wider than that.
   *
   * @param door null to leave the way there out
   */
  public static void draw(
      GuiGraphicsExtractor g, CityIcons.Icon file, Door door, int left, int top, int room) {
    boolean points =
        door != null && SettingsLoader.fileCardPointsToDoor() && !door.found() && file.built();
    Line last = points ? new Line(door.says(), WHITE) : null;
    if (!file.built()) last = new Line("This building couldn't be made", WHITE);
    LocalDate today = LocalDate.now();
    draw(
        g,
        new Says(
            file.name(), IconRenderer.color(file), file.file(), file.folder(),
            lines(file.facts().contents(), file.facts().age(today), file.facts().dates()),
            last, points ? door : null),
        left, top, room);
  }

  /** Draws a folder's card. */
  public static void draw(
      GuiGraphicsExtractor g, CityIcons.Street s, int left, int top, int room) {
    boolean fog = CityLife.living(s).fog() > 0 && SettingsLoader.streetFog() > 0;
    draw(
        g,
        new Says(
            FileIcons.FOLDER, WHITE, s.name(), path(s),
            lines(s.facts().contents(), s.facts().age(LocalDate.now()), s.facts().dates()),
            fog ? new Line("Fog: left alone longer than most", QUIET) : null, null),
        left, top, room);
  }

  /** Its folder's full path, or nothing where that is just its name again. */
  private static String path(CityIcons.Street s) {
    boolean same = s.path().equals(LayoutEngine.ROOT_PATH) || s.path().equals(s.name());
    return same ? "" : s.path();
  }

  private static void draw(GuiGraphicsExtractor g, Says says, int left, int top, int room) {
    Font font = Minecraft.getInstance().font;
    FormattedCharSequence name =
        Component.literal(says.name).withStyle(ChatFormatting.BOLD).getVisualOrderText();
    int arrow = says.door == null ? 0 : font.width(says.last.says) + PAD;
    int beside = ICON + PAD;
    int wide = beside + Math.max(font.width(name), font.width(says.in));
    for (Line l : says.lines) wide = Math.max(wide, font.width(l.says));
    int high = ICON + GAP + tall(says.lines.size(), font);
    if (says.last != null) {
      wide = Math.max(wide, font.width(says.last.says) + (says.door == null ? 0 : PAD + LINE));
      high += GAP + tall(1, font);
    }
    // The game draws a tooltip's frame around what is inside it.
    int frame = TooltipRenderUtil.PADDING_LEFT + 1;
    float size = Math.min(1, (float) room / (wide + 2 * frame));
    double free = room - (wide + 2 * frame) * size;
    g.pose().pushMatrix();
    g.pose()
        .translate(
            (float) (left + free * SettingsLoader.fileCardPlace() + frame * size),
            top + frame * size);
    g.pose().scale(size, size);
    TooltipRenderUtil.extractTooltipBackground(g, 0, 0, wide, high, null);
    icon(g, says.icon, says.color);
    int y = (ICON - tall(says.in.isEmpty() ? 1 : 2, font)) / 2 + 1;
    g.text(font, name, beside, y, WHITE, true);
    if (!says.in.isEmpty()) g.text(font, says.in, beside, y + LINE, QUIET, true);
    y = ICON + GAP;
    for (Line l : says.lines) {
      g.text(font, l.says, 0, y, l.color, true);
      y += LINE;
    }
    if (says.last != null) {
      y += GAP - (LINE - font.lineHeight);
      g.text(font, says.last.says, 0, y, says.last.color, true);
    }
    if (says.door != null) arrow(g, says.door, arrow + LINE / 2, y + LINE / 2 - 2);
    g.pose().popMatrix();
  }

  private static int tall(int lines, Font font) {
    return lines * LINE - (LINE - font.lineHeight);
  }

  private static List<Line> lines(List<String> contents, String age, List<String> dates) {
    List<Line> out = new ArrayList<>();
    List<String> about = new ArrayList<>(contents);
    if (age != null) about.add(age);
    out.add(new Line(String.join(BETWEEN, about), WHITE));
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

  private static void icon(GuiGraphicsExtractor g, String name, int color) {
    FileIcons.Spot s = FileIcons.spot(name);
    int sheetWide = Math.round(CELL / (s.right() - s.left()));
    int sheetHigh = Math.round(CELL / (s.bottom() - s.top()));
    g.blit(
        GuiPipeline.TEXTURED, IconRenderer.SHEET, 0, 0, s.left() * sheetWide, s.top() * sheetHigh,
        ICON, ICON, CELL, CELL, sheetWide, sheetHigh, color);
  }
}
