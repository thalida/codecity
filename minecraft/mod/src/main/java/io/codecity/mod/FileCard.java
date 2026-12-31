package io.codecity.mod;

import io.codecity.core.city.FileFacts;
import io.codecity.core.city.WearWords;
import io.codecity.core.pack.Badge;
import io.codecity.core.pack.Timeline;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Heading;
import io.codecity.core.render.Shortened;
import io.codecity.core.scan.Commit;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.mod.pack.AirNames;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Style;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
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
  /** What a tree is called as its commit gets older, where the last is only for a full bar. */
  private static final List<String> GROWTH = List.of("Sapling", "Young", "Full grown");
  /** How big an allay is, evenly over the shares of commits that allays grow with. */
  private static final List<String> ALLAYS =
      List.of("small", "medium", "large");

  private static final int WHITE = 0xFFFFFFFF;
  /** How far from the edge of the screen cards are. */
  private static final int PAD = 6;
  private static final String COMMIT = "git";
  private static final String BETWEEN = " · ";
  private static final String LEAVES = " Leaves";
  private static final String PART = "The card";

  /** What the card is about, or null. */
  private static Object about;
  /** What someone looks at, which gets picked once that stays the same for long enough. */
  private static Object next;
  /** What was in view on arrival, which has no card until someone has looked away from it. */
  private static Object greeted;
  private static int ticks;
  private static List<CityIcons.Icon> seenIn = List.of();
  /** What the card on the screen is about, which it still is while it slides out. */
  private static Object shown;
  /** How far in it is, from 0 to 1 and on until the second one is too, and as of when. */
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
    boolean flying = mc.player != null && CityRides.isAloft(mc.player);
    double most = SettingsLoader.fileCardDistance(flying);
    Entity eye = mc.getCameraEntity();
    if (city != seenIn || city.isEmpty()) in = 0;
    if (city != seenIn || most == 0 || eye == null || city.isEmpty()) {
      seenIn = city;
      next = null;
      about = null;
      greeted = null;
      return;
    }
    Object now = target(city, eye, most, flying);
    // The city's name comes first, and on its own.
    if (CityTitle.isShown()) greeted = now;
    else if (now == null || !now.equals(greeted)) greeted = null;
    if (greeted != null) now = null;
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
    Vec3 to = hit.getLocation();
    Vec3 creature = creature(eye, from, to);
    if (creature != null) {
      to = creature;
      at = null;
    }
    CityIcons.Street gem = gem(from, to);
    if (gem != null) return gem;
    CityIcons.Icon file = at == null ? null : file(city, at);
    CityIcons.Street street = street(from, to, at);
    // Whichever is nearer, and a street's name hangs in front of the buildings on it.
    CityForest.Standing tree = file != null || at == null ? null : Allays.at(at);
    boolean sign = street != null && isSign(street, from, to);
    if (tree != null && !sign) return tree;
    if (file != null && !sign) return file;
    boolean byRoad = street == null && at != null && flying && SettingsLoader.fileCardOfRoads();
    if (byRoad) return road(at);
    return street == null && SettingsLoader.fileCardOfGroundName()
        ? GroundNameRenderer.readOnFoot()
        : street;
  }

  /** Where someone's look meets a player, an animal or what they ride, or null if none is there. */
  private static Vec3 creature(Entity eye, Vec3 from, Vec3 to) {
    return eye
        .level()
        .getEntities(eye, new AABB(from, to), e -> e.isPickable() && !e.isInvisible())
        .stream()
        .map(Entity::getBoundingBox)
        .filter(box -> !box.contains(from))
        .flatMap(box -> box.clip(from, to).stream())
        .min(Comparator.comparingDouble(from::distanceToSqr))
        .orElse(null);
  }

  /** The main street if someone looks at the gem, as both stand for the repo, or null. */
  private static CityIcons.Street gem(Vec3 eye, Vec3 to) {
    CityIcons.Gem gem = IconRenderer.here().gem();
    GemLook look = SettingsLoader.gem();
    double radius = look.radius(gem.street());
    Vec3 middle = new Vec3(gem.x(), gem.y() + radius + gem.street() * look.lift(), gem.z());
    if (!AABB.ofSize(middle, 2 * radius, 2 * radius, 2 * radius).clip(eye, to).isPresent())
      return null;
    return IconRenderer.streets().stream()
        .filter(CityIcons.Street::isMain)
        .findFirst()
        .orElse(null);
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
    // They come in from the side they're on, or from above in the middle.
    double aside = 2 * SettingsLoader.fileCardPlace() - 1;
    int room = g.guiWidth() - 2 * PAD;
    double wide = aside * (Card.wide(room) + PAD);
    double high = aside == 0 ? -(g.guiHeight() * SettingsLoader.fileCardTallest() + PAD) : 0;
    double slide = SettingsLoader.fileCardSlide();
    double first = out(in, slide);
    // From up in the air there is no way to its front to follow.
    boolean flying = CityRides.isAloft(mc.player);
    Timeline eras = IconRenderer.here() == null ? Timeline.NONE : IconRenderer.here().eras();
    List<Card.Side> cards =
        switch (shown) {
          case CityIcons.Icon file ->
              cards(
                  file, eras,
                  flying ? null : toFront(file, eye.getEyePosition(1), eye.getViewYRot(1)), room);
          case CityIcons.Street street -> cards(street, eras, room);
          case CityForest.Standing standing -> cards(standing, room);
          default -> List.of();
        };
    g.pose().pushMatrix();
    g.pose().translate((float) (first * wide), (float) (first * high));
    Card.draw(g, cards, PAD, PAD, room, out(in - second(), SettingsLoader.fileCardDrop()));
    g.pose().popMatrix();
  }

  /**
   * How far out a card still is, from 1 to 0. It gets slower towards its place.
   *
   * @param in for how many seconds it has been coming in
   * @param takes how many seconds that takes in all
   */
  private static double out(double in, double takes) {
    double there = takes == 0 ? (in >= 0 ? 1 : 0) : Math.clamp(in / takes, 0, 1);
    return (1 - there) * (1 - there);
  }

  /** How many seconds after the first card the second starts to come in. */
  private static double second() {
    return SettingsLoader.fileCardLater() * SettingsLoader.fileCardSlide();
  }

  /** Moves the card on towards what it is about now, and says whether any of it shows. */
  private static boolean slides(Object now) {
    long time = Util.getMillis();
    double all =
        Math.max(SettingsLoader.fileCardSlide(), second() + SettingsLoader.fileCardDrop());
    // At least a moment, so cards that take no time to come in are there right away.
    double part = Math.max(1, time - since) / 1000.0;
    since = time;
    if (now != null) shown = now;
    in = Math.clamp(in + (now == null ? -part : part), 0, Math.max(all, 0.001));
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
   * Draws a file's cards where the settings put them in their room.
   *
   * @param front null to leave the way there out
   */
  public static void draw(
      GuiGraphicsExtractor g, CityIcons.Icon file, Timeline eras, Front front, int left, int top,
      int room) {
    Card.draw(g, cards(file, eras, front, room), left, top, room, 0);
  }

  /** Draws a folder's cards. */
  public static void draw(
      GuiGraphicsExtractor g, CityIcons.Street s, Timeline eras, int left, int top, int room) {
    Card.draw(g, cards(s, eras, room), left, top, room, 0);
  }

  /** Draws a commit's cards. */
  public static void draw(
      GuiGraphicsExtractor g, CityForest.Standing of, int left, int top, int room) {
    Card.draw(g, cards(of, room), left, top, room, 0);
  }

  /**
   * What something is in the code, and how that looks in the city. Every pair of cards has the same
   * order and colors: what kind of thing it is, the main thing in white, then all else about it.
   */
  private static List<Card.Side> cards(
      Card.Mark icon, List<Card.Row> is, List<List<Card.Row>> looks) {
    Card.Side first = new Card.Side(icon, List.of(is));
    return SettingsLoader.fileCardLooks()
        ? List.of(first, new Card.Side(null, looks))
        : List.of(first);
  }

  private static List<Card.Side> cards(
      CityIcons.Icon file, Timeline eras, Front front, int room) {
    List<Card.Row> last = new ArrayList<>();
    if (!file.built()) last.add(Card.Row.main(null, "This building couldn't be made", ""));
    else if (front != null && SettingsLoader.fileCardPointsToFront())
      last.add(
          Card.Row.main(
              Card.Mark.arrow(front.turn, SettingsLoader.fileCardInk()), "Front", ""));
    return cards(
        Card.Mark.sheet(file.name(), IconRenderer.color(file)),
        about(
            "File", List.of(file.file()), "", file.folder(),
            lines(
                Stream.of(
                    file.facts().contents(),
                    file.facts().dates(SettingsLoader.fileCardCreated())),
                room),
            room),
        headed(
            "Building",
            List.of(
                era(eras, file.badge(), file.facts().edits(), null),
                wear(
                    file.badge(), file.age(),
                    FileFacts.untouched(file.facts().edited(), LocalDate.now())),
                last)));
  }

  private static List<Card.Side> cards(CityIcons.Street s, Timeline eras, int room) {
    boolean fog = CityLife.living(s).fog() > 0 && SettingsLoader.streetFog() > 0;
    return cards(
        Card.Mark.sheet(s.icon(), s.isMain() ? gemColor() : WHITE),
        about(
            s.isMain() ? "Repo" : "Folder", List.of(s.name()), "", s.isMain() ? null : s.folder(),
            lines(
                Stream.of(
                    s.facts().contents(), s.facts().dates(SettingsLoader.fileCardCreated())),
                room),
            room),
        headed(
            "Street",
            List.of(
                era(eras, s.looks().badge(), null, s.looks().why()),
                wear(s.looks().badge(), s.looks().wear(), s.facts().why().says()),
                fog
                    ? List.of(Card.Row.main(null, "Fog", why("left alone longest")))
                    : List.of())));
  }

  /** What the gem's icon is drawn in. */
  static int gemColor() {
    return ARGB.opaque(SettingsLoader.gem().faces().getFirst());
  }

  private static List<Card.Side> cards(CityForest.Standing of, int room) {
    Commit commit = of.tree().commit();
    List<String> title = new ArrayList<>();
    Font font = Minecraft.getInstance().font;
    double line = Card.line(room, SettingsLoader.fileCardName());
    font.getSplitter()
        .splitLines(
            commit.subject(), (int) line, Style.EMPTY,
            false, (style, from, to) -> title.add(commit.subject().substring(from, to).strip()));
    // Its tree stands with the others of this folder.
    String where = commit.folder().isEmpty() ? null : commit.folder();
    return cards(
        Card.Mark.sheet(COMMIT, WHITE),
        about(
            "Commit", Shortened.start(title, SettingsLoader.fileCardMessage(), line, font::width),
            "Mostly in ", where, made(commit, room), room),
        Stream.concat(headed("Tree", grew(of.tree())).stream(),
                headed(commit.authors().size() == 1 ? "Allay" : "Allays", allays(commit.authors())).stream()).toList());
  }

  /**
   * What the first card says.
   *
   * @param kind of thing it is
   * @param before goes in front of the path
   * @param path where it is from the top of the repo, or null to leave that out
   * @param facts what else there is to know, line by line
   */
  private static List<Card.Row> about(
      String kind, List<String> name, String before, String path, List<String> facts, int room) {
    List<Card.Row> out = new ArrayList<>();
    if (SettingsLoader.fileCardKind()) out.add(Card.Row.heading(kind));
    for (String l : name)
      out.add(Card.Row.of(l, SettingsLoader.fileCardInk(), SettingsLoader.fileCardName()));
    ToDoubleFunction<String> width = Minecraft.getInstance().font::width;
    if (path != null && SettingsLoader.fileCardPath())
      out.add(
          Card.Row.fact(
              before
                  + Shortened.path(
                      "/" + path, Card.line(room, 1) - width.applyAsDouble(before), width)));
    facts.forEach(f -> out.add(Card.Row.fact(f)));
    return out;
  }

  /** Facts after each other, on one line as long as they fit. */
  private static List<String> lines(Stream<List<String>> facts, int room) {
    return Shortened.lines(
        facts.flatMap(List::stream).toList(), BETWEEN, Card.line(room, 1),
        Minecraft.getInstance().font::width);
  }

  /** Who made a commit, as many as fit in front of the day they did. */
  private static List<String> made(Commit commit, int room) {
    ToDoubleFunction<String> width = Minecraft.getInstance().font::width;
    String day = FileFacts.made(commit);
    String after = day.isEmpty() || commit.authors().isEmpty() ? day : BETWEEN + day;
    String who =
        Shortened.list(
            commit.authors(), Card.line(room, 1) - width.applyAsDouble(after), width);
    return (who + after).isEmpty() ? List.of() : List.of(who + after);
  }

  /** What made something what it is, to go after that, unless nobody knows. */
  private static String why(String why) {
    return why == null || why.isEmpty() || !SettingsLoader.fileCardWhy() ? "" : BETWEEN + why;
  }

  /**
   * The era something is from, how far it got through all of them, and what takes it on.
   *
   * @param edits null for something that has none of its own
   * @param reason what made it that era instead, or null
   */
  private static List<Card.Row> era(Timeline eras, Badge now, Integer edits, String reason) {
    if (now.equals(Badge.NONE) || !SettingsLoader.fileCardEra()) return List.of();
    List<Card.Row> out = new ArrayList<>();
    String made = edits == null ? reason : eras.count(edits);
    out.add(Card.Row.main(Card.Mark.item(now.icon()), now.era(), why(made)));
    List<Card.Step> steps = new ArrayList<>();
    for (Badge b : eras.badges()) {
      String color = (b.at() == now.at() ? now : b).color();
      int in = color.isEmpty() ? SettingsLoader.fileCardBar() : Integer.decode(color);
      steps.add(new Card.Step(in, eras.done(b, null), b.at() - now.at()));
    }
    if (steps.size() > 1)
      out.add(Card.Row.of(new Card.Bar(steps, eras.done(now, edits))));
    int left = eras.left(edits);
    if (left > 0 && SettingsLoader.fileCardNext())
      out.add(
          Card.Row.fact(
              left + (left == 1 ? " more edit week to " : " more edit weeks to ")
                  + eras.badges().get(now.at() + 1).era()));
    return out;
  }

  /**
   * @param age how worn it looks, from 0 to 100
   * @param reason what made it that, or null if nobody knows
   */
  private static List<Card.Row> wear(Badge of, double age, String reason) {
    if (of.equals(Badge.NONE) || !SettingsLoader.fileCardWear()) return List.of();
    WearWords now = WearWords.of(age);
    int fresh = SettingsLoader.fileCardFresh();
    int worn = SettingsLoader.fileCardWorn();
    List<Card.Step> steps =
        Stream.of(WearWords.values())
            .map(
                w ->
                    new Card.Step(
                        ARGB.srgbLerp((float) w.at(), fresh, worn), w.at(),
                        w.ordinal() - now.ordinal()))
            .toList();
    List<Card.Row> out = new ArrayList<>();
    out.add(
        Card.Row.main(
            Card.Mark.item(SettingsLoader.wearIcon(now)), now.says(),
            why(reason)));
    out.add(Card.Row.of(new Card.Bar(steps, age / 100)));
    return out;
  }

  /** Why a tree looks the way it does: the month, the age and the size of its commit. */
  private static List<List<Card.Row>> grew(CityTree tree) {
    if (!SettingsLoader.fileCardTree()) return List.of();
    TreeLook look = SettingsLoader.trees();
    String leaves = look.leaves(tree.when());
    String kind = AirNames.item(leaves).getDefaultInstance().getHoverName().getString();
    if (kind.endsWith(LEAVES)) kind = kind.substring(0, kind.length() - LEAVES.length());
    boolean snowy = look.form(tree.grown(), tree.when()).snow() > 0;
    if (snowy) kind = "Snowy " + kind.toLowerCase(Locale.ENGLISH);
    String month =
        Month.of((int) tree.when() % 12 + 1).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    boolean wide = look.share(tree.grown(), tree.width()) >= 0.5;
    int at = (int) (tree.grown() * (GROWTH.size() - 1));
    int first = SettingsLoader.fileCardYoung();
    int last = SettingsLoader.fileCardGrown();
    List<Card.Step> steps = new ArrayList<>();
    for (int i = 0; i < GROWTH.size(); i++)
      steps.add(
          new Card.Step(
              ARGB.srgbLerp(i / (GROWTH.size() - 1f), first, last),
              i / (GROWTH.size() - 1.0), i - at));
    Card.Mark leaf =
        snowy ? Card.Mark.under(leaves, look.litter(tree.when(), 0.5)) : Card.Mark.item(leaves);
    return List.of(
        List.of(Card.Row.main(leaf, kind, why("committed in " + month))),
        List.of(
            Card.Row.main(
                Card.Mark.item(SettingsLoader.fileCardCanopy()),
                wide ? "Wide canopy" : "Slim canopy",
                why(FileFacts.count(tree.commit().files(), "file")))),
        List.of(
            Card.Row.main(
                Card.Mark.item(SettingsLoader.fileCardSapling()), GROWTH.get(at),
                why(FileFacts.age(tree.commit(), LocalDate.now()))),
            Card.Row.of(new Card.Bar(steps, tree.grown()))));
  }

  /** Whose allays fly around a tree, and what made them the size they are. */
  private static List<List<Card.Row>> allays(List<String> names) {
    if (!SettingsLoader.fileCardAllays()) return List.of();
    List<List<Card.Row>> out = new ArrayList<>();
    int most = SettingsLoader.fileCardAuthors();
    for (String who : names.subList(0, Math.min(most, names.size()))) {
      int big = Math.min(ALLAYS.size() - 1, (int) (Allays.share(who) * ALLAYS.size()));
      int commits = Allays.commits(who);
      String made = commits == 0 ? null : FileFacts.count(commits, "total commit");
      out.add(
          List.of(
              Card.Row.main(
                  Card.Mark.allay(Allays.color(who)), who,
                  why(made) + BETWEEN + ALLAYS.get(big))));
    }
    if (names.size() > most)
      out.add(List.of(Card.Row.fact("and " + (names.size() - most) + " more")));
    return out;
  }

  /** The parts that have lines, under one header for all of them. */
  private static List<List<Card.Row>> headed(String about, List<List<Card.Row>> parts) {
    List<List<Card.Row>> out = new ArrayList<>(parts);
    out.removeIf(List::isEmpty);
    if (!out.isEmpty() && SettingsLoader.fileCardKind())
      out.set(0, Stream.concat(Stream.of(Card.Row.heading(about)), out.getFirst().stream()).toList());
    return out;
  }
}
