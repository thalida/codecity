package io.codecity.core.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import io.codecity.core.layout.StartArea;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.settings.WorldSettings.Field;
import io.codecity.core.tree.Flight;
import io.codecity.core.tree.TreeForm;
import io.codecity.core.render.Cover;
import io.codecity.core.render.Island;
import io.codecity.core.render.Plains;
import io.codecity.core.render.Benches;
import io.codecity.core.render.Waters;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Month;
import io.codecity.core.city.WearWords;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Reads the settings that `just mc-export` copies out of the web app, the ones only Minecraft has,
 * what's set differently in Minecraft, and the Minecraft color of each file type.
 */
public final class SettingsLoader {
  private static final double DAYS_PER_YEAR = 365;
  /** The web app rounds widths to a tenth of a unit. */
  private static final double WEB_STEPS = 10;
  /** How many colors the web app has for its sides. */
  private static final int GEM_COLORS = 8;

  private static final Pattern RGBA = Pattern.compile("rgba\\((\\d+), (\\d+), (\\d+),");

  /** Six places behind the point, as many as anything in the file has. */
  private static final double EXACT = 1e6;

  private static final JsonObject STARTS = starts();

  private static volatile JsonObject world = everything(shipped());

  private SettingsLoader() {}

  public static LayoutSettings layoutDefaults() {
    return layout(defaults(), WEB_STEPS, 0, 0, null, null);
  }

  /** What cities are laid out with: the web app's settings, and what Minecraft does differently. */
  public static LayoutSettings worldLayout() {
    return worldLayout(world);
  }

  /** Plots are whole blocks wide, so a building fills them to the edge. */
  static LayoutSettings worldLayout(JsonObject all) {
    double margin = number(all, "STREET_SPACE", "AROUND") * BlockGrid.UNITS_PER_BLOCK;
    double wider = number(all, "STREET_SPACE", "FOR_BUILDINGS") / 100;
    String dims = "BUILDING_DIMENSIONS";
    RangeStat bytes =
        new RangeStat(number(all, "FILE_SIZES", "SMALLEST"), number(all, dims, "FULL_WIDTH_KB") * 1024);
    RangeStat lines =
        new RangeStat(number(all, "FILE_SIZES", "SHORTEST"), number(all, dims, "FULL_HEIGHT_LINES"));
    return layout(all, 1.0 / BlockGrid.UNITS_PER_BLOCK, margin, wider, bytes, lines);
  }

  public static PaletteSettings worldPalette() {
    return palette(world);
  }

  public static SkySettings worldSky() {
    String scene = "SCENE";
    String river = "STAR_RIVER";
    boolean stars = value(world, scene, "STARS_ENABLED").getAsBoolean();
    boolean aurora = value(world, scene, "AURORA_ENABLED").getAsBoolean();
    return new SkySettings(
        rgb(value(world, scene, "SKY_COLOR")),
        stars ? number(world, scene, "STARS_DENSITY") : 0,
        aurora ? number(world, scene, "AURORA_INTENSITY") : 0,
        rgb(value(world, river, "EDGE")),
        rgb(value(world, river, "MIDDLE")),
        rgb(value(world, river, "HEART")),
        number(world, river, "DUST"),
        number(world, river, "CROWD"),
        number(world, river, "STARS"),
        number(world, river, "BIG_STARS"),
        number(world, river, "HORIZON"));
  }

  /** The room behind the main street that the plaza gets. */
  public static StartArea worldPlaza() {
    return new StartArea(
        number(world, "PLAZA", "WIDTH") * BlockGrid.UNITS_PER_BLOCK,
        number(world, "PLAZA", "DEPTH") * BlockGrid.UNITS_PER_BLOCK);
  }

  /** The gem at the start of a city. */
  public static GemLook gem() {
    String store = "GEM";
    boolean glows = value(world, store, "GLOW_ENABLED").getAsBoolean();
    double bright = glows ? number(world, store, "GLOW_EMISSION") : 0;
    boolean cycles = value(world, store, "GLOW_ANIMATE_COLORS").getAsBoolean();
    boolean beam = value(world, "START_GEM", "BEAM").getAsBoolean();
    return new GemLook(
        value(world, store, "SIDES").getAsInt(),
        number(world, "GEM_SIZING", "RADIUS_AS_STREET_FRAC"),
        number(world, "GEM_SIZING", "MIN_RADIUS") / BlockGrid.UNITS_PER_BLOCK,
        number(world, "START_GEM", "HEIGHT"),
        IntStream.rangeClosed(1, GEM_COLORS)
            .mapToObj(i -> rgb(value(world, store, "FACE_" + i)))
            .toList(),
        rgb(value(world, store, "EDGE_COLOR")),
        number(world, store, "BODY_OPACITY"),
        number(world, store, "ROTATION_SPEED"),
        number(world, store, "BOB_FREQUENCY"),
        number(world, store, "BOB_AMPLITUDE_FRAC"),
        new GemLook.Halo(
            number(world, store, "GLOW_INNER_SCALE"),
            number(world, store, "GLOW_INNER_OPACITY") * bright),
        new GemLook.Halo(
            number(world, store, "GLOW_OUTER_SCALE"),
            number(world, store, "GLOW_OUTER_OPACITY") * bright),
        cycles ? number(world, store, "GLOW_CYCLE_PERIOD_SECONDS") : 0,
        beam ? number(world, "START_GEM", "BEAM_WIDTH") : 0,
        GemLook.Form.valueOf(value(world, "START_GEM", "FORM").getAsString().toUpperCase(Locale.ROOT)),
        number(world, "START_GEM", "TURN"),
        number(world, "START_GEM", "INSIDE"),
        number(world, "START_GEM", "CLEAR"));
  }

  /** How bright the gem is under a shader pack, from 0 to 1. */
  public static double gemShaded() {
    return number(world, "START_GEM", "SHADED");
  }

  /** How slowly wear starts to show. 1 is evenly, and higher leaves more of it for the end. */
  public static double wearCurve() {
    return number(world, "WEAR", "CURVE");
  }

  /** From how worn on something is called a little worn. Its wear shows before that. */
  public static double littleWornFrom() {
    return number(world, "WEAR", "LIGHT");
  }

  /** From how worn on something is called worn, and can have holes. */
  public static double wornFrom() {
    return number(world, "WEAR", "WORN");
  }

  public static double veryWornFrom() {
    return number(world, "WEAR", "OLD");
  }

  public static double wornWithoutDate() {
    return number(world, "WEAR", "UNDATED");
  }

  /** How much earlier wear comes to what is exposed than to the rest, from 0 to 1. */
  public static double wearLead() {
    return number(world, "WEAR", "LEAD");
  }

  /** The city's name over its gem. */
  public static NameLook cityName() {
    String web = "REPO_LABEL";
    String own = "CITY_NAME";
    LayoutSettings city = worldLayout();
    boolean shown = value(world, web, "ENABLED").getAsBoolean();
    double tallest = city.maxFloors() * city.floorHeight() / BlockGrid.UNITS_PER_BLOCK;
    return new NameLook(
        shown ? number(world, web, "FONT_SIZE") / BlockGrid.UNITS_PER_BLOCK : 0,
        tallest * number(world, web, "HEIGHT_PCT") / 100,
        number(world, own, "WIDEST"),
        number(world, own, "FAR"),
        number(world, own, "LOWEST"),
        number(world, own, "SCREEN"),
        value(world, own, "FOLLOWS").getAsBoolean() ? number(world, own, "HIGHEST") : 0,
        number(world, own, "FOLLOW_SPEED"),
        number(world, own, "DEPTH"),
        rgb(value(world, web, "TEXT_COLOR")),
        rgb(value(world, own, "EDGE_COLOR")),
        number(world, own, "TINT"),
        number(world, own, "GLEAM"),
        number(world, web, "ANIMATION_SPEED"),
        number(world, web, "OPACITY"),
        number(world, own, "SHADED"));
  }

  /** How wide the icons above buildings are, in blocks. None show at 0. */
  public static double iconSize() {
    boolean shown = value(world, "FILE_ICONS", "SHOWN").getAsBoolean();
    return shown ? number(world, "FILE_ICONS", "SIZE") : 0;
  }

  /** Blocks between a roof and its icon. */
  public static double iconHeight() {
    return number(world, "FILE_ICONS", "HEIGHT");
  }

  /** How many icons show over roofs at once, the nearest first. */
  public static int mostIcons() {
    return (int) number(world, "FILE_ICONS", "MOST");
  }

  /** The icons and names where the way to each front door meets the street. */
  public static FileLabels doorLabels() {
    boolean shown = value(world, "DOOR_LABELS", "SHOWN").getAsBoolean();
    return new FileLabels(
        number(world, "DOOR_LABELS", "HEIGHT"),
        shown ? number(world, "DOOR_LABELS", "ICON_SIZE") : 0,
        shown ? number(world, "DOOR_LABELS", "NAME_SIZE") : 0,
        (int) number(world, "DOOR_LABELS", "MOST"));
  }

  /** How the names by doors get fainter from afar. */
  public static NameFade doorNameFade() {
    return nameFade("DOOR_LABELS");
  }

  public static NameFade streetNameFade() {
    return nameFade("STREET_NAMES");
  }

  public static NameFade iconFade() {
    return nameFade("FILE_ICONS");
  }

  private static NameFade nameFade(String group) {
    return new NameFade(
        number(world, group, "FADE_FROM"), number(world, group, "FADE_TO"),
        number(world, group, "FAINT"));
  }

  /** How long the label by a door may get, as a share of its building's front or its street. */
  public static double doorLabelRoom() {
    return number(world, "DOOR_LABELS", "ROOM");
  }

  /** Whether the building someone looks at has its whole name by its door. */
  public static boolean doorLabelIsFull() {
    return value(world, "DOOR_LABELS", "FULL").getAsBoolean();
  }

  /** How much of the screen's width the label by a door takes at most, from 0 to 1. */
  public static double doorLabelScreen() {
    return number(world, "DOOR_LABELS", "SCREEN");
  }

  public static HoverLook hover() {
    String own = "HOVER";
    return new HoverLook(
        value(world, own, "SHOWN").getAsBoolean(),
        number(world, own, "GROW"),
        number(world, own, "BRIGHT"),
        value(world, own, "OUTLINE").getAsBoolean(),
        rgb(value(world, own, "COLOR")),
        number(world, own, "DELAY"),
        number(world, own, "FADE"),
        number(world, own, "FADE_OUT"));
  }

  /** How many blocks away a building can be to show its file's card. 0 is never. */
  public static double fileCardDistance(boolean flying) {
    boolean shown = value(world, "FILE_CARD", "SHOWN").getAsBoolean();
    return shown ? number(world, "FILE_CARD", flying ? "FLYING" : "DISTANCE") : 0;
  }

  public static boolean fileCardPointsToFront() {
    return value(world, "FILE_CARD", "DOOR").getAsBoolean();
  }

  public static boolean fileCardFinds() {
    return value(world, "FILE_CARD", "FINDS").getAsBoolean();
  }

  /** Whether cards start with what kind of thing they're about. */
  public static boolean fileCardKind() {
    return value(world, "FILE_CARD", "KIND").getAsBoolean();
  }

  /** Whether someone who flies picks a street by pointing at its road. */
  public static boolean fileCardOfRoads() {
    return value(world, "FILE_CARD", "ROADS").getAsBoolean();
  }

  /** Whether reading a street's name on the ground picks that street. */
  public static boolean fileCardOfGroundName() {
    return value(world, "FILE_CARD", "GROUND_NAME").getAsBoolean();
  }

  public static boolean fileCardPath() {
    return value(world, "FILE_CARD", "PATH").getAsBoolean();
  }

  public static boolean fileCardEra() {
    return value(world, "FILE_CARD", "ERA").getAsBoolean();
  }

  public static boolean fileCardWear() {
    return value(world, "FILE_CARD", "WEAR").getAsBoolean();
  }

  /** Whether a commit's card says why its tree looks the way it does. */
  public static boolean fileCardTree() {
    return value(world, "FILE_CARD", "TREE").getAsBoolean();
  }

  /** Whether a commit's card says how big each author's allays are, and why. */
  public static boolean fileCardAllays() {
    return value(world, "FILE_CARD", "ALLAYS").getAsBoolean();
  }

  /** How many of a commit's authors its cards name. */
  public static int fileCardAuthors() {
    return (int) number(world, "FILE_CARD", "AUTHORS");
  }

  /** Whether a second card says why something looks the way it does. */
  public static boolean fileCardLooks() {
    return value(world, "FILE_CARD", "LOOKS").getAsBoolean();
  }

  /** Whether that one says how many weeks of edits are left to the next era. */
  public static boolean fileCardNext() {
    return value(world, "FILE_CARD", "NEXT").getAsBoolean();
  }

  public static int fileCardBar() {
    return solidRgb("FILE_CARD", "BAR");
  }

  /** Whether cards say what made something its era and as worn as it is. */
  public static boolean fileCardWhy() {
    return value(world, "FILE_CARD", "WHY").getAsBoolean();
  }

  /** The color of the mark for what looks new. The others go from it to {@link #fileCardWorn}. */
  public static int fileCardFresh() {
    return solidRgb("FILE_CARD", "NEW_COLOR");
  }

  public static int fileCardWorn() {
    return solidRgb("FILE_CARD", "WORN_COLOR");
  }

  /** The color of the mark for a new tree. The others go from it to {@link #fileCardGrown}. */
  public static int fileCardYoung() {
    return solidRgb("FILE_CARD", "YOUNG_COLOR");
  }

  public static int fileCardGrown() {
    return solidRgb("FILE_CARD", "GROWN_COLOR");
  }

  /** The block next to how grown a tree is. */
  public static String fileCardSapling() {
    return value(world, "FILE_CARD", "SAPLING").getAsString();
  }

  /** The block next to how wide a tree is. */
  public static String fileCardCanopy() {
    return value(world, "FILE_CARD", "CANOPY").getAsString();
  }

  /** How long the lines of every card can be, in letter heights. */
  public static double fileCardWide() {
    return number(world, "FILE_CARD", "WIDE");
  }

  /** How many lines of a commit's message a card has. */
  public static int fileCardMessage() {
    return (int) number(world, "FILE_CARD", "MESSAGE");
  }

  /** How clear the mark is that something reaches next, from 0 to 1. */
  public static double fileCardAhead() {
    return number(world, "FILE_CARD", "AHEAD");
  }

  /** How clear the marks on a card's bar are that come after that, from 0 to 1. */
  public static double fileCardDim() {
    return number(world, "FILE_CARD", "DIM");
  }

  /** How far the second card is under the first. */
  public static int fileCardApart() {
    return (int) number(world, "FILE_CARD", "APART");
  }

  /** How many seconds the second card takes to come down from under the first. */
  public static double fileCardDrop() {
    return number(world, "FILE_CARD", "DROP");
  }

  /** How much later the second card comes, as a share of how long the first takes. */
  public static double fileCardLater() {
    return number(world, "FILE_CARD", "LATER");
  }

  /** The block next to how worn something is on a card. */
  public static String wearIcon(WearWords wear) {
    return value(world, "WEAR_ICONS", wear.name()).getAsString();
  }

  public static double fileCardSize() {
    return number(world, "FILE_CARD", "SIZE");
  }

  /** How big the name on a card is, as a share of its other text. */
  public static double fileCardName() {
    return number(world, "FILE_CARD", "NAME");
  }

  public static int fileCardInk() {
    return solidRgb("FILE_CARD", "INK");
  }

  public static int fileCardTitle() {
    return solidRgb("FILE_CARD", "TITLE");
  }

  /** The color of the facts on a card. */
  public static int fileCardFacts() {
    return solidRgb("FILE_CARD", "FACTS");
  }

  /** How big what a card is about is written, as a share of its other text. */
  public static double fileCardKindSize() {
    return number(world, "FILE_CARD", "KIND_SIZE");
  }

  /** How much room is between a card's lines, as a share of a line. */
  public static double fileCardLines() {
    return number(world, "FILE_CARD", "LINES");
  }

  /** How much more is between the parts of a card, as a share of a line. */
  public static double fileCardRoom() {
    return number(world, "FILE_CARD", "ROOM");
  }

  /** How many seconds a card takes to slide in, and to slide out again. */
  public static double fileCardSlide() {
    return number(world, "FILE_CARD", "SLIDE");
  }

  /** How wide an icon over a building is from the ground, as a share of from as high up as it. */
  public static double iconOnStreet() {
    return number(world, "FILE_ICONS", "STREET_SIZE") / number(world, "FILE_ICONS", "SIZE");
  }

  public static GroundName groundName() {
    String own = "GROUND_NAME";
    return new GroundName(
        number(world, own, "SIZE"), number(world, own, "ROOM"), number(world, own, "SCREEN"),
        number(world, own, "AHEAD"), number(world, own, "BELOW"),
        number(world, own, "STAYS"), number(world, own, "DOWN"), number(world, own, "OFF"),
        number(world, own, "OPACITY"), number(world, own, "GROWS"), number(world, own, "FADE"),
        number(world, own, "SLIDE"), number(world, own, "GIVES_WAY"));
  }

  /** Where a card goes in its room, from 0, all the way left, to 1, all the way right. */
  public static double fileCardPlace() {
    return switch (value(world, "FILE_CARD", "PLACE").getAsString()) {
      case "left" -> 0;
      case "right" -> 1;
      default -> 0.5;
    };
  }

  public static boolean landmarks() {
    return value(world, "LANDMARKS", "SHOWN").getAsBoolean();
  }

  /** How many folders are landmarks at once. */
  public static int landmarkFolders() {
    return (int) number(world, "LANDMARKS", "MOST");
  }

  /** How much bigger folders count as closer than they are, from 0 to 1. */
  public static double landmarkPull() {
    return number(world, "LANDMARKS", "PULL");
  }

  /** How many seconds a landmark takes to come or go. */
  public static double landmarkFade() {
    return number(world, "LANDMARKS", "FADE");
  }

  /** How many seconds the one ahead takes to get to the middle, or back. */
  public static double landmarkSlide() {
    return number(world, "LANDMARKS", "SLIDE");
  }

  /** Whether the bar has the way to the entrance of the street someone is on. */
  public static boolean landmarkStarts() {
    return value(world, "LANDMARKS", "STARTS").getAsBoolean();
  }

  public static boolean landmarkNames() {
    return value(world, "LANDMARKS", "NAMES").getAsBoolean();
  }

  /** How many degrees aside a landmark can be to show its name. */
  public static double landmarkNameWithin() {
    return number(world, "LANDMARKS", "WITHIN");
  }

  /** Times as many particles in the air of streets as their packs say. */
  public static double streetParticles() {
    return number(world, "STREET_LIFE", "PARTICLES");
  }

  public static boolean streetMusic() {
    return value(world, "STREET_LIFE", "MUSIC").getAsBoolean();
  }

  /** How many blocks around your eyes stay free of what drifts through the air. */
  public static double streetAirClear() {
    return number(world, "STREET_LIFE", "AIR_CLEAR");
  }

  /** How many blocks beside a street its fog, particles and music reach. */
  public static double streetAirReach() {
    return number(world, "STREET_LIFE", "REACH");
  }

  /** How near something has to be to answer whoever walks by, in blocks. */
  public static double touchReach() {
    return number(world, "STREET_LIFE", "TOUCH_REACH");
  }

  public static double touchLoudness() {
    return number(world, "STREET_LIFE", "TOUCH_SOUND");
  }

  /** How near a dim light wakes, in blocks. */
  public static double wakeReach() {
    return number(world, "STREET_LIFE", "WAKE_REACH");
  }

  /** How loud arches are when someone goes in under them. */
  public static double archLoudness() {
    return number(world, "STREET_LIFE", "ARCH_SOUND");
  }

  /** How many seconds the same arch then stays quiet. */
  public static double archAgain() {
    return number(world, "STREET_LIFE", "ARCH_AGAIN");
  }

  /** How much brighter a dim light gets, in the game's 15 steps. */
  public static double wakeRise() {
    return number(world, "STREET_LIFE", "WAKE_RISE");
  }

  /** How far you see in the thickest fog on a street, in blocks. */
  public static double streetFogSight() {
    return number(world, "STREET_LIFE", "FOG_SIGHT");
  }

  /** How thick fog is on the most worn street there can be, from 0 to 1. */
  public static double streetFog() {
    return number(world, "STREET_LIFE", "FOG");
  }

  /** How many seconds the light of streets takes to change on the way from one to another. */
  public static double streetLightFade() {
    return number(world, "STREET_LIFE", "LIGHT_FADE");
  }

  /** How many seconds a street's sounds take to come and go. */
  public static double streetSoundFade() {
    return number(world, "STREET_LIFE", "SOUND_FADE");
  }

  public static double streetFogFade() {
    return number(world, "STREET_LIFE", "FOG_FADE");
  }

  /** From 0, fog on streets in the color of the city's, to 1, white fog. */
  public static double streetFogPaleness() {
    return number(world, "STREET_LIFE", "FOG_PALE");
  }

  /** From 0, no badge behind an icon, to 1, one nothing shows through. */
  public static double badgeDarkness() {
    return number(world, "FILE_ICONS", "BADGE");
  }

  /** From 0, every icon white, to 1, each in its building's color. */
  public static double iconColor() {
    return number(world, "FILE_ICONS", "COLOR");
  }

  /** How far the dark ground reaches past streets and plots, in blocks. 0 is none at all. */
  public static int worldHalo() {
    boolean on = value(world, "FOOTPRINT", "ENABLED").getAsBoolean();
    return on ? BlockGrid.edge(number(world, "FOOTPRINT", "HALO_WIDTH")) : 0;
  }

  /** How level the land is around what is built, and how it ends. */
  public static Plains.Land plains() {
    return plains(
        number(world, "PLAINS", "LEVEL"), number(world, "PLAINS", "RISE"),
        number(world, "WORLD", "GROUND_BUFFER_PERCENT"), number(world, "WILD", "CALM"),
        new Benches.Look(number(world, "BENCHES", "MANY"), number(world, "BENCHES", "APART")));
  }

  /** The land the lobby stands on, whose benches are drawn with its garden. */
  public static Plains.Land lobbyLand() {
    String own = "LOBBY";
    return plains(
        number(world, own, "LEVEL"), number(world, own, "RISE"), number(world, own, "GROUND"),
        number(world, own, "CALM"), Benches.Look.NONE);
  }

  /**
   * @param buffer how far it goes past what stands on it, in percent of its longest side
   * @param calm how many blocks from what stands on it are plainer
   */
  private static Plains.Land plains(
      double level, double rise, double buffer, double calm, Benches.Look benches) {
    String own = "ISLAND";
    return new Plains.Land(
        (int) level, (int) rise, List.of(),
        new Island.Look(
            value(world, own, "ENABLED").getAsBoolean(), buffer / 100,
            number(world, own, "IRREGULARITY"), number(world, own, "DEPTH"),
            number(world, own, "ROUNDNESS"), number(world, own, "GRASS_THICKNESS"),
            number(world, "UNDERSIDE", "WAVES"),
            new Island.Ground(
                blocks("UNDERSIDE", "LAYER"), blocks("UNDERSIDE", "SEAM"),
                blocks("UNDERSIDE", "SOIL"), blocks("UNDERSIDE", "WET"),
                blocks("UNDERSIDE", "WOODS"), blocks("UNDERSIDE", "GEM"),
                number(world, "UNDERSIDE", "GEMS"), number(world, "UNDERSIDE", "GEMS_FROM"),
                number(world, "UNDERSIDE", "ROCK")),
            number(world, "UNDERSIDE", "CRYSTALS"), number(world, "UNDERSIDE", "CRYSTALS_FROM"),
            number(world, "UNDERSIDE", "GARDENS"),
            number(world, "UNDERSIDE", "THICK"),
            number(world, "UNDERSIDE", "GROWTH"), number(world, "UNDERSIDE", "VINES"),
            number(world, "UNDERSIDE", "LANTERNS"), (int) number(world, "UNDERSIDE", "GLOW")),
        new Waters.Look(
            value(world, "WATER", "PONDS").getAsInt(), value(world, "WATER", "SPILLING").getAsInt(),
            number(world, "WATER", "WIDTH") / 100, value(world, "WATER", "TRIES").getAsInt(),
            value(world, "WATER", "GAPS").getAsInt(),
            number(world, "WATER", "GAP_WIDTH") / 100, number(world, "WATER", "AWAY"),
            number(world, "WATER", "FALL"),
            new Waters.Bed(
                number(world, "POND", "SHORE"), blocks("POND", "BESIDE"), blocks("POND", "SHALLOW"),
                blocks("POND", "MIDDLE"), blocks("POND", "DEEP"))),
        new Cover.Look(
            number(world, "WILD", "GLADES"), number(world, "WILD", "MOSS"),
            number(world, "WILD", "MARSH"), number(world, "WILD", "SHADE"),
            number(world, "WILD", "DRIFTS"), number(world, "WILD", "SOFT"), number(world, "WILD", "FROM"), calm),
        benches);
  }

  /** What one part of the land is made of, which has a setting for each of its blocks. */
  private static List<String> blocks(String group, String part) {
    JsonObject all = world.getAsJsonObject(group);
    return Stream.iterate(1, n -> n + 1)
        .map(n -> n == 1 ? part : part + "_" + n)
        .takeWhile(all::has)
        .map(k -> value(world, group, k).getAsString())
        .toList();
  }

  /** How much mist hangs where a waterfall ends, where 0 is none. */
  public static double mist() {
    return number(world, "WATER", "MIST");
  }

  /** How far past an island's edge people can fly. */
  public static double wall() {
    return number(world, "PLAINS", "WALL");
  }

  public static SkyChange skyChange() {
    return new SkyChange(
        number(world, "SKY_CHANGE", "AMOUNT"), number(world, "SKY_CHANGE", "MINUTES"),
        number(world, "SKY_CHANGE", "STARS"), number(world, "SKY_CHANGE", "FOG"));
  }

  public static SkyDay skyDay() {
    return new SkyDay(
        value(world, "DAY", "CHANGES").getAsBoolean(),
        number(world, "DAY", "MINUTES"), number(world, "DAY", "DARK"),
        number(world, "DAY", "NEAR"), number(world, "DAY", "HIGH"),
        skyLook("TWILIGHT_SKY"), skyLook("SUNRISE_SKY"), skyLook("DAY_SKY"),
        skyLook("SUNSET_SKY"));
  }

  private static SkyLook skyLook(String group) {
    return new SkyLook(
        rgb(value(world, group, "TOP")), rgb(value(world, group, "LOW")),
        rgb(value(world, group, "SUN")), number(world, group, "GLOW"),
        number(world, group, "RIVER"), number(world, group, "CLOUDS"),
        number(world, group, "STARS"), rgb(value(world, group, "LIGHT")), 1,
        number(world, group, "BRIGHT"));
  }

  public static RainSky rainSky() {
    return new RainSky(
        number(world, "RAIN_SKY", "OFTEN"), number(world, "RAIN_SKY", "STORMS"),
        number(world, "RAIN_SKY", "GRAY"), number(world, "RAIN_SKY", "DARK"),
        number(world, "RAIN_SKY", "HIDES"));
  }

  /** How much of a street's own color its lamps' light has, from 0 to 1. */
  public static double streetLight() {
    return number(world, "STREET_LIFE", "LIGHT");
  }

  /** How many bats there are around one player at most. */
  public static int mostBats() {
    return (int) number(world, "BATS", "MOST");
  }

  /** How many blocks from a player to its building one shows up. */
  public static double batsNear() {
    return number(world, "BATS", "NEAR");
  }

  /** How many blocks past its building one flies before it turns back. */
  public static double batsRoam() {
    return number(world, "BATS", "ROAM");
  }

  public static boolean mapShowsFriends() {
    return value(world, "CITY_MAP", "FRIENDS").getAsBoolean();
  }

  public static ArrivalGlow arrivalGlow() {
    return new ArrivalGlow(
        number(world, "ARRIVAL_GLOW", "STRENGTH"), number(world, "ARRIVAL_GLOW", "LASTS"));
  }

  /** What grows around the observatory: the same as around a city, but closer to it and more. */
  public static WildLook lobbyWild() {
    return wild().with(number(world, "LOBBY", "CALM"), number(world, "LOBBY", "PLANTS"));
  }

  public static WildLook wild() {
    String own = "WILD";
    return new WildLook(
        Map.of(
            "FLOWERS", number(world, own, "FLOWERS"),
            "GLOW", number(world, own, "GLOW"),
            "GRASS", number(world, own, "GRASS"),
            "GLADES", number(world, own, "GLADES"),
            "MOSS", number(world, own, "MOSS"),
            "PLACES", number(world, own, "PLACES"),
            "BOULDERS", number(world, own, "BOULDERS"),
            "LOGS", number(world, own, "LOGS"),
            "POND", number(world, "POND", "PLANTS")),
        number(world, own, "CALM"),
        number(world, own, "DRIFTS"),
        number(world, own, "ERAS"));
  }

  public static AllayLook allays() {
    String web = "FIREFLIES";
    String own = "ALLAYS";
    return new AllayLook(
        value(world, web, "ENABLED").getAsBoolean(),
        number(world, web, "SCALE_MIN") / BlockGrid.UNITS_PER_BLOCK,
        number(world, web, "SCALE_MAX") / BlockGrid.UNITS_PER_BLOCK,
        new Flight.Rules(
            number(world, web, "ORBIT_SPEED"), number(world, own, "TRAVEL"),
            number(world, own, "ARCH")),
        value(world, own, "COMES").getAsBoolean(),
        value(world, own, "MOVES").getAsBoolean(),
        value(world, own, "AMONG").getAsInt(),
        number(world, own, "BEHIND"),
        value(world, own, "BURST").getAsInt(),
        number(world, own, "BURST_LASTS"),
        value(world, own, "LEFT").getAsInt(),
        value(world, own, "LEFT_AWAY").getAsInt(),
        number(world, own, "LEFT_SIZE"),
        number(world, own, "LEFT_STAY"),
        number(world, web, "BOB_AMPLITUDE") / BlockGrid.UNITS_PER_BLOCK,
        number(world, web, "BOB_SPEED"),
        number(world, web, "EMISSION_STRENGTH"),
        number(world, web, "PULSE_AMPLITUDE"),
        number(world, web, "PULSE_SPEED"),
        number(world, web, "FLICKER_AMOUNT"),
        number(world, own, "STAYS"),
        number(world, own, "LOWEST"),
        number(world, own, "HIGHEST"),
        number(world, own, "NEAREST"),
        number(world, own, "FARTHEST"),
        number(world, own, "LEAST"),
        value(world, own, "MOST").getAsInt(),
        number(world, own, "FAR"),
        number(world, own, "SEEN"),
        number(world, own, "SEEN_ABOVE"),
        new AllayLook.Trail(
            number(world, own, "TRAIL_SMALL_LASTS"), number(world, own, "SPARKLES_SMALL"),
            number(world, own, "SPARKLE_SMALL"), number(world, own, "LINGER_SMALL")),
        new AllayLook.Trail(
            number(world, own, "TRAIL_LASTS"), number(world, own, "SPARKLES"),
            number(world, own, "SPARKLE_SIZE"), number(world, own, "LINGER")),
        value(world, own, "SHAPES").getAsBoolean(),
        number(world, own, "TRAIL_LIGHT"),
        number(world, own, "TRAIL_LIT"),
        number(world, own, "SPARKLE_WHITE"),
        number(world, own, "SPARKLE_COLORS"),
        number(world, own, "SPARKLE_DRIFT"));
  }

  /** How tall a card can get, as a share of the screen. */
  public static double fileCardTallest() {
    return number(world, "FILE_CARD", "TALLEST");
  }

  /** How commits grow around a city. */
  public static TreeLook trees() {
    String web = "TREES";
    String own = "FOREST";
    return new TreeLook(
        value(world, web, "ENABLED").getAsBoolean(),
        number(world, web, "MIN_HEIGHT") / BlockGrid.UNITS_PER_BLOCK,
        number(world, web, "MAX_HEIGHT") / BlockGrid.UNITS_PER_BLOCK,
        aging(world),
        number(world, own, "GROWN_AT") / 100,
        number(world, web, "MIN_WIDTH") / BlockGrid.UNITS_PER_BLOCK,
        number(world, web, "MAX_WIDTH") / BlockGrid.UNITS_PER_BLOCK,
        number(world, web, "WIDTH_AGE_FLOOR"),
        number(world, web, "CITY_CLEARANCE_PERCENT") / 100,
        number(world, web, "DENSITY_FALLOFF"),
        number(world, own, "APART"),
        number(world, own, "TOGETHER"),
        number(world, own, "BLEND"),
        Stream.of("WINTER", "SPRING", "SUMMER", "FALL")
            .map(
                s ->
                    Stream.of(s, s + "_2", s + "_3")
                        .map(k -> value(world, "TREE_WOOD", k).getAsString())
                        .toList())
            .toList(),
        Arrays.stream(Month.values())
            .map(m -> value(world, "LEAVES", m.name()).getAsString())
            .toList(),
        treeForm("YOUNG_TREES", 0, 0),
        Stream.of("WINTER_TREES", "SPRING_TREES", "SUMMER_TREES", "FALL_TREES")
            .map(s -> treeForm(s, number(world, s, "LAYERS"), number(world, s, "SNOW")))
            .toList(),
        number(world, own, "VARY"),
        value(world, own, "OLD_GROVE").getAsInt(),
        value(world, "TREE_LIGHT", "LEVEL").getAsInt(),
        value(world, "TREE_LIGHT", "EVERY").getAsInt(),
        Stream.of("WINTER", "SPRING", "SUMMER", "FALL")
            .map(s -> value(world, "TREE_LITTER", s).getAsString())
            .toList(),
        number(world, "TREE_LITTER", "AMOUNT"),
        number(world, "TREE_LITTER", "REACH"));
  }

  private static TreeForm treeForm(String own, double layers, double snow) {
    return new TreeForm(
        number(world, own, "LEAN"), number(world, own, "TWIST"), number(world, own, "BARE"),
        number(world, own, "TRUNK"), number(world, own, "BRANCHES"), number(world, own, "RISE"),
        number(world, own, "CLUMPS"), number(world, own, "RAGGED"), number(world, own, "WIDEST"),
        number(world, own, "ROUND"), number(world, own, "FLAT"), number(world, own, "DRAPE"),
        number(world, own, "STRANDS"), number(world, own, "ROOTS"),
        layers, snow);
  }

  /** The two colors a city's grass goes between. */
  public static List<Integer> wildGrass() {
    return List.of(solidRgb("WILD", "GRASS_COLOR"), solidRgb("WILD", "GRASS_COLOR_2"));
  }

  /** The color a city gives to leaves that have none of their own. */
  public static int wildLeaves() {
    return solidRgb("WILD", "LEAF_COLOR");
  }

  public static double plainsHills() {
    return number(world, "PLAINS", "HILLS");
  }

  public static double plainsWidth() {
    return number(world, "PLAINS", "WIDTH");
  }

  public static FogSettings worldFog() {
    boolean on = value(world, "SCENE", "FOG_ENABLED").getAsBoolean();
    return new FogSettings(
        rgb(value(world, "SCENE", "FOG_COLOR")), on ? number(world, "SCENE", "FOG_INTENSITY") : 0);
  }

  private static int rgb(JsonElement color) {
    return Integer.parseInt(color.getAsString().substring(1), 16);
  }

  /** How many street names show at once, the nearest first. */
  public static int mostStreetNames() {
    boolean shown = value(world, "STREET_NAMES", "SHOWN").getAsBoolean();
    return shown ? (int) number(world, "STREET_NAMES", "MOST") : 0;
  }

  /** How high a street's name hangs, as a share of how tall its entrance is. */
  public static double streetNameHeight() {
    return number(world, "STREET_NAMES", "HEIGHT");
  }

  /** Blocks between a street's entrance and the name in front of it. */
  public static double streetNameFront() {
    return number(world, "STREET_NAMES", "FRONT");
  }

  /** How tall a street's name is, as a share of how wide the street is. */
  public static double streetNameSize() {
    return number(world, "STREETS", "LABEL_HEIGHT_FRAC");
  }

  public static StreetLook streetLook() {
    String group = "STREET_LOOK";
    return new StreetLook(
        number(world, group, "WEAR"),
        (int) number(world, group, "LAMP_ROOM"),
        (int) number(world, group, "THINGS_ROOM"),
        (int) number(world, group, "THINGS_BESIDE"),
        (int) number(world, group, "CLEAR_WAY"),
        (int) number(world, group, "THINGS_TRIES"),
        (int) number(world, group, "ENTRANCE_ROOM"),
        (int) number(world, group, "DOOR_ROOM"),
        value(world, group, "DOORWAYS").getAsBoolean(),
        value(world, group, "PLOTS").getAsBoolean(),
        value(world, group, "ENDS").getAsBoolean(),
        number(world, group, "NEAR_ERAS"),
        number(world, group, "OUTLIERS") / 100,
        number(world, group, "ARCH_LOW"),
        number(world, group, "ARCH_GROWS"));
  }

  /** How much of the screen's width a name over an entrance takes at most, from 0 to 1. */
  public static double streetNameScreen() {
    return number(world, "STREET_NAMES", "SCREEN");
  }

  /** How much of its street's width the name of the one it comes out on can take. */
  public static double crossingRoom() {
    return number(world, "STREET_NAMES", "CROSSING_ROOM");
  }

  /** How wide a street's name can get, as a share of how wide the street is. */
  public static double streetNameRoom() {
    return number(world, "STREET_NAMES", "ROOM");
  }

  /** How tall the name of the street ahead is, as a share of the one over it, or 0 for none. */
  public static double crossingName() {
    return number(world, "STREET_NAMES", "CROSSING");
  }

  /** How tall the folder in front of a street's name is, as a share of the name. */
  public static double streetSymbol() {
    return number(world, "STREET_NAMES", "SYMBOL");
  }

  public static int streetNameColor() {
    return rgb(value(world, "STREETS", "LABEL_FILL"));
  }

  public static int streetNameOutline() {
    return rgb(value(world, "STREETS", "LABEL_STROKE"));
  }

  public static int atlasNameColor() {
    return rgb(value(world, "LOBBY", "ATLAS_COLOR"));
  }

  public static int atlasNameEdge() {
    return rgb(value(world, "LOBBY", "ATLAS_EDGE"));
  }

  /** How many letters fly into the atlas each second. */
  public static double atlasLetters() {
    return number(world, "LOBBY", "ATLAS_LETTERS");
  }

  /** The smallest a city's map gets in the atlas. */
  public static int atlasLeast() {
    return (int) number(world, "LOBBY", "ATLAS_LEAST");
  }

  /** The largest a city's map gets in the atlas, and never less than the smallest. */
  public static int atlasMost() {
    return Math.max(atlasLeast(), (int) number(world, "LOBBY", "ATLAS_MOST"));
  }

  /** Whether the atlas asks GitHub for repos while someone types. */
  public static boolean atlasSearches() {
    return value(world, "LOBBY", "SEARCH").getAsBoolean();
  }

  public static int atlasSuggests() {
    return (int) number(world, "LOBBY", "SEARCH_MOST");
  }

  /** How many seconds after someone stops typing. */
  public static double atlasSearchesAfter() {
    return number(world, "LOBBY", "SEARCH_WAIT");
  }

  /** How loud the newest streets are, from 0 to 1. */
  public static double streetHum() {
    return number(world, "STREET_LIFE", "HUM");
  }

  /** How loud the most forgotten streets are, from 0 to 1. */
  public static double streetCreaks() {
    return number(world, "STREET_LIFE", "CREAKS");
  }

  /** Seconds, on average. */
  public static double streetCreaksEvery() {
    return number(world, "STREET_LIFE", "CREAKS_EVERY");
  }

  public static PictureSettings pictures() {
    String own = "PICTURES";
    String web = "BUILDINGS";
    return new PictureSettings(
        value(world, web, "MEDIA_ENABLED").getAsBoolean(),
        value(world, web, "DATA_ENABLED").getAsBoolean(),
        number(world, web, "MEDIA_SIDE_MARGIN_FRAC"),
        number(world, web, "MEDIA_BOTTOM_OFFSET_FLOORS"),
        rgb(value(world, web, "MEDIA_PLACEHOLDER_COLOR")),
        rgb(value(world, web, "DATA_COLOR")),
        Math.min(1, number(world, web, "MEDIA_EMISSION")),
        Math.min(1, number(world, web, "DATA_EMISSION")),
        (int) number(world, own, "MOST"),
        Integer.parseInt(value(world, own, "PIXELS").getAsString()),
        number(world, own, "LEAST"),
        number(world, own, "UNEVEN"));
  }

  /** The city's name across the screen of whoever arrives. */
  public static TitleLook title() {
    String own = "CITY_TITLE";
    return new TitleLook(
        value(world, own, "SHOWN").getAsBoolean(),
        number(world, own, "SIZE"),
        number(world, own, "FADE"),
        number(world, own, "STAY"));
  }

  public static boolean peopleGetHurt() {
    return value(world, "GUESTS", "HURT").getAsBoolean();
  }

  public static boolean peopleGetHungry() {
    return value(world, "GUESTS", "HUNGER").getAsBoolean();
  }

  /** For how long their rocket pushes them, as the game counts it. */
  public static int rocketLasts() {
    return value(world, "GUESTS", "ROCKET").getAsInt();
  }

  /** Whether everyone gets wings and a rocket. */
  public static boolean givesWings() {
    return value(world, "GUESTS", "GIFTS").getAsBoolean();
  }

  public static boolean givesMap() {
    return value(world, "CITY_MAP", "SHOWN").getAsBoolean();
  }

  public static MapColors mapColors() {
    boolean night = value(world, "NIGHT_MAP", "ENABLED").getAsBoolean();
    String map = night ? "NIGHT_MAP" : "CITY_MAP";
    // The first of the grass's two colors. Halfway between them it would look like water.
    int grass =
        night
            ? MapColors.mix(
                solidRgb(map, "PAGE"), wildGrass().getFirst(), number(world, map, "GROUND"))
            : solidRgb(map, "GRASS");
    return new MapColors(
        solidRgb(map, "PAPER"), solidRgb(map, "INK"), grass,
        solidRgb(map, "EARTH"), solidRgb(map, night ? "PAGE" : "PAPER"),
        night, night ? number(world, map, "GLOW") : 0,
        night ? number(world, map, "HILLS") : 0,
        night ? (int) number(world, map, "DETAIL") : 1,
        night ? number(world, map, "STREET_ERAS") : 0,
        night ? number(world, map, "TREES") : 0,
        night ? number(world, map, "TREES_FAR") : 0,
        night ? number(world, map, "STREET_FADE") : 0,
        night ? number(world, map, "GLOW_REACH") : 0,
        night ? number(world, map, "PATCHES") : 0,
        new MapColors.Faint(
            number(world, "CITY_MAP", "MOWN"), number(world, "CITY_MAP", "SHADOW"),
            number(world, "CITY_MAP", "SOFT")),
        new MapColors.Things(
            solidRgb(map, "WATER"), solidRgb(map, "FALLS"), solidRgb(map, "PORTAL_GROUND"),
            solidRgb(map, "BENCH"), number(world, "CITY_MAP", "GATES"),
            number(world, "CITY_MAP", "SMALL_FROM")),
        night ? solidRgb(map, "TINT") : 0xFFFFFFFF);
  }

  /** How buildings on the map show their age, which ends at the web app's own dullest color. */
  public static AgeFade mapAging() {
    String b = "BUILDINGS";
    return new AgeFade(
        number(world, b, "SATURATION_MIN") / Math.max(1, number(world, b, "SATURATION_MAX")),
        number(world, b, "LIGHTNESS_MIN") / Math.max(1, number(world, b, "LIGHTNESS_MAX")),
        number(world, "CITY_MAP", "AGE_FADE"));
  }

  private static int solidRgb(String group, String key) {
    return 0xFF000000 | rgb(value(world, group, key));
  }

  /** How many blocks across the map in a player's hand is. */
  public static double mapDistance() {
    return number(world, "CITY_MAP", "DISTANCE");
  }

  /** The same for the big one as it opens. */
  public static double mapOpens() {
    return number(world, "CITY_MAP", "OPENS");
  }

  /**
   * How a map shows names and icons.
   *
   * @param above from 0, on the ground, to 1, as high up as the settings go
   */
  public static MapLabels mapLabels(double above) {
    String map = "CITY_MAP";
    double name = number(world, map, "NAME_SIZE");
    double icon = number(world, map, "ICON_SIZE");
    double least = Math.min(name, number(world, map, "NAME_LEAST"));
    double far = number(world, map, "FAR_NAME_SIZE");
    double farIcon = number(world, map, "FAR_ICON_SIZE");
    return new MapLabels(
        between(name, far, above), between(least, far, above), least,
        between(icon, farIcon, above), farIcon * above, MapLabels.ROOM,
        badgeDarkness() * above, number(world, map, "FAR_QUIET") * above);
  }

  /** The same for the big map, where icons are only on the roofs they belong to. */
  public static MapLabels bigMapLabels(double above) {
    MapLabels held = mapLabels(above);
    return new MapLabels(
        held.name(), held.usual(), held.least(), number(world, "CITY_MAP", "FAR_ICON_SIZE"), 0,
        number(world, "CITY_MAP", "ICON_FROM"), 0, held.quiet());
  }

  private static double between(double from, double to, double by) {
    return from + (to - from) * by;
  }

  /** How many blocks across the big map is at its closest. */
  public static double mapClosest() {
    return number(world, "CITY_MAP", "CLOSEST");
  }

  /** Whether the big map marks what there is to find. */
  public static boolean mapShowsPlaces() {
    return value(world, "CITY_MAP", "PLACES").getAsBoolean();
  }

  /** How big those marks are, in the map's dots. */
  public static double mapPlaceSize() {
    return number(world, "CITY_MAP", "PLACE_SIZE");
  }

  /** How big its marks are when it shows the whole city, as a share of how big they are up close. */
  public static double mapFarMarks() {
    return number(world, "CITY_MAP", "FAR_MARKS");
  }

  /**
   * The color of the pins of one type of place, which nothing else on the map has.
   *
   * @param type FILE, COMMIT, FOLDER or PORTAL
   */
  public static int mapPinColor(String type) {
    return solidRgb("CITY_MAP", type + "_COLOR");
  }

  /** How many days before its scan count for a city's freshest folder. */
  public static int freshDays() {
    return value(world, "CITY_MAP", "FRESH_DAYS").getAsInt();
  }

  /** How bright the symbol on a pin is, as a share of the pin's color. */
  public static double mapSymbolShade() {
    return number(world, "CITY_MAP", "SYMBOL_SHADE");
  }

  /** What it says about something is written in. */
  public static int mapDetailColor() {
    return solidRgb("CITY_MAP", "DETAIL_COLOR");
  }

  /** How many blocks around someone have to be drawn before the big map closes on arrival. */
  public static double mapReady() {
    return number(world, "CITY_MAP", "READY");
  }

  /** Whether a click on the big map takes someone there. */
  public static boolean mapTravels() {
    return value(world, "CITY_MAP", "TRAVEL").getAsBoolean();
  }

  /** Whether what the big map shows is explained next to it. */
  public static boolean mapShowsKey() {
    return value(world, "CITY_MAP", "KEY").getAsBoolean();
  }

  /**
   * The name of the symbol on the pin that marks a place on the big map.
   *
   * @param place OLDEST, LATEST, LONGEST and so on
   */
  public static String mapPlace(String place) {
    return value(world, "CITY_MAP", place).getAsString();
  }

  /** How many blocks up the map is at its plainest. */
  public static double mapFarHeight() {
    return number(world, "CITY_MAP", "FAR_HEIGHT");
  }

  /** In how many seconds names and icons on the map come and go. */
  public static double mapFade() {
    return number(world, "CITY_MAP", "FADE");
  }

  public static double mapMarkerSize() {
    return number(world, "CITY_MAP", "MARKER_SIZE");
  }

  /** How big the faces of others are on the map. */
  public static double mapFriendSize() {
    return number(world, "CITY_MAP", "FRIEND_SIZE");
  }

  /** The color of the arrow that shows where someone is on the map, as RGB. */
  public static int mapMarkerColor() {
    return rgb(value(world, "CITY_MAP", "MARKER_COLOR"));
  }

  /** How high buildings stand up from the map. They lie flat at 0. */
  public static double mapTallness() {
    return number(world, "CITY_MAP", "TALLNESS");
  }

  /** How many more blocks the map shows for every block you are up. */
  public static double mapHeightZoom() {
    return number(world, "CITY_MAP", "HEIGHT_ZOOM");
  }

  /** From 0, where only lamps light a city, to 1. */
  public static double nightBrightness() {
    return number(world, "NIGHT", "BRIGHTNESS");
  }

  /** Where settings start: the web app's, and those only Minecraft has. */
  private static JsonObject starts() {
    JsonObject all = web();
    for (var group : shipped().getAsJsonObject("values").entrySet())
      if (!all.has(group.getKey())) all.add(group.getKey(), group.getValue());
    return all;
  }

  /** The web app's settings, without what it says about them. */
  static JsonObject web() {
    JsonObject all = new JsonObject();
    for (var group : read("settings-defaults.json").entrySet()) {
      JsonObject values = new JsonObject();
      for (var field : group.getValue().getAsJsonObject().entrySet())
        values.add(field.getKey(), solid(field.getValue().getAsJsonObject().get("default")));
      all.add(group.getKey(), values);
    }
    return all;
  }

  /** Minecraft has no see-through colors here, so those become plain ones. */
  private static JsonElement solid(JsonElement value) {
    if (!(value instanceof JsonPrimitive p) || !p.isString()) return value;
    Matcher see = RGBA.matcher(p.getAsString());
    if (!see.lookingAt()) return value;
    int[] parts = IntStream.rangeClosed(1, 3).map(i -> Integer.parseInt(see.group(i))).toArray();
    return new JsonPrimitive("#%02x%02x%02x".formatted(parts[0], parts[1], parts[2]));
  }

  /** The file with every setting of the mod, as it comes. */
  static JsonObject shipped() {
    return read("settings.json");
  }

  static void use(JsonObject file) {
    world = everything(file);
  }

  /** Every value there is: the web app's, then the file's own, then those that follow another. */
  static JsonObject everything(JsonObject file) {
    JsonObject all = defaults();
    JsonObject own = file.getAsJsonObject("values");
    for (var group : own.entrySet()) {
      if (!all.has(group.getKey())) all.add(group.getKey(), new JsonObject());
      for (var e : group.getValue().getAsJsonObject().entrySet())
        all.getAsJsonObject(group.getKey()).add(e.getKey(), ready(e.getValue()));
    }
    for (WorldSettings.Setting s : WorldSettings.settings(file))
      s.follow()
          .forEach(
              (f, share) -> {
                JsonObject given = own.getAsJsonObject(f.group());
                if (given != null && given.has(f.key())) return;
                if (!all.has(f.group())) all.add(f.group(), new JsonObject());
                Field main = s.parts().getFirst().field();
                all.getAsJsonObject(f.group())
                    .add(f.key(), share(value(all, main.group(), main.key()), share));
              });
    return all;
  }

  /** So much of a number, without the crumbs of working it out. A switch is just the same. */
  private static JsonElement share(JsonElement of, double share) {
    if (of.getAsJsonPrimitive().isBoolean()) return of;
    return new JsonPrimitive(Math.rint(of.getAsDouble() * share * EXACT) / EXACT);
  }

  /** A number from a file is kept as text and read again at every use, many times a picture. */
  private static JsonElement ready(JsonElement value) {
    return value instanceof JsonPrimitive p && p.isNumber()
        ? new JsonPrimitive(p.getAsDouble())
        : value;
  }

  public static PaletteSettings paletteDefaults() {
    return palette(defaults());
  }

  static JsonObject defaults() {
    return STARTS.deepCopy();
  }

  private static JsonObject read(String name) {
    try (InputStream in = SettingsLoader.class.getResourceAsStream("/codecity/" + name)) {
      if (in == null) throw new IllegalStateException(name + " is missing");
      return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
          .getAsJsonObject();
    } catch (IOException e) {
      throw new IllegalStateException(name + " can't be read", e);
    }
  }

  private static LayoutSettings layout(
      JsonObject all, double stepsPerUnit, double streetMargin, double streetPerBuilding,
      RangeStat bytes, RangeStat lines) {
    String dims = "BUILDING_DIMENSIONS";
    String streets = "STREET_LAYOUT";
    List<LayoutSettings.Tier> tiers = new ArrayList<>();
    for (JsonElement e : value(all, "STREET_TIERS", "TIERS").getAsJsonArray()) {
      JsonObject tier = e.getAsJsonObject();
      tiers.add(
          new LayoutSettings.Tier(
              tier.get("min_descendants").getAsInt(), tier.get("width").getAsDouble()));
    }
    return new LayoutSettings(
        value(all, dims, "MIN_FLOORS").getAsInt(),
        value(all, dims, "MAX_FLOORS").getAsInt(),
        number(all, dims, "FULL_HEIGHT_LINES"),
        number(all, dims, "FLOOR_HEIGHT"),
        number(all, dims, "EMPTY_SLAB_FLOORS"),
        number(all, dims, "MIN_WIDTH"),
        number(all, dims, "MAX_WIDTH"),
        stepsPerUnit,
        number(all, dims, "FULL_WIDTH_KB"),
        bytes,
        lines,
        number(all, dims, "DISTANCE_FROM_ROAD"),
        number(all, dims, "DATA_HEIGHT_RATIO"),
        number(all, streets, "BUILDING_GAP"),
        number(all, streets, "STREET_GAP"),
        streetMargin,
        streetPerBuilding,
        number(all, streets, "ROOT_END_PAD"),
        number(all, streets, "PARENT_JOIN_PAD"),
        value(all, streets, "END_BUFFER").getAsBoolean(),
        number(all, "GEM_SIZING", "RADIUS_AS_STREET_FRAC"),
        number(all, "GEM_SIZING", "MIN_RADIUS"),
        List.copyOf(tiers));
  }

  private static Aging aging(JsonObject all) {
    return new Aging(
        number(all, "BUILDINGS", "HALF_LIFE_DAYS"), number(all, "WEAR", "RUIN") * DAYS_PER_YEAR,
        number(all, "WEAR", "FIXES"));
  }

  /** In how many edit weeks a file gets to the last era. */
  public static int lastEra() {
    return (int) number(world, "ERAS", "LAST");
  }

  static PaletteSettings palette(JsonObject all) {
    Map<String, Integer> hues = new HashMap<>();
    value(all, "BUILDINGS", "HUE_EXT_MAP")
        .getAsJsonObject()
        .entrySet()
        .forEach(e -> hues.put(e.getKey(), e.getValue().getAsInt()));
    Map<String, String> colors = new HashMap<>();
    read("file-colors.json")
        .entrySet()
        .forEach(e -> colors.put(e.getKey(), e.getValue().getAsString()));
    return new PaletteSettings(
        aging(all),
        Map.copyOf(hues),
        Map.copyOf(colors));
  }

  private static double number(JsonObject all, String store, String key) {
    return value(all, store, key).getAsDouble();
  }

  static JsonElement value(JsonObject all, String store, String key) {
    JsonObject fields = all.getAsJsonObject(store);
    if (fields == null || !fields.has(key)) {
      throw new IllegalStateException("No setting " + store + "." + key);
    }
    return fields.get(key);
  }
}
