package io.codecity.mod;

import com.mojang.blaze3d.platform.Window;
import io.codecity.core.city.FileFacts;
import io.codecity.core.city.FileIcons;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Heading;
import io.codecity.core.scan.Commit;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.client.renderer.entity.state.AllayRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

/**
 * A card along the top of the screen about the file whose building someone looks at, the folder
 * whose entrance they look at, or the commit whose tree they look at.
 */
@Environment(EnvType.CLIENT)
public final class FileCard {
  private static final int WHITE = 0xFFFFFFFF;
  private static final int PAD = 6;
  private static final int ICON = 16;
  private static final int LINE = 11;
  /** The color next to someone's name. */
  private static final int DOT = 5;
  /** Between its icon and its words. */
  private static final int GAP = 6;
  /** The panel of the game's own notifications, how much of it is its edge, and the room inside. */
  private static final Identifier PANEL =
      Identifier.withDefaultNamespace("textures/gui/sprites/toast/advancement.png");
  private static final int PANEL_WIDE = 160;
  private static final int PANEL_HIGH = 32;
  private static final int CORNER = 4;
  private static final int EDGE = 8;
  /** One icon's part of the sheet, in pixels of any size, since only its share of it counts. */
  private static final int CELL = 128;
  private static final String COMMIT = "git";
  private static final String BETWEEN = "  ·  ";
  private static final String PART = "The card";

  /** What the card is about, or null. */
  private static Object about;
  /** What someone looks at, which gets picked once that stays the same for long enough. */
  private static Object next;
  private static int ticks;
  private static List<CityIcons.Icon> seenIn = List.of();
  /** What the card on the screen is about, which it still is while it slides out. */
  private static Object shown;
  /** The room for the picture of an allay, and how far it turns from facing the reader. */
  private static final int ALLAY = 14;
  private static final float ALLAY_TURNS = -25;
  /** How many blocks fit in that room, with wings and all. */
  private static final float ALLAY_BLOCKS = 0.8f;

  /** How far in it is, from 0 to 1, and when that was worked out. */
  private static double in;
  private static long since;

  /**
   * What a card says.
   *
   * @param kind what it is about
   * @param title on as many lines as it needs
   * @param dates under those, and quieter, or where a commit was made
   * @param people everyone to thank, by name
   * @param last a line at the bottom, or null
   * @param front where that line's arrow points, or null for no arrow
   */
  private record Says(
      String kind, String icon, int color, List<String> title, List<String> lines,
      List<String> dates, List<String> people, String last, Front front) {}

  /**
   * The way to the front of a building.
   *
   * @param turn how far to turn clockwise to face it, in degrees
   */
  public record Front(double turn) {}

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
    if (city != seenIn || city.isEmpty()) in = 0;
    if (city != seenIn || most == 0 || eye == null || city.isEmpty()) {
      seenIn = city;
      next = null;
      about = null;
      return;
    }
    Object now = target(city, eye, most, flying);
    ticks = now == next ? ticks + 1 : 0;
    next = now;
    // The last one stays until then, so nothing flickers as someone looks around.
    if (ticks < SettingsLoader.hover().delay() * SharedConstants.TICKS_PER_SECOND) return;
    about = now;
  }

  /** What someone looks at, or else the street they're on if asked, or null. */
  private static Object target(
      List<CityIcons.Icon> city, Entity eye, double most, boolean flying) {
    Vec3 from = eye.getEyePosition(1);
    HitResult hit = eye.pick(most, 1, false);
    BlockPos at =
        hit.getType() == HitResult.Type.BLOCK ? ((BlockHitResult) hit).getBlockPos() : null;
    CityIcons.Icon file = at == null ? null : file(city, at);
    CityIcons.Street street = street(from, hit.getLocation(), at);
    // Whichever is nearer, and a street's name hangs in front of the buildings on it.
    CityForest.Standing tree = file != null || at == null ? null : Allays.at(at);
    boolean sign = street != null && isSign(street, from, hit.getLocation());
    if (tree != null && !sign) return tree;
    if (file != null && !sign) return file;
    boolean byRoad = street == null && at != null && flying && SettingsLoader.fileCardOfRoads();
    if (byRoad) return road(at);
    return street == null && SettingsLoader.fileCardOfGroundName()
        ? GroundNameRenderer.readOnFoot()
        : street;
  }

  /** The street whose road someone points at, or null. Where two meet, it's the smaller one. */
  private static CityIcons.Street road(BlockPos at) {
    return IconRenderer.streets().stream()
        .filter(s -> s.road().contains(at.getX(), at.getZ()))
        .min(Comparator.comparingLong(s -> s.road().area()))
        .orElse(null);
  }

  /** What someone has looked at for long enough to show it, or null. */
  static Object lookedAt() {
    return about;
  }

  /** The file the card is about, or null. */
  static CityIcons.Icon file() {
    return about instanceof CityIcons.Icon file ? file : null;
  }

  /** The folder the card is about, or null. */
  static CityIcons.Street street() {
    return about instanceof CityIcons.Street street ? street : null;
  }

  /** The tree the card is about, or null. */
  static CityForest.Standing tree() {
    return about instanceof CityForest.Standing standing ? standing : null;
  }

  private static CityIcons.Icon file(List<CityIcons.Icon> city, BlockPos at) {
    // Mostly the same one as a moment ago, and a city can have very many.
    if (about instanceof CityIcons.Icon last && isOf(last, at)) return last;
    for (CityIcons.Icon i : city) if (isOf(i, at)) return i;
    return null;
  }

  /** Whether a block is part of a building, not of the ground around it. */
  private static boolean isOf(CityIcons.Icon file, BlockPos at) {
    return file.base().contains(at.getX(), at.getZ())
        && Outline.stands(Minecraft.getInstance().level, at, Mth.floor(file.doorY()));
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
    return at.getY() > s.ground()
        && at.getY() <= s.y()
        && s.entrance().contains(at.getX(), at.getZ());
  }

  private static void draw(GuiGraphicsExtractor g) {
    Minecraft mc = Minecraft.getInstance();
    Entity eye = mc.getCameraEntity();
    if (eye == null) return;
    if (!slides(about)) return;
    // It comes in from the side it is on, or from above in the middle, as far as it can be big.
    double out = 1 - in * in;
    double aside = 2 * SettingsLoader.fileCardPlace() - 1;
    double wide = g.guiWidth() * SettingsLoader.fileCardWidest() + PAD;
    double high = g.guiHeight() * SettingsLoader.fileCardTallest() + PAD;
    g.pose().pushMatrix();
    g.pose()
        .translate(
            (float) (aside * out * wide), (float) (aside == 0 ? -out * high : 0));
    // From up in the air there is no way to its front to follow.
    boolean flying = mc.player.getAbilities().flying;
    int room = g.guiWidth() - 2 * PAD;
    switch (shown) {
      case CityIcons.Icon file ->
          draw(
              g, file, flying ? null : toFront(file, eye.getEyePosition(1), eye.getViewYRot(1)), PAD,
              PAD, room);
      case CityIcons.Street street -> draw(g, street, PAD, PAD, room);
      case CityForest.Standing standing -> draw(g, standing, PAD, PAD, room);
      default -> {}
    }
    g.pose().popMatrix();
  }

  /** Moves the card on towards what it is about now, and says whether any of it shows. */
  private static boolean slides(Object now) {
    long time = Util.getMillis();
    double part = Math.max(1, time - since) / Math.max(1, 1000 * SettingsLoader.fileCardSlide());
    since = time;
    if (now != null) shown = now;
    in = Math.clamp(in + (now == null ? -part : part), 0, 1);
    return shown != null && in > 0;
  }

  /** Where its front is from here, or null for someone anywhere along it. */
  static Front toFront(CityIcons.Icon file, Vec3 eye, double yaw) {
    BlockRect r = file.base();
    // Its door faces the side of its plot that the way to it sticks out of the farthest.
    double west = r.minX() - file.doorX();
    double east = file.doorX() - r.maxX();
    double north = r.minZ() - file.doorZ();
    double south = file.doorZ() - r.maxZ();
    double most = Math.max(Math.max(west, east), Math.max(north, south));
    boolean along;
    if (most == west) along = eye.x < r.minX();
    else if (most == east) along = eye.x > r.maxX();
    else if (most == north) along = eye.z < r.minZ();
    else along = eye.z > r.maxZ();
    if (along) return null;
    return new Front(Heading.turn(file.doorX() - eye.x, file.doorZ() - eye.z, yaw));
  }

  /**
   * Draws a file's card where the settings put it in its room, made smaller if it's too big.
   *
   * @param front null to leave the way there out
   */
  public static void draw(
      GuiGraphicsExtractor g, CityIcons.Icon file, Front front, int left, int top, int room) {
    boolean points = front != null && SettingsLoader.fileCardPointsToFront() && file.built();
    String last = points ? "Front" : null;
    if (!file.built()) last = "This building couldn't be made";
    draw(
        g,
        new Says(
            "File", file.name(), IconRenderer.color(file), List.of(file.file()),
            line(file.facts().contents()), file.facts().dates(SettingsLoader.fileCardCreated()),
            List.of(), last, points ? front : null),
        left, top, room);
  }

  /** Draws a folder's card. */
  public static void draw(
      GuiGraphicsExtractor g, CityIcons.Street s, int left, int top, int room) {
    boolean fog = CityLife.living(s).fog() > 0 && SettingsLoader.streetFog() > 0;
    draw(
        g,
        new Says(
            "Folder", FileIcons.FOLDER, WHITE, List.of(s.name()),
            line(s.facts().contents()), s.facts().dates(SettingsLoader.fileCardCreated()),
            List.of(), fog ? "Fog: left alone longest" : null, null),
        left, top, room);
  }

  /** Draws a commit's card, with everyone who worked on it next to their color. */
  public static void draw(
      GuiGraphicsExtractor g, CityForest.Standing of, int left, int top, int room) {
    Commit commit = of.tree().commit();
    double text = scale(SettingsLoader.fileCardSize());
    double name = scale(SettingsLoader.fileCardSize() * SettingsLoader.fileCardName());
    double beside = (2 * EDGE + ICON + GAP) * text;
    int widest =
        (int) ((Math.min(room, g.guiWidth() * SettingsLoader.fileCardWidest()) - beside) / name);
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
            "Commit", COMMIT, WHITE, title, line(FileFacts.of(commit)),
            commit.folder().isEmpty() ? List.of() : List.of("Mostly in " + commit.folder()),
            commit.authors(), null, null),
        left, top, room);
  }

  private static void draw(GuiGraphicsExtractor g, Says says, int left, int top, int room) {
    Font font = Minecraft.getInstance().font;
    int ink = SettingsLoader.fileCardInk();
    int facts = SettingsLoader.fileCardFacts();
    int quiet = SettingsLoader.fileCardTitle();
    int way = SettingsLoader.fileCardFront();
    double text = scale(SettingsLoader.fileCardSize());
    float bigger = beside(SettingsLoader.fileCardName(), text);
    float smaller = beside(SettingsLoader.fileCardKindSize(), text);
    int apart = (int) Math.round(LINE * SettingsLoader.fileCardRoom());
    boolean kind = SettingsLoader.fileCardKind();
    int letters = font.lineHeight;
    int named = kind ? (int) Math.ceil(letters * smaller) + apart : 0;
    int step = (int) Math.ceil(LINE * bigger);
    // Every part ends with its letters, so the room after each is the same.
    int spare = LINE - letters;
    int under = named + step * says.title.size() - (int) (spare * bigger);
    int words = kind ? (int) Math.ceil(font.width(says.kind) * smaller) : 0;
    for (String l : says.title) words = Math.max(words, (int) Math.ceil(font.width(l) * bigger));
    for (String l : says.lines) words = Math.max(words, font.width(l));
    for (String l : says.dates) words = Math.max(words, font.width(l));
    for (String l : says.people) words = Math.max(words, LINE + font.width(l));
    String thanks = says.people.size() == 1 ? "Author" : "Authors";
    if (!says.people.isEmpty()) words = Math.max(words, ALLAY + GAP + font.width(thanks));
    int told = says.lines.size() + says.dates.size();
    int high = under;
    if (told > 0) high += apart + LINE * told - spare;
    if (!says.people.isEmpty()) high += apart + LINE * (1 + says.people.size()) - spare;
    if (says.last != null) {
      words = Math.max(words, font.width(says.last) + (says.front == null ? 0 : PAD + LINE));
      high += apart + letters;
    }
    int wide = 2 * EDGE + ICON + GAP + words;
    high = 2 * EDGE + Math.max(ICON, high);
    double most = Math.min(room, g.guiWidth() * SettingsLoader.fileCardWidest()) / wide;
    float size = size(text, Math.min(most, g.guiHeight() * SettingsLoader.fileCardTallest() / high));
    double free = room - wide * size;
    g.pose().pushMatrix();
    g.pose().translate((float) (left + free * SettingsLoader.fileCardPlace()), top);
    g.pose().scale(size, size);
    panel(g, wide, high);
    g.pose().translate(EDGE, EDGE);
    icon(g, FileIcons.BADGE, WHITE, ICON);
    icon(g, FileIcons.spot(says.icon), says.color, ICON);
    g.pose().translate(ICON + GAP, 0);
    if (kind) text(g, font, says.kind, 0, smaller, quiet);
    for (int i = 0; i < says.title.size(); i++)
      text(g, font, says.title.get(i), named + i * step, bigger, ink);
    int y = under + apart;
    for (String l : says.lines) {
      g.text(font, l, 0, y, facts, false);
      y += LINE;
    }
    for (String l : says.dates) {
      g.text(font, l, 0, y, quiet, false);
      y += LINE;
    }
    if (told > 0) y += apart - spare;
    if (!says.people.isEmpty()) {
      allay(g, y + letters / 2f - 1);
      g.text(font, thanks, ALLAY + GAP, y, quiet, false);
      y += LINE;
    }
    for (String l : says.people) {
      g.fill(0, y, DOT + 2, y + DOT + 2, ink);
      g.fill(1, y + 1, DOT + 1, y + DOT + 1, Allays.color(l));
      g.text(font, l, LINE, y, ink, false);
      y += LINE;
    }
    if (!says.people.isEmpty()) y += apart - spare;
    if (says.last != null) g.text(font, says.last, 0, y, way, false);
    if (says.front != null)
      arrow(g, says.front, font.width(says.last) + PAD + LINE / 2, y + LINE / 2 - 2, way);
    g.pose().popMatrix();
  }

  private static void text(
      GuiGraphicsExtractor g, Font font, String says, int y, float size, int color) {
    g.pose().pushMatrix();
    g.pose().translate(0, y);
    g.pose().scale(size, size);
    g.text(font, says, 0, 0, color, false);
    g.pose().popMatrix();
  }

  /** How many times bigger than the card's text something this share of its size is. */
  private static float beside(double share, double text) {
    return (float) (scale(SettingsLoader.fileCardSize() * share) / text);
  }

  /**
   * How much to scale text for a line that is this many hundredths of the window's height. At a
   * whole number of pixels, which keeps letters sharp.
   */
  private static double scale(double size) {
    Window window = Minecraft.getInstance().getWindow();
    double pixels = window.getHeight() * size / 100 / LINE;
    return Math.max(1, Math.round(pixels)) / (double) window.getGuiScale();
  }

  /** The size asked for, or the biggest that still fits. */
  private static float size(double wanted, double most) {
    double pixels = Minecraft.getInstance().getWindow().getGuiScale();
    double fits = Math.floor(most * pixels) / pixels;
    return (float) Math.min(wanted, fits > 0 ? fits : most);
  }

  /** The game's own notification at any size: only its middle repeats, never its edge. */
  private static void panel(GuiGraphicsExtractor g, int wide, int high) {
    for (int[] y : parts(high, PANEL_HIGH))
      for (int[] x : parts(wide, PANEL_WIDE))
        g.blit(
            GuiPipeline.TEXTURED, PANEL, x[0], y[0], x[1], y[1], x[2], y[2], PANEL_WIDE,
            PANEL_HIGH);
  }

  /** Where each part goes, where it comes from in the panel, and how long it is. */
  private static List<int[]> parts(int length, int panel) {
    List<int[]> out = new ArrayList<>();
    int middle = panel - 2 * CORNER;
    out.add(new int[] {0, 0, CORNER});
    for (int at = CORNER; at < length - CORNER; at += middle)
      out.add(new int[] {at, CORNER, Math.min(middle, length - CORNER - at)});
    out.add(new int[] {length - CORNER, panel - CORNER, CORNER});
    return out;
  }

  private static List<String> line(List<String> facts) {
    return facts.isEmpty() ? List.of() : List.of(String.join(BETWEEN, facts));
  }

  /** An arrowhead with a stem, around its middle. */
  private static void arrow(GuiGraphicsExtractor g, Front front, int x, int y, int color) {
    g.pose().pushMatrix();
    g.pose().translate(x, y);
    g.pose().rotate((float) Math.toRadians(front.turn));
    for (int i = 0; i < 4; i++) g.fill(-i, i - 4, i + 1, i - 3, color);
    g.fill(0, 0, 1, 5, color);
    g.pose().popMatrix();
  }

  /** One of those that fly around trees, drawn by the game as it draws mobs on its screens. */
  private static void allay(GuiGraphicsExtractor g, float middle) {
    AllayRenderState state = new AllayRenderState();
    state.entityType = EntityTypes.ALLAY;
    state.bodyRot = 180 + ALLAY_TURNS;
    state.boundingBoxHeight = EntityTypes.ALLAY.getHeight();
    // The game places these on the whole screen, not on what is moved and scaled.
    float scale = g.pose().m00();
    Vector2f at = g.pose().transformPosition(ALLAY / 2f, middle, new Vector2f());
    int half = Math.round(ALLAY * scale / 2);
    int x = Math.round(at.x);
    int y = Math.round(at.y);
    g.entity(
        state, ALLAY * scale / ALLAY_BLOCKS, new Vector3f(0, state.boundingBoxHeight / 2, 0),
        new Quaternionf().rotateZ(Mth.PI), null, x - half, y - half, x + half, y + half);
  }

  private static void icon(GuiGraphicsExtractor g, FileIcons.Spot s, int color, int size) {
    int sheetWide = Math.round(CELL / (s.right() - s.left()));
    int sheetHigh = Math.round(CELL / (s.bottom() - s.top()));
    g.blit(
        GuiPipeline.TEXTURED, IconRenderer.SHEET, 0, 0, s.left() * sheetWide, s.top() * sheetHigh,
        size, size, CELL, CELL, sheetWide, sheetHigh, color);
  }
}
