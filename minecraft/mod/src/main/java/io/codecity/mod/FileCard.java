package io.codecity.mod;

import io.codecity.core.city.FileFacts;
import io.codecity.core.city.WearWords;
import io.codecity.core.facts.CommitFacts;
import io.codecity.core.facts.Says;
import io.codecity.core.pack.Badge;
import io.codecity.core.pack.Timeline;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.Heading;
import io.codecity.core.render.Shortened;
import io.codecity.core.scan.Commit;
import io.codecity.core.settings.GemLook;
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
  private static final List<String> CANOPY = List.of("Slim", "Medium", "Wide");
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
    boolean flying = mc.player != null && Landmarks.isAloft(mc.player);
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

  /** The street whose ground someone points at, or null. Where two meet, it's the smaller one. */
  private static CityIcons.Street road(BlockPos at) {
    return IconRenderer.streets().stream()
        .filter(s -> s.grounds().isOn(at.getX(), at.getZ()))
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
    for (CityIcons.Street s : IconRenderer.streets())
      if (isSign(s, eye, to) || at != null && isEntrance(s, at)) return s;
    return null;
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
    boolean flying = Landmarks.isAloft(mc.player);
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

  /**
   * What something is in the code, and how that looks in the city. Every pair of cards has the same
   * order and colors: what kind of thing it is, the main thing in white, then all else about it.
   */
  private static List<Card.Side> cards(
      Card.Mark icon, List<Card.Row> is, List<Card.Row> finds, List<List<Card.Row>> looks) {
    Card.Side first = new Card.Side(icon, List.of(is, finds));
    return SettingsLoader.fileCardLooks()
        ? List.of(first, new Card.Side(null, looks))
        : List.of(first);
  }

  /** Which of the places the map marks something is. */
  private static List<Card.Row> finds(BlockRect at) {
    CityIcons here = IconRenderer.here();
    if (here == null || !SettingsLoader.fileCardFinds()) return List.of();
    return here.findsAt(at).stream().map(Card.Row::find).toList();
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
            "File", List.of(file.file()), file.folder(),
            lines(
                Stream.of(file.facts().contents(), file.facts().dates()), room),
            room),
        finds(file.base()),
        headed(
            "Building",
            List.of(
                era(eras, file.badge(), file.facts().edits(), ""),
                wear(
                    file.badge(), file.age(),
                    FileFacts.untouched(file.facts().edited(), FileFacts.today(), "")),
                last)));
  }

  private static List<Card.Side> cards(CityIcons.Street s, Timeline eras, int room) {
    return cards(
        Card.Mark.sheet(s.icon(), s.isMain() ? gemColor() : WHITE),
        about(
            s.kind(), List.of(s.name()), s.isMain() ? null : s.folder(),
            lines(
                Stream.of(s.facts().contents(), s.facts().dates()), room),
            room),
        finds(s.road()),
        headed(
            "Street",
            List.of(
                era(eras, s.looks().badge(), s.looks().edits(), FileFacts.AVERAGE),
                wear(
                    s.looks().badge(), s.looks().wear(),
                    FileFacts.untouched(s.facts().usual(), FileFacts.today(), FileFacts.AVERAGE)))));
  }

  /** What the gem's icon is drawn in. */
  static int gemColor() {
    return ARGB.opaque(SettingsLoader.gem().faces().getFirst());
  }

  private static List<Card.Side> cards(CityForest.Standing of, int room) {
    CommitFacts commit = of.commit();
    List<String> title = new ArrayList<>();
    Font font = Minecraft.getInstance().font;
    double line = Card.line(room, SettingsLoader.fileCardName());
    font.getSplitter()
        .splitLines(
            commit.subject(), (int) line, Style.EMPTY,
            false, (style, from, to) -> title.add(commit.subject().substring(from, to).strip()));
    return cards(
        Card.Mark.sheet(COMMIT, WHITE),
        about(
            "Commit", Shortened.start(title, SettingsLoader.fileCardMessage(), line, font::width),
            null, made(commit, Card.line(room, 1)), room),
        finds(CityMap.Tree.crown(of.tree())),
        Stream.concat(
                headed("Tree", grew(of)).stream(),
                headed(
                    commit.people().size() == 1 ? "Allay" : "Allays", allays(commit.people()))
                    .stream())
            .toList());
  }

  /**
   * What the first card says.
   *
   * @param kind of thing it is
   * @param path where it is from the top of the repo, or null to leave that out
   * @param facts what else there is to know, line by line
   */
  private static List<Card.Row> about(
      String kind, List<String> name, String path, List<String> facts, int room) {
    List<Card.Row> out = new ArrayList<>();
    if (SettingsLoader.fileCardKind()) out.add(Card.Row.heading(kind));
    for (String l : name)
      out.add(Card.Row.of(l, SettingsLoader.fileCardInk(), SettingsLoader.fileCardName()));
    if (path != null && SettingsLoader.fileCardPath())
      out.add(
          Card.Row.fact(
              Shortened.path(
                  "/" + path, Card.line(room, 1), Minecraft.getInstance().font::width)));
    facts.forEach(f -> out.add(Card.Row.fact(f)));
    return out;
  }

  /** Facts after each other, on one line as long as they fit. */
  private static List<String> lines(Stream<List<String>> facts, int room) {
    return Shortened.lines(
        facts.flatMap(List::stream).toList(), BETWEEN, Card.line(room, 1),
        Minecraft.getInstance().font::width);
  }

  /** Who made a commit, as many as fit on a line in front of the day they did. */
  static List<String> made(CommitFacts commit, double line) {
    ToDoubleFunction<String> width = Minecraft.getInstance().font::width;
    String day = Says.made(commit);
    String after = commit.people().isEmpty() ? day : BETWEEN + day;
    String who =
        Shortened.list(
            commit.people(), line - width.applyAsDouble(after), width);
    return List.of(who + after);
  }

  /** What made something what it is, to go after that, unless nobody knows. */
  private static String why(String why) {
    return why == null || why.isEmpty() || !SettingsLoader.fileCardWhy() ? "" : BETWEEN + why;
  }

  /**
   * The era something is from, how far it got through all of them, and what takes it on.
   *
   * @param edits in how many weeks it was edited, or null if nobody knows
   * @param average what goes before a number that is the average of many files, or nothing
   */
  private static List<Card.Row> era(Timeline eras, Badge now, Integer edits, String average) {
    if (now.equals(Badge.NONE) || !SettingsLoader.fileCardEra()) return List.of();
    List<Card.Row> out = new ArrayList<>();
    String made = edits == null ? null : eras.count(edits, average);
    out.add(Card.Row.main(Card.Mark.item(now.icon()), now.era(), why(made)));
    List<Card.Step> steps = new ArrayList<>();
    for (Badge b : eras.badges()) {
      String color = (b.at() == now.at() ? now : b).color();
      int in = color.isEmpty() ? SettingsLoader.fileCardBar() : Integer.decode(color);
      steps.add(new Card.Step(in, eras.done(b, null), b.at() - now.at()));
    }
    if (steps.size() > 1)
      out.add(Card.Row.of(new Card.Bar(steps, eras.done(now, edits))));
    int left = eras.eras().left(edits);
    if (left > 0 && SettingsLoader.fileCardNext())
      out.add(
          Card.Row.fact(
              average + FileFacts.count(left, "more week") + " of edits until "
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
                        ARGB.srgbLerp((float) w.from() / 100, fresh, worn), w.from() / 100,
                        w.ordinal() - now.ordinal()))
            .toList();
    List<Card.Row> out = new ArrayList<>();
    out.add(
        Card.Row.main(
            Card.Mark.item(SettingsLoader.wearIcon(now)), now.says(),
            ((int) age == 0 ? "" : BETWEEN + WearWords.percent(age)) + why(reason)));
    out.add(Card.Row.of(new Card.Bar(steps, age / 100)));
    return out;
  }

  /** Why a tree looks the way it does: the month, the age and the size of its commit. */
  private static List<List<Card.Row>> grew(CityForest.Standing of) {
    if (!SettingsLoader.fileCardTree()) return List.of();
    CityTree tree = of.tree();
    TreeLook look = SettingsLoader.trees();
    String leaves = look.leaves(tree.when());
    String kind = AirNames.item(leaves).getDefaultInstance().getHoverName().getString();
    if (kind.endsWith(LEAVES)) kind = kind.substring(0, kind.length() - LEAVES.length());
    if (look.isSnowy(tree)) kind = "Snowy " + kind.toLowerCase(Locale.ENGLISH);
    String month =
        Month.of((int) tree.when() % 12 + 1).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    int canopy = (int) (Allays.changed(of.commit()) * (CANOPY.size() - 0.01));
    int at = (int) (tree.grown() * (GROWTH.size() - 1));
    int first = SettingsLoader.fileCardYoung();
    int last = SettingsLoader.fileCardGrown();
    List<Card.Step> steps = new ArrayList<>();
    for (int i = 0; i < GROWTH.size(); i++)
      steps.add(
          new Card.Step(
              ARGB.srgbLerp(i / (GROWTH.size() - 1f), first, last),
              i / (GROWTH.size() - 1.0), i - at));
    return List.of(
        List.of(Card.Row.main(Card.Mark.item(leaves), kind, why("committed in " + month))),
        List.of(
            Card.Row.main(
                Card.Mark.item(SettingsLoader.fileCardCanopy()),
                CANOPY.get(canopy) + " canopy",
                why(Says.changed(of.commit())))),
        List.of(
            Card.Row.main(
                Card.Mark.item(SettingsLoader.fileCardSapling()), GROWTH.get(at),
                why(Says.age(of.commit(), FileFacts.today().toEpochDay()))),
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
      String made = commits == 0 ? null : "made " + FileFacts.count(commits, "commit");
      out.add(
          List.of(
              Card.Row.main(
                  Card.Mark.allay(Allays.color(who)), who,
                  BETWEEN + ALLAYS.get(big) + why(made))));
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
