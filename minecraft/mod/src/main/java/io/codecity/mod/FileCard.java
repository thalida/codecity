package io.codecity.mod;

import io.codecity.core.city.FileFacts;
import io.codecity.core.city.FileIcons;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Heading;
import io.codecity.core.scan.Commit;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A card along the top of the screen about the file whose building someone looks at, the folder
 * whose entrance they look at, or the commit whose tree they look at.
 */
@Environment(EnvType.CLIENT)
public final class FileCard {
  private static final int WHITE = 0xFFFFFFFF;
  private static final int PAD = 6;
  private static final int ICON = 14;
  private static final int LINE = 11;
  /** The color next to someone's name. */
  private static final int DOT = 5;
  /** Between its three parts: what it is, what is in it, and the way to its door. */
  private static final int GAP = 4;
  /** The game's map paper, how far in it is torn, and how far from its edge the writing starts. */
  private static final int PAPER = 64;
  private static final int TORN = 8;
  private static final int EDGE = 9;
  /** One icon's part of the sheet, in pixels of any size, since only its share of it counts. */
  private static final int CELL = 128;
  /** A door this close is one you're at, whichever way you look. */
  private static final double AT_DOOR = 5;
  /** How far aside a door can be and still be right ahead, in degrees. */
  private static final double AHEAD = 25;

  private static final String COMMIT = "git";
  private static final String BETWEEN = "  ·  ";
  private static final String PART = "The card";

  private static CityIcons.Icon seen;
  private static CityIcons.Street on;
  private static CityForest.Standing tree;
  /** What someone looks at, which the card is about once that stays the same for long enough. */
  private static Object next;
  private static int ticks;
  private static List<CityIcons.Icon> seenIn = List.of();

  /**
   * What a card says.
   *
   * @param title on as many lines as it needs
   * @param people everyone to thank, by name
   * @param last a line at the bottom, or null
   * @param door where that line's arrow points, or null for no arrow
   */
  private record Says(
      String icon, int color, List<String> title, List<String> lines, List<String> people,
      String last, Door door) {}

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
      tree = null;
      return;
    }
    Object now = target(city, eye, most);
    ticks = now == next ? ticks + 1 : 0;
    next = now;
    // The last card stays until then, so it doesn't flicker as someone looks around.
    if (ticks < SettingsLoader.fileCardDelay() * SharedConstants.TICKS_PER_SECOND) return;
    seen = now instanceof CityIcons.Icon file ? file : null;
    on = now instanceof CityIcons.Street street ? street : null;
    tree = now instanceof CityForest.Standing standing ? standing : null;
  }

  /** What someone looks at, or else the street they're on if asked, or null. */
  private static Object target(List<CityIcons.Icon> city, Entity eye, double most) {
    Vec3 from = eye.getEyePosition(1);
    HitResult hit = eye.pick(most, 1, false);
    BlockPos at =
        hit.getType() == HitResult.Type.BLOCK ? ((BlockHitResult) hit).getBlockPos() : null;
    CityIcons.Icon file = at == null ? null : file(city, at);
    CityIcons.Street street = street(from, hit.getLocation(), at);
    // Whichever is nearer, and a street's name hangs in front of the buildings on it.
    CityForest.Standing tree = file != null || at == null ? null : Fireflies.at(at);
    boolean sign = street != null && isSign(street, from, hit.getLocation());
    if (tree != null && !sign) return tree;
    if (file == null || sign) return street;
    return file;
  }

  /** What someone looks at now, which the card may still be waiting for, or null. */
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

  /** The tree the card is about, or null. */
  static CityForest.Standing tree() {
    return tree;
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
      if (!SettingsLoader.fileCardOfStreet()) continue;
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
    else if (tree != null) draw(g, tree, PAD, PAD, room);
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
    String last = points ? door.says() : null;
    if (!file.built()) last = "This building couldn't be made";
    draw(
        g,
        new Says(
            file.name(), IconRenderer.color(file), List.of(file.file()),
            lines(file.facts().contents(), file.facts().dates(SettingsLoader.fileCardCreated())),
            List.of(), last, points ? door : null),
        left, top, room);
  }

  /** Draws a folder's card. */
  public static void draw(
      GuiGraphicsExtractor g, CityIcons.Street s, int left, int top, int room) {
    boolean fog = CityLife.living(s).fog() > 0 && SettingsLoader.streetFog() > 0;
    draw(
        g,
        new Says(
            FileIcons.FOLDER, WHITE, List.of(s.name()),
            lines(s.facts().contents(), s.facts().dates(SettingsLoader.fileCardCreated())),
            List.of(), fog ? "Fog: left alone longest" : null, null),
        left, top, room);
  }

  /** Draws a commit's card, with everyone who worked on it next to their firefly. */
  public static void draw(
      GuiGraphicsExtractor g, CityForest.Standing of, int left, int top, int room) {
    Commit commit = of.tree().commit();
    double size =
        pixels(SettingsLoader.fileCardSize() * SettingsLoader.fileCardName())
            / Minecraft.getInstance().getWindow().getGuiScale();
    int widest = (int) (g.guiWidth() * SettingsLoader.fileCardWidest() / size);
    List<String> title = new ArrayList<>();
    Minecraft.getInstance()
        .font
        .getSplitter()
        .splitLines(
            commit.subject(), widest, Style.EMPTY, false,
            (style, from, to) -> title.add(commit.subject().substring(from, to).strip()));
    draw(
        g,
        new Says(
            COMMIT, WHITE, title, List.of(String.join(BETWEEN, FileFacts.of(commit))),
            commit.authors(), null, null),
        left, top, room);
  }

  private static void draw(GuiGraphicsExtractor g, Says says, int left, int top, int room) {
    Font font = Minecraft.getInstance().font;
    int ink = SettingsLoader.fileCardInk();
    int arrow = says.door == null ? 0 : font.width(says.last) + PAD;
    double text = pixels(SettingsLoader.fileCardSize());
    double name = pixels(SettingsLoader.fileCardSize() * SettingsLoader.fileCardName());
    float bigger = (float) (name / text);
    int icon = Math.round(ICON * bigger);
    int beside = icon + GAP;
    int step = (int) Math.ceil(LINE * bigger);
    int wide = 0;
    for (String l : says.title)
      wide = Math.max(wide, beside + (int) Math.ceil(font.width(l) * bigger));
    int head = icon + step * Math.max(0, says.title.size() - 1);
    for (String l : says.lines) wide = Math.max(wide, font.width(l));
    for (String l : says.people) wide = Math.max(wide, LINE + font.width(l));
    int high = head + GAP + tall(says.lines.size() + says.people.size(), font);
    if (says.last != null) {
      wide = Math.max(wide, font.width(says.last) + (says.door == null ? 0 : PAD + LINE));
      high += GAP + tall(1, font);
    }
    float size = size(text, (double) room / (wide + 2 * EDGE));
    double free = room - (wide + 2 * EDGE) * size;
    g.pose().pushMatrix();
    g.pose()
        .translate(
            (float) (left + free * SettingsLoader.fileCardPlace() + EDGE * size),
            top + EDGE * size);
    g.pose().scale(size, size);
    paper(g, -EDGE, -EDGE, wide + 2 * EDGE, high + 2 * EDGE);
    icon(g, FileIcons.BADGE, WHITE, icon);
    icon(g, FileIcons.spot(says.icon), says.color, icon);
    g.pose().pushMatrix();
    g.pose().translate(beside, Math.round((icon - font.lineHeight * bigger) / 2 + bigger));
    g.pose().scale(bigger, bigger);
    for (int i = 0; i < says.title.size(); i++)
      g.text(font, says.title.get(i), 0, Math.round(i * step / bigger), ink, false);
    g.pose().popMatrix();
    int y = head + GAP;
    for (String l : says.lines) {
      g.text(font, l, 0, y, ink, false);
      y += LINE;
    }
    for (String l : says.people) {
      g.fill(0, y, DOT + 2, y + DOT + 2, ink);
      g.fill(1, y + 1, DOT + 1, y + DOT + 1, Fireflies.color(l));
      g.text(font, l, LINE, y, ink, false);
      y += LINE;
    }
    if (says.last != null) {
      y += GAP - (LINE - font.lineHeight);
      g.text(font, says.last, 0, y, ink, false);
    }
    if (says.door != null) arrow(g, says.door, arrow + LINE / 2, y + LINE / 2 - 2, ink);
    g.pose().popMatrix();
  }

  /** How many whole pixels of the screen one of a letter's takes, which keeps letters sharp. */
  private static double pixels(double size) {
    return Math.max(1, Math.round(size * Minecraft.getInstance().getWindow().getGuiScale()));
  }

  /** The size asked for, in pixels, or the biggest that still fits. */
  private static float size(double wanted, double most) {
    double pixels = Minecraft.getInstance().getWindow().getGuiScale();
    double fits = Math.floor(most * pixels);
    return (float) (fits < 1 ? most : Math.min(wanted, fits) / pixels);
  }

  /** The game's own map paper at any size: its torn edges repeat instead of stretching. */
  private static void paper(GuiGraphicsExtractor g, int left, int top, int wide, int high) {
    for (int[] y : parts(high))
      for (int[] x : parts(wide))
        g.blit(
            GuiPipeline.TEXTURED, MapDrawer.PAGE, left + x[0], top + y[0], x[1], y[1], x[2], y[2],
            PAPER, PAPER);
  }

  /** Where each part goes, where it comes from in the paper, and how long it is. */
  private static List<int[]> parts(int length) {
    List<int[]> out = new ArrayList<>();
    out.add(new int[] {0, 0, TORN});
    for (int at = TORN; at < length - TORN; at += PAPER - 2 * TORN)
      out.add(new int[] {at, TORN, Math.min(PAPER - 2 * TORN, length - TORN - at)});
    out.add(new int[] {length - TORN, PAPER - TORN, TORN});
    return out;
  }

  private static int tall(int lines, Font font) {
    return lines * LINE - (LINE - font.lineHeight);
  }

  private static List<String> lines(List<String> contents, List<String> dates) {
    List<String> out = new ArrayList<>();
    out.add(String.join(BETWEEN, contents));
    out.addAll(dates);
    return out;
  }

  /** An arrowhead with a stem, around its middle. */
  private static void arrow(GuiGraphicsExtractor g, Door door, int x, int y, int color) {
    g.pose().pushMatrix();
    g.pose().translate(x, y);
    g.pose().rotate((float) Math.toRadians(door.turn));
    for (int i = 0; i < 4; i++) g.fill(-i, i - 4, i + 1, i - 3, color);
    g.fill(0, 0, 1, 5, color);
    g.pose().popMatrix();
  }

  private static void icon(GuiGraphicsExtractor g, FileIcons.Spot s, int color, int size) {
    int sheetWide = Math.round(CELL / (s.right() - s.left()));
    int sheetHigh = Math.round(CELL / (s.bottom() - s.top()));
    g.blit(
        GuiPipeline.TEXTURED, IconRenderer.SHEET, 0, 0, s.left() * sheetWide, s.top() * sheetHigh,
        size, size, CELL, CELL, sheetWide, sheetHigh, color);
  }
}
