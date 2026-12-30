package io.codecity.mod;

import io.codecity.core.city.FileFacts;
import io.codecity.core.city.FileIcons;
import io.codecity.core.city.WearWords;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.pack.Badge;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Heading;
import io.codecity.core.scan.Commit;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.mod.pack.AirNames;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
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
  /** How far from the edge of the screen cards are. */
  private static final int PAD = 6;
  private static final String COMMIT = "git";
  private static final String BETWEEN = "  ·  ";
  private static final String LEAVES = " Leaves";
  private static final String PART = "The card";

  /** What the card is about, or null. */
  private static Object about;
  /** What someone looks at, which gets picked once that stays the same for long enough. */
  private static Object next;
  private static int ticks;
  private static List<CityIcons.Icon> seenIn = List.of();
  /** What the card on the screen is about, which it still is while it slides out. */
  private static Object shown;
  /** How far in it is, from 0 to 1, and when that was worked out. */
  private static double in;
  private static long since;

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
    List<Card.Row> last = new ArrayList<>();
    int way = SettingsLoader.fileCardFront();
    if (!file.built()) last.add(Card.Row.of("This building couldn't be made", way));
    else if (front != null && SettingsLoader.fileCardPointsToFront())
      last.add(new Card.Row(Card.Mark.arrow(front.turn, way), "Front", way, 1));
    Card.draw(
        g, Card.Mark.sheet(file.name(), IconRenderer.color(file)),
        List.of(
            kind("File"), named(List.of(file.file()), file.path()),
            facts(file.facts().contents(), file.facts().dates(SettingsLoader.fileCardCreated())),
            looks(file.badge(), file.age()), last),
        left, top, room);
  }

  /** Draws a folder's card. */
  public static void draw(
      GuiGraphicsExtractor g, CityIcons.Street s, int left, int top, int room) {
    boolean fog = CityLife.living(s).fog() > 0 && SettingsLoader.streetFog() > 0;
    boolean main = s.path().equals(LayoutEngine.ROOT_PATH);
    int way = SettingsLoader.fileCardFront();
    Card.draw(
        g, Card.Mark.sheet(FileIcons.FOLDER, WHITE),
        List.of(
            kind("Folder"), named(List.of(s.name()), main ? s.name() : s.path()),
            facts(s.facts().contents(), s.facts().dates(SettingsLoader.fileCardCreated())),
            looks(s.badge(), s.facts().age()),
            fog ? List.of(Card.Row.of("Fog: left alone longest", way)) : List.of()),
        left, top, room);
  }

  /** Draws a commit's card, with everyone who worked on it next to their color. */
  public static void draw(
      GuiGraphicsExtractor g, CityForest.Standing of, int left, int top, int room) {
    Commit commit = of.tree().commit();
    List<String> title = new ArrayList<>();
    Minecraft.getInstance()
        .font
        .getSplitter()
        .splitLines(
            commit.subject(), Card.widest(g, room, SettingsLoader.fileCardName()), Style.EMPTY,
            false, (style, from, to) -> title.add(commit.subject().substring(from, to).strip()));
    List<String> where =
        commit.folder().isEmpty() ? List.of() : List.of("Mostly in " + commit.folder());
    Card.draw(
        g, Card.Mark.sheet(COMMIT, WHITE),
        List.of(
            kind("Commit"), named(title, null),
            facts(List.of(), Stream.concat(FileFacts.of(commit).stream(), where.stream()).toList()),
            grew(of.tree()), people(commit.authors())),
        left, top, room);
  }

  private static List<Card.Row> kind(String says) {
    if (!SettingsLoader.fileCardKind()) return List.of();
    return List.of(
        new Card.Row(
            null, says, SettingsLoader.fileCardTitle(), SettingsLoader.fileCardKindSize()));
  }

  /** @param path left out if it's only the name again, or null */
  private static List<Card.Row> named(List<String> name, String path) {
    List<Card.Row> out = new ArrayList<>();
    for (String l : name)
      out.add(new Card.Row(null, l, SettingsLoader.fileCardInk(), SettingsLoader.fileCardName()));
    if (path != null && !name.contains(path) && SettingsLoader.fileCardPath())
      out.add(Card.Row.of(path, SettingsLoader.fileCardFacts()));
    return out;
  }

  /** @param amount all on one line, as it's about the same thing */
  private static List<Card.Row> facts(List<String> amount, List<String> more) {
    return Stream.concat(Stream.of(String.join(BETWEEN, amount)), more.stream())
        .filter(l -> !l.isEmpty())
        .map(l -> Card.Row.of(l, SettingsLoader.fileCardFacts()))
        .toList();
  }

  /** Why a building or street looks the way it does. */
  private static List<Card.Row> looks(Badge badge, double age) {
    List<Card.Row> out = new ArrayList<>();
    if (badge.equals(Badge.NONE)) return out;
    int ink = SettingsLoader.fileCardFacts();
    if (SettingsLoader.fileCardEra())
      out.add(new Card.Row(Card.Mark.item(badge.icon()), badge.era(), ink, 1));
    WearWords wear = WearWords.of(age);
    if (SettingsLoader.fileCardWear())
      out.add(
          new Card.Row(Card.Mark.item(SettingsLoader.wearIcon(wear)), wear.says(), ink, 1));
    return out;
  }

  /** Why a tree looks the way it does: the month, the age and the size of its commit. */
  private static List<Card.Row> grew(CityTree tree) {
    if (!SettingsLoader.fileCardTree()) return List.of();
    TreeLook look = SettingsLoader.trees();
    int ink = SettingsLoader.fileCardFacts();
    String leaves = look.leaves(tree.when());
    String kind = AirNames.item(leaves).getDefaultInstance().getHoverName().getString();
    if (kind.endsWith(LEAVES)) kind = kind.substring(0, kind.length() - LEAVES.length());
    boolean snowy = look.form(tree.grown(), tree.when()).snow() > 0;
    String month = Month.of((int) tree.when() % 12 + 1).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    boolean tall = tree.grown() >= 0.5;
    boolean wide = look.share(tree.grown(), tree.width()) >= 0.5;
    String grown =
        (tall ? "Tall with age, " : "Still young, ")
            + (wide ? "wide with many files" : "slim with few files");
    return List.of(
        new Card.Row(
            snowy ? Card.Mark.under(leaves, look.litter(tree.when(), 0.5)) : Card.Mark.item(leaves),
            (snowy ? "Snowy " + kind.toLowerCase(Locale.ENGLISH) : kind) + " from " + month, ink, 1),
        Card.Row.of(grown, ink));
  }

  private static List<Card.Row> people(List<String> names) {
    List<Card.Row> out = new ArrayList<>();
    if (names.isEmpty()) return out;
    out.add(
        new Card.Row(
            Card.Mark.allay(), names.size() == 1 ? "Author" : "Authors",
            SettingsLoader.fileCardTitle(), 1));
    int ink = SettingsLoader.fileCardInk();
    for (String who : names)
      out.add(new Card.Row(Card.Mark.square(Allays.color(who), ink), who, ink, 1));
    return out;
  }
}
