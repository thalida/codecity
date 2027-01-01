package io.codecity.core.settings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * What's set differently from where settings start, while it's being changed. A web app setting put
 * back to the start isn't kept, so it follows the web app from then on.
 */
public final class WorldSettings {
  /** What the web app says about an effect Minecraft doesn't have. */
  private static final String BLOOM = " Requires Bloom enabled[^.]*\\.";

  /** The settings that change something in Minecraft today. */
  private static final List<Field> FIELDS =
      List.of(
          new Field("FILE_ICONS", "SHOWN"),
          new Field("FILE_ICONS", "SIZE"),
          new Field("FILE_ICONS", "STREET_SIZE"),
          new Field("FILE_ICONS", "HEIGHT"),
          new Field("FILE_ICONS", "BADGE"),
          new Field("FILE_ICONS", "COLOR"),
          new Field("FILE_ICONS", "MOST"),
          new Field("FILE_ICONS", "FADE_FROM"),
          new Field("FILE_ICONS", "FADE_TO"),
          new Field("FILE_ICONS", "FAINT"),
          new Field("DOOR_LABELS", "SHOWN"),
          new Field("DOOR_LABELS", "ICON_SIZE"),
          new Field("DOOR_LABELS", "NAME_SIZE"),
          new Field("DOOR_LABELS", "HEIGHT"),
          new Field("DOOR_LABELS", "MOST"),
          new Field("DOOR_LABELS", "FADE_FROM"),
          new Field("DOOR_LABELS", "FADE_TO"),
          new Field("DOOR_LABELS", "FAINT"),
          new Field("DOOR_LABELS", "ROOM"),
          new Field("DOOR_LABELS", "FULL"),
          new Field("DOOR_LABELS", "SCREEN"),
          new Field("HOVER", "SHOWN"),
          new Field("HOVER", "GROW"),
          new Field("HOVER", "BRIGHT"),
          new Field("HOVER", "OUTLINE"),
          new Field("HOVER", "COLOR"),
          new Field("HOVER", "DELAY"),
          new Field("HOVER", "FADE"),
          new Field("HOVER", "FADE_OUT"),
          new Field("FILE_CARD", "SHOWN"),
          new Field("FILE_CARD", "DISTANCE"),
          new Field("FILE_CARD", "FLYING"),
          new Field("FILE_CARD", "ROADS"),
          new Field("FILE_CARD", "GROUND_NAME"),
          new Field("FILE_CARD", "WIDE"),
          new Field("FILE_CARD", "MESSAGE"),
          new Field("FILE_CARD", "TALLEST"),
          new Field("FILE_CARD", "SLIDE"),
          new Field("FILE_CARD", "DOOR"),
          new Field("FILE_CARD", "KIND"),
          new Field("FILE_CARD", "KIND_SIZE"),
          new Field("FILE_CARD", "PATH"),
          new Field("FILE_CARD", "FINDS"),
          new Field("FILE_CARD", "ERA"),
          new Field("FILE_CARD", "WEAR"),
          new Field("FILE_CARD", "TREE"),
          new Field("FILE_CARD", "ALLAYS"),
          new Field("FILE_CARD", "AUTHORS"),
          new Field("FILE_CARD", "SIZE"),
          new Field("FILE_CARD", "NAME"),
          new Field("FILE_CARD", "INK"),
          new Field("FILE_CARD", "FACTS"),
          new Field("FILE_CARD", "TITLE"),
          new Field("FILE_CARD", "LINES"),
          new Field("FILE_CARD", "ROOM"),
          new Field("FILE_CARD", "LOOKS"),
          new Field("FILE_CARD", "WHY"),
          new Field("FILE_CARD", "NEXT"),
          new Field("FILE_CARD", "AHEAD"),
          new Field("FILE_CARD", "DIM"),
          new Field("FILE_CARD", "BAR"),
          new Field("FILE_CARD", "NEW_COLOR"),
          new Field("FILE_CARD", "WORN_COLOR"),
          new Field("FILE_CARD", "SAPLING"),
          new Field("FILE_CARD", "CANOPY"),
          new Field("FILE_CARD", "YOUNG_COLOR"),
          new Field("FILE_CARD", "GROWN_COLOR"),
          new Field("FILE_CARD", "APART"),
          new Field("FILE_CARD", "LATER"),
          new Field("FILE_CARD", "DROP"),
          new Field("FILE_CARD", "PLACE"),
          new Field("WEAR_ICONS", "FRESH"),
          new Field("WEAR_ICONS", "LIGHT"),
          new Field("WEAR_ICONS", "WORN"),
          new Field("WEAR_ICONS", "OLD"),
          new Field("LANDMARKS", "SHOWN"),
          new Field("LANDMARKS", "MOST"),
          new Field("LANDMARKS", "STARTS"),
          new Field("LANDMARKS", "PULL"),
          new Field("LANDMARKS", "FADE"),
          new Field("LANDMARKS", "SLIDE"),
          new Field("LANDMARKS", "NAMES"),
          new Field("LANDMARKS", "WITHIN"),
          new Field("STREET_LIFE", "PARTICLES"),
          new Field("STREET_LIFE", "MUSIC"),
          new Field("STREET_LIFE", "REACH"),
          new Field("STREET_LIFE", "AIR_CLEAR"),
          new Field("STREET_LIFE", "FOG"),
          new Field("STREET_LIFE", "FOG_PALE"),
          new Field("STREET_LIFE", "FOG_SIGHT"),
          new Field("STREET_LIFE", "FOG_FADE"),
          new Field("STREET_LIFE", "TOUCH_REACH"),
          new Field("STREET_LIFE", "TOUCH_SOUND"),
          new Field("STREET_LIFE", "ARCH_SOUND"),
          new Field("STREET_LIFE", "ARCH_AGAIN"),
          new Field("STREET_LIFE", "WAKE_REACH"),
          new Field("STREET_LIFE", "WAKE_RISE"),
          new Field("STREET_LIFE", "HUM"),
          new Field("STREET_LIFE", "CREAKS"),
          new Field("STREET_LIFE", "CREAKS_EVERY"),
          new Field("STREET_NAMES", "SHOWN"),
          new Field("STREET_NAMES", "HEIGHT"),
          new Field("STREET_NAMES", "FRONT"),
          new Field("STREET_NAMES", "ROOM"),
          new Field("STREET_NAMES", "SYMBOL"),
          new Field("STREET_NAMES", "SCREEN"),
          new Field("STREET_NAMES", "CROSSING"),
          new Field("STREET_NAMES", "CROSSING_ROOM"),
          new Field("STREET_NAMES", "MOST"),
          new Field("STREET_NAMES", "FADE_FROM"),
          new Field("STREET_NAMES", "FADE_TO"),
          new Field("STREET_NAMES", "FAINT"),
          new Field("GROUND_NAME", "SIZE"),
          new Field("GROUND_NAME", "ROOM"),
          new Field("GROUND_NAME", "SCREEN"),
          new Field("GROUND_NAME", "AHEAD"),
          new Field("GROUND_NAME", "BELOW"),
          new Field("GROUND_NAME", "STAYS"),
          new Field("GROUND_NAME", "DOWN"),
          new Field("GROUND_NAME", "OFF"),
          new Field("GROUND_NAME", "OPACITY"),
          new Field("GROUND_NAME", "GROWS"),
          new Field("GROUND_NAME", "FADE"),
          new Field("GROUND_NAME", "SLIDE"),
          new Field("GROUND_NAME", "GIVES_WAY"),
          new Field("STREETS", "LABEL_HEIGHT_FRAC"),
          new Field("STREETS", "LABEL_FILL"),
          new Field("STREETS", "LABEL_STROKE"),
          new Field("STREET_LOOK", "WEAR"),
          new Field("STREET_LOOK", "NEAR_ERAS"),
          new Field("STREET_LOOK", "OUTLIERS"),
          new Field("STREET_LOOK", "ARCH_LOW"),
          new Field("STREET_LOOK", "ARCH_GROWS"),
          new Field("STREET_LOOK", "LAMP_ROOM"),
          new Field("STREET_LOOK", "THINGS_ROOM"),
          new Field("STREET_LOOK", "THINGS_BESIDE"),
          new Field("STREET_LOOK", "CLEAR_WAY"),
          new Field("STREET_LOOK", "THINGS_TRIES"),
          new Field("STREET_LOOK", "ENTRANCE_ROOM"),
          new Field("STREET_LOOK", "DOOR_ROOM"),
          new Field("STREET_LOOK", "DOORWAYS"),
          new Field("STREET_LOOK", "PLOTS"),
          new Field("STREET_LOOK", "ENDS"),
          new Field("GEM", "SIDES"),
          new Field("GEM", "EDGE_COLOR"),
          new Field("GEM", "BODY_OPACITY"),
          new Field("GEM", "FACE_1"),
          new Field("GEM", "FACE_2"),
          new Field("GEM", "FACE_3"),
          new Field("GEM", "FACE_4"),
          new Field("GEM", "FACE_5"),
          new Field("GEM", "FACE_6"),
          new Field("GEM", "FACE_7"),
          new Field("GEM", "FACE_8"),
          new Field("GEM", "GLOW_ENABLED"),
          new Field("GEM", "GLOW_INNER_SCALE"),
          new Field("GEM", "GLOW_INNER_OPACITY"),
          new Field("GEM", "GLOW_OUTER_SCALE"),
          new Field("GEM", "GLOW_OUTER_OPACITY"),
          new Field("GEM", "GLOW_EMISSION"),
          new Field("GEM", "GLOW_ANIMATE_COLORS"),
          new Field("GEM", "GLOW_CYCLE_PERIOD_SECONDS"),
          new Field("GEM", "ROTATION_SPEED"),
          new Field("GEM", "BOB_FREQUENCY"),
          new Field("GEM", "BOB_AMPLITUDE_FRAC"),
          new Field("GEM_SIZING", "RADIUS_AS_STREET_FRAC"),
          new Field("GEM_SIZING", "MIN_RADIUS"),
          new Field("START_GEM", "HEIGHT"),
          new Field("START_GEM", "BEAM"),
          new Field("START_GEM", "BEAM_WIDTH"),
          new Field("START_GEM", "FORM"),
          new Field("START_GEM", "TURN"),
          new Field("START_GEM", "INSIDE"),
          new Field("START_GEM", "CLEAR"),
          new Field("START_GEM", "SHADED"),
          new Field("REPO_LABEL", "ENABLED"),
          new Field("REPO_LABEL", "HEIGHT_PCT"),
          new Field("REPO_LABEL", "FONT_SIZE"),
          new Field("REPO_LABEL", "TEXT_COLOR"),
          new Field("REPO_LABEL", "OPACITY"),
          new Field("REPO_LABEL", "ANIMATION_SPEED"),
          new Field("CITY_NAME", "EDGE_COLOR"),
          new Field("CITY_NAME", "TINT"),
          new Field("CITY_NAME", "GLEAM"),
          new Field("CITY_NAME", "SHADED"),
          new Field("CITY_NAME", "DEPTH"),
          new Field("CITY_NAME", "WIDEST"),
          new Field("CITY_NAME", "SCREEN"),
          new Field("CITY_NAME", "FAR"),
          new Field("CITY_NAME", "FOLLOWS"),
          new Field("CITY_NAME", "FOLLOW_SPEED"),
          new Field("CITY_NAME", "HIGHEST"),
          new Field("CITY_NAME", "LOWEST"),
          new Field("CITY_TITLE", "SHOWN"),
          new Field("CITY_TITLE", "SIZE"),
          new Field("CITY_TITLE", "FADE"),
          new Field("CITY_TITLE", "STAY"),
          new Field("PICTURES", "MOST"),
          new Field("PICTURES", "PIXELS"),
          new Field("PICTURES", "DIMS"),
          new Field("PICTURES", "LEAST"),
          new Field("PICTURES", "UNEVEN"),
          new Field("BUILDINGS", "MEDIA_ENABLED"),
          new Field("BUILDINGS", "MEDIA_SIDE_MARGIN_FRAC"),
          new Field("BUILDINGS", "MEDIA_BOTTOM_OFFSET_FLOORS"),
          new Field("BUILDINGS", "MEDIA_PLACEHOLDER_COLOR"),
          new Field("BUILDINGS", "MEDIA_EMISSION"),
          new Field("BUILDINGS", "DATA_ENABLED"),
          new Field("BUILDINGS", "DATA_COLOR"),
          new Field("BUILDINGS", "DATA_EMISSION"),
          new Field("CITY_MAP", "SHOWN"),
          new Field("CITY_MAP", "DISTANCE"),
          new Field("CITY_MAP", "OPENS"),
          new Field("CITY_MAP", "CLOSEST"),
          new Field("CITY_MAP", "PLACES"),
          new Field("CITY_MAP", "PLACE_SIZE"),
          new Field("CITY_MAP", "FAR_MARKS"),
          new Field("CITY_MAP", "FILE_COLOR"),
          new Field("CITY_MAP", "COMMIT_COLOR"),
          new Field("CITY_MAP", "FOLDER_COLOR"),
          new Field("CITY_MAP", "PORTAL_COLOR"),
          new Field("CITY_MAP", "SYMBOL_SHADE"),
          new Field("CITY_MAP", "DETAIL_COLOR"),
          new Field("CITY_MAP", "OLDEST"),
          new Field("CITY_MAP", "LATEST"),
          new Field("CITY_MAP", "MOST_EDITED"),
          new Field("CITY_MAP", "LONGEST"),
          new Field("CITY_MAP", "BIGGEST_FILE"),
          new Field("CITY_MAP", "FIRST_COMMIT"),
          new Field("CITY_MAP", "LAST_COMMIT"),
          new Field("CITY_MAP", "BIGGEST_COMMIT"),
          new Field("CITY_MAP", "BIGGEST_FOLDER"),
          new Field("CITY_MAP", "FRESHEST"),
          new Field("CITY_MAP", "STALEST"),
          new Field("CITY_MAP", "FRESH_DAYS"),
          new Field("CITY_MAP", "PORTAL"),
          new Field("CITY_MAP", "TRAVEL"),
          new Field("CITY_MAP", "READY"),
          new Field("CITY_MAP", "KEY"),
          new Field("CITY_MAP", "HEIGHT_ZOOM"),
          new Field("CITY_MAP", "NAME_SIZE"),
          new Field("CITY_MAP", "NAME_LEAST"),
          new Field("CITY_MAP", "FAR_HEIGHT"),
          new Field("CITY_MAP", "FAR_NAME_SIZE"),
          new Field("CITY_MAP", "FAR_ICON_SIZE"),
          new Field("CITY_MAP", "FAR_QUIET"),
          new Field("CITY_MAP", "MARKER_SIZE"),
          new Field("CITY_MAP", "MARKER_COLOR"),
          new Field("CITY_MAP", "TALLNESS"),
          new Field("CITY_MAP", "AGE_FADE"),
          new Field("CITY_MAP", "ICON_SIZE"),
          new Field("CITY_MAP", "ICON_FROM"),
          new Field("CITY_MAP", "FADE"),
          new Field("CITY_MAP", "PAPER"),
          new Field("CITY_MAP", "INK"),
          new Field("CITY_MAP", "GRASS"),
          new Field("CITY_MAP", "EARTH"),
          new Field("CITY_MAP", "SHADOW"),
          new Field("CITY_MAP", "MOWN"),
          new Field("CITY_MAP", "SOFT"),
          new Field("CITY_MAP", "WATER"),
          new Field("CITY_MAP", "FALLS"),
          new Field("CITY_MAP", "PORTAL_GROUND"),
          new Field("CITY_MAP", "BENCH"),
          new Field("CITY_MAP", "GATES"),
          new Field("CITY_MAP", "SMALL_FROM"),
          new Field("NIGHT_MAP", "ENABLED"),
          new Field("NIGHT_MAP", "TINT"),
          new Field("NIGHT_MAP", "PAGE"),
          new Field("NIGHT_MAP", "PAPER"),
          new Field("NIGHT_MAP", "STREET_ERAS"),
          new Field("NIGHT_MAP", "STREET_FADE"),
          new Field("NIGHT_MAP", "TREES"),
          new Field("NIGHT_MAP", "TREES_FAR"),
          new Field("NIGHT_MAP", "INK"),
          new Field("NIGHT_MAP", "EARTH"),
          new Field("NIGHT_MAP", "GLOW"),
          new Field("NIGHT_MAP", "GLOW_REACH"),
          new Field("NIGHT_MAP", "GROUND"),
          new Field("NIGHT_MAP", "HILLS"),
          new Field("NIGHT_MAP", "PATCHES"),
          new Field("NIGHT_MAP", "DETAIL"),
          new Field("NIGHT_MAP", "WATER"),
          new Field("NIGHT_MAP", "FALLS"),
          new Field("NIGHT_MAP", "PORTAL_GROUND"),
          new Field("NIGHT_MAP", "BENCH"),
          new Field("LOBBY", "GROUND"),
          new Field("LOBBY", "LEVEL"),
          new Field("LOBBY", "RISE"),
          new Field("LOBBY", "CALM"),
          new Field("LOBBY", "PLANTS"),
          new Field("LOBBY", "ATLAS_COLOR"),
          new Field("LOBBY", "ATLAS_EDGE"),
          new Field("LOBBY", "ATLAS_LETTERS"),
          new Field("LOBBY", "ATLAS_LEAST"),
          new Field("LOBBY", "ATLAS_MOST"),
          new Field("LOBBY", "SEARCH"),
          new Field("LOBBY", "SEARCH_MOST"),
          new Field("LOBBY", "SEARCH_WAIT"),
          new Field("GUESTS", "HURT"),
          new Field("GUESTS", "HUNGER"),
          new Field("GUESTS", "GIFTS"),
          new Field("GUESTS", "ROCKET"),
          new Field("NIGHT", "BRIGHTNESS"),
          new Field("SCENE", "SKY_COLOR"),
          new Field("SCENE", "STARS_ENABLED"),
          new Field("SCENE", "STARS_DENSITY"),
          new Field("SCENE", "AURORA_ENABLED"),
          new Field("SCENE", "AURORA_INTENSITY"),
          new Field("STAR_RIVER", "EDGE"),
          new Field("STAR_RIVER", "MIDDLE"),
          new Field("STAR_RIVER", "HEART"),
          new Field("STAR_RIVER", "DUST"),
          new Field("STAR_RIVER", "CROWD"),
          new Field("STAR_RIVER", "STARS"),
          new Field("STAR_RIVER", "BIG_STARS"),
          new Field("STAR_RIVER", "HORIZON"),
          new Field("SCENE", "FOG_ENABLED"),
          new Field("SCENE", "FOG_COLOR"),
          new Field("SCENE", "FOG_INTENSITY"),
          new Field("WORLD", "GROUND_BUFFER_PERCENT"),
          new Field("ISLAND", "ENABLED"),
          new Field("ISLAND", "IRREGULARITY"),
          new Field("ISLAND", "DEPTH"),
          new Field("ISLAND", "ROUNDNESS"),
          new Field("ISLAND", "GRASS_THICKNESS"),
          new Field("UNDERSIDE", "WAVES"),
          new Field("UNDERSIDE", "ROCK"),
          new Field("UNDERSIDE", "SOIL"),
          new Field("UNDERSIDE", "SOIL_2"),
          new Field("UNDERSIDE", "SOIL_3"),
          new Field("UNDERSIDE", "WET"),
          new Field("UNDERSIDE", "WET_2"),
          new Field("UNDERSIDE", "WET_3"),
          new Field("UNDERSIDE", "WOODS"),
          new Field("UNDERSIDE", "WOODS_2"),
          new Field("UNDERSIDE", "LAYER"),
          new Field("UNDERSIDE", "LAYER_2"),
          new Field("UNDERSIDE", "LAYER_3"),
          new Field("UNDERSIDE", "LAYER_4"),
          new Field("UNDERSIDE", "LAYER_5"),
          new Field("UNDERSIDE", "SEAM"),
          new Field("UNDERSIDE", "SEAM_2"),
          new Field("UNDERSIDE", "SEAM_3"),
          new Field("UNDERSIDE", "SEAM_4"),
          new Field("UNDERSIDE", "SEAM_5"),
          new Field("UNDERSIDE", "GEMS"),
          new Field("UNDERSIDE", "GEMS_FROM"),
          new Field("UNDERSIDE", "GEM"),
          new Field("UNDERSIDE", "GEM_2"),
          new Field("UNDERSIDE", "GEM_3"),
          new Field("UNDERSIDE", "GEM_4"),
          new Field("UNDERSIDE", "GEM_5"),
          new Field("UNDERSIDE", "GEM_6"),
          new Field("UNDERSIDE", "GEM_7"),
          new Field("UNDERSIDE", "GARDENS"),
          new Field("UNDERSIDE", "THICK"),
          new Field("UNDERSIDE", "GROWTH"),
          new Field("UNDERSIDE", "VINES"),
          new Field("UNDERSIDE", "LANTERNS"),
          new Field("UNDERSIDE", "CRYSTALS"),
          new Field("UNDERSIDE", "CRYSTALS_FROM"),
          new Field("UNDERSIDE", "GLOW"),
          new Field("PLAINS", "WALL"),
          new Field("PLAINS", "HILLS"),
          new Field("PLAINS", "LEVEL"),
          new Field("PLAINS", "RISE"),
          new Field("PLAINS", "WIDTH"),
          new Field("WATER", "PONDS"),
          new Field("WATER", "SPILLING"),
          new Field("WATER", "WIDTH"),
          new Field("WATER", "TRIES"),
          new Field("WATER", "GAPS"),
          new Field("WATER", "GAP_WIDTH"),
          new Field("WATER", "AWAY"),
          new Field("WATER", "FALL"),
          new Field("WATER", "MIST"),
          new Field("POND", "PLANTS"),
          new Field("POND", "SHORE"),
          new Field("POND", "BESIDE"),
          new Field("POND", "BESIDE_2"),
          new Field("POND", "BESIDE_3"),
          new Field("POND", "BESIDE_4"),
          new Field("POND", "SHALLOW"),
          new Field("POND", "SHALLOW_2"),
          new Field("POND", "SHALLOW_3"),
          new Field("POND", "SHALLOW_4"),
          new Field("POND", "MIDDLE"),
          new Field("POND", "MIDDLE_2"),
          new Field("POND", "MIDDLE_3"),
          new Field("POND", "MIDDLE_4"),
          new Field("POND", "DEEP"),
          new Field("POND", "DEEP_2"),
          new Field("POND", "DEEP_3"),
          new Field("POND", "DEEP_4"),
          new Field("BENCHES", "MANY"),
          new Field("BENCHES", "APART"),
          new Field("SKY_CHANGE", "AMOUNT"),
          new Field("SKY_CHANGE", "MINUTES"),
          new Field("SKY_CHANGE", "STARS"),
          new Field("SKY_CHANGE", "FOG"),
          new Field("DAY", "CHANGES"),
          new Field("DAY", "MINUTES"),
          new Field("DAY", "DARK"),
          new Field("DAY", "NEAR"),
          new Field("DAY", "HIGH"),
          new Field("RAIN_SKY", "OFTEN"),
          new Field("RAIN_SKY", "STORMS"),
          new Field("RAIN_SKY", "GRAY"),
          new Field("RAIN_SKY", "DARK"),
          new Field("RAIN_SKY", "HIDES"),
          new Field("TWILIGHT_SKY", "TOP"),
          new Field("TWILIGHT_SKY", "LOW"),
          new Field("TWILIGHT_SKY", "SUN"),
          new Field("TWILIGHT_SKY", "GLOW"),
          new Field("TWILIGHT_SKY", "RIVER"),
          new Field("TWILIGHT_SKY", "CLOUDS"),
          new Field("TWILIGHT_SKY", "STARS"),
          new Field("TWILIGHT_SKY", "LIGHT"),
          new Field("TWILIGHT_SKY", "BRIGHT"),
          new Field("SUNRISE_SKY", "TOP"),
          new Field("SUNRISE_SKY", "LOW"),
          new Field("SUNRISE_SKY", "SUN"),
          new Field("SUNRISE_SKY", "GLOW"),
          new Field("SUNRISE_SKY", "RIVER"),
          new Field("SUNRISE_SKY", "CLOUDS"),
          new Field("SUNRISE_SKY", "STARS"),
          new Field("SUNRISE_SKY", "LIGHT"),
          new Field("SUNRISE_SKY", "BRIGHT"),
          new Field("DAY_SKY", "TOP"),
          new Field("DAY_SKY", "LOW"),
          new Field("DAY_SKY", "SUN"),
          new Field("DAY_SKY", "GLOW"),
          new Field("DAY_SKY", "RIVER"),
          new Field("DAY_SKY", "CLOUDS"),
          new Field("DAY_SKY", "STARS"),
          new Field("DAY_SKY", "LIGHT"),
          new Field("DAY_SKY", "BRIGHT"),
          new Field("SUNSET_SKY", "TOP"),
          new Field("SUNSET_SKY", "LOW"),
          new Field("SUNSET_SKY", "SUN"),
          new Field("SUNSET_SKY", "GLOW"),
          new Field("SUNSET_SKY", "RIVER"),
          new Field("SUNSET_SKY", "CLOUDS"),
          new Field("SUNSET_SKY", "STARS"),
          new Field("SUNSET_SKY", "LIGHT"),
          new Field("SUNSET_SKY", "BRIGHT"),
          new Field("STREET_LIFE", "LIGHT"),
          new Field("STREET_LIFE", "LIGHT_FADE"),
          new Field("STREET_LIFE", "SOUND_FADE"),
          new Field("BATS", "MOST"),
          new Field("BATS", "FROM"),
          new Field("BATS", "NEAR"),
          new Field("BATS", "ROAM"),
          new Field("CITY_MAP", "FRIENDS"),
          new Field("CITY_MAP", "FRIEND_SIZE"),
          new Field("ARRIVAL_GLOW", "STRENGTH"),
          new Field("ARRIVAL_GLOW", "LASTS"),
          new Field("WILD", "FLOWERS"),
          new Field("WILD", "GLOW"),
          new Field("WILD", "GLADES"),
          new Field("WILD", "MOSS"),
          new Field("WILD", "SHADE"),
          new Field("WILD", "MARSH"),
          new Field("WILD", "PLACES"),
          new Field("WILD", "BOULDERS"),
          new Field("WILD", "LOGS"),
          new Field("WILD", "SOFT"),
          new Field("WILD", "FROM"),
          new Field("WILD", "GRASS"),
          new Field("WILD", "CALM"),
          new Field("WILD", "DRIFTS"),
          new Field("WILD", "ERAS"),
          new Field("WILD", "GRASS_COLOR"),
          new Field("WILD", "GRASS_COLOR_2"),
          new Field("WILD", "LEAF_COLOR"),
          new Field("FOOTPRINT", "ENABLED"),
          new Field("FOOTPRINT", "HALO_WIDTH"),
          new Field("BUILDING_DIMENSIONS", "MIN_FLOORS"),
          new Field("BUILDING_DIMENSIONS", "MAX_FLOORS"),
          new Field("BUILDING_DIMENSIONS", "FULL_HEIGHT_LINES"),
          new Field("BUILDING_DIMENSIONS", "MIN_WIDTH"),
          new Field("BUILDING_DIMENSIONS", "MAX_WIDTH"),
          new Field("FILE_SIZES", "SHORTEST"),
          new Field("FILE_SIZES", "SMALLEST"),
          new Field("BUILDING_DIMENSIONS", "FULL_WIDTH_KB"),
          new Field("BUILDING_DIMENSIONS", "DATA_HEIGHT_RATIO"),
          new Field("BUILDING_DIMENSIONS", "DISTANCE_FROM_ROAD"),
          new Field("BUILDINGS", "HALF_LIFE_DAYS"),
          new Field("WEAR", "RUIN"),
          new Field("WEAR", "FIXES"),
          new Field("WEAR", "CURVE"),
          new Field("WEAR", "LEAD"),
          new Field("WEAR", "WINDOWS"),
          new Field("WEAR", "LIGHT"),
          new Field("WEAR", "WORN"),
          new Field("WEAR", "OLD"),
          new Field("WEAR", "UNDATED"),
          new Field("WEAR", "RUNS"),
          new Field("WEAR", "PUDDLES"),
          new Field("WEAR", "PUDDLE"),
          new Field("ERAS", "LAST"),
          new Field("STREET_LAYOUT", "BUILDING_GAP"),
          new Field("STREET_LAYOUT", "STREET_GAP"),
          new Field("STREET_SPACE", "AROUND"),
          new Field("STREET_LAYOUT", "ROOT_END_PAD"),
          new Field("STREET_LAYOUT", "PARENT_JOIN_PAD"),
          new Field("STREET_LAYOUT", "END_BUFFER"),
          new Field("STREET_TIERS", "TIERS"),
          new Field("STREET_SPACE", "FOR_BUILDINGS"),
          new Field("TREES", "ENABLED"),
          new Field("TREES", "MIN_HEIGHT"),
          new Field("TREES", "MAX_HEIGHT"),
          new Field("FOREST", "GROWN_AT"),
          new Field("TREES", "MIN_WIDTH"),
          new Field("TREES", "MAX_WIDTH"),
          new Field("TREES", "WIDTH_AGE_FLOOR"),
          new Field("TREES", "CITY_CLEARANCE_PERCENT"),
          new Field("TREES", "DENSITY_FALLOFF"),
          new Field("FOREST", "APART"),
          new Field("FOREST", "TOGETHER"),
          new Field("FOREST", "BLEND"),
          new Field("FOREST", "VARY"),
          new Field("FOREST", "OLD_GROVE"),
          new Field("LEAVES", "JANUARY"),
          new Field("LEAVES", "FEBRUARY"),
          new Field("LEAVES", "MARCH"),
          new Field("LEAVES", "APRIL"),
          new Field("LEAVES", "MAY"),
          new Field("LEAVES", "JUNE"),
          new Field("LEAVES", "JULY"),
          new Field("LEAVES", "AUGUST"),
          new Field("LEAVES", "SEPTEMBER"),
          new Field("LEAVES", "OCTOBER"),
          new Field("LEAVES", "NOVEMBER"),
          new Field("LEAVES", "DECEMBER"),
          new Field("TREE_WOOD", "WINTER"),
          new Field("TREE_WOOD", "WINTER_2"),
          new Field("TREE_WOOD", "WINTER_3"),
          new Field("TREE_WOOD", "SPRING"),
          new Field("TREE_WOOD", "SPRING_2"),
          new Field("TREE_WOOD", "SPRING_3"),
          new Field("TREE_WOOD", "SUMMER"),
          new Field("TREE_WOOD", "SUMMER_2"),
          new Field("TREE_WOOD", "SUMMER_3"),
          new Field("TREE_WOOD", "FALL"),
          new Field("TREE_WOOD", "FALL_2"),
          new Field("TREE_WOOD", "FALL_3"),
          new Field("TREE_LIGHT", "LEVEL"),
          new Field("TREE_LIGHT", "EVERY"),
          new Field("TREE_LITTER", "WINTER"),
          new Field("TREE_LITTER", "SPRING"),
          new Field("TREE_LITTER", "SUMMER"),
          new Field("TREE_LITTER", "FALL"),
          new Field("TREE_LITTER", "AMOUNT"),
          new Field("TREE_LITTER", "REACH"),
          new Field("YOUNG_TREES", "LEAN"),
          new Field("YOUNG_TREES", "TWIST"),
          new Field("YOUNG_TREES", "BARE"),
          new Field("YOUNG_TREES", "TRUNK"),
          new Field("YOUNG_TREES", "BRANCHES"),
          new Field("YOUNG_TREES", "RISE"),
          new Field("YOUNG_TREES", "CLUMPS"),
          new Field("YOUNG_TREES", "RAGGED"),
          new Field("YOUNG_TREES", "WIDEST"),
          new Field("YOUNG_TREES", "ROUND"),
          new Field("YOUNG_TREES", "FLAT"),
          new Field("YOUNG_TREES", "DRAPE"),
          new Field("YOUNG_TREES", "STRANDS"),
          new Field("YOUNG_TREES", "ROOTS"),
          new Field("WINTER_TREES", "LEAN"),
          new Field("WINTER_TREES", "TWIST"),
          new Field("WINTER_TREES", "BARE"),
          new Field("WINTER_TREES", "TRUNK"),
          new Field("WINTER_TREES", "BRANCHES"),
          new Field("WINTER_TREES", "RISE"),
          new Field("WINTER_TREES", "CLUMPS"),
          new Field("WINTER_TREES", "RAGGED"),
          new Field("WINTER_TREES", "WIDEST"),
          new Field("WINTER_TREES", "ROUND"),
          new Field("WINTER_TREES", "FLAT"),
          new Field("WINTER_TREES", "DRAPE"),
          new Field("WINTER_TREES", "STRANDS"),
          new Field("WINTER_TREES", "LAYERS"),
          new Field("WINTER_TREES", "SNOW"),
          new Field("WINTER_TREES", "ROOTS"),
          new Field("SPRING_TREES", "LEAN"),
          new Field("SPRING_TREES", "TWIST"),
          new Field("SPRING_TREES", "BARE"),
          new Field("SPRING_TREES", "TRUNK"),
          new Field("SPRING_TREES", "BRANCHES"),
          new Field("SPRING_TREES", "RISE"),
          new Field("SPRING_TREES", "CLUMPS"),
          new Field("SPRING_TREES", "RAGGED"),
          new Field("SPRING_TREES", "WIDEST"),
          new Field("SPRING_TREES", "ROUND"),
          new Field("SPRING_TREES", "FLAT"),
          new Field("SPRING_TREES", "DRAPE"),
          new Field("SPRING_TREES", "STRANDS"),
          new Field("SPRING_TREES", "LAYERS"),
          new Field("SPRING_TREES", "SNOW"),
          new Field("SPRING_TREES", "ROOTS"),
          new Field("SUMMER_TREES", "LEAN"),
          new Field("SUMMER_TREES", "TWIST"),
          new Field("SUMMER_TREES", "BARE"),
          new Field("SUMMER_TREES", "TRUNK"),
          new Field("SUMMER_TREES", "BRANCHES"),
          new Field("SUMMER_TREES", "RISE"),
          new Field("SUMMER_TREES", "CLUMPS"),
          new Field("SUMMER_TREES", "RAGGED"),
          new Field("SUMMER_TREES", "WIDEST"),
          new Field("SUMMER_TREES", "ROUND"),
          new Field("SUMMER_TREES", "FLAT"),
          new Field("SUMMER_TREES", "DRAPE"),
          new Field("SUMMER_TREES", "STRANDS"),
          new Field("SUMMER_TREES", "LAYERS"),
          new Field("SUMMER_TREES", "SNOW"),
          new Field("SUMMER_TREES", "ROOTS"),
          new Field("FALL_TREES", "LEAN"),
          new Field("FALL_TREES", "TWIST"),
          new Field("FALL_TREES", "BARE"),
          new Field("FALL_TREES", "TRUNK"),
          new Field("FALL_TREES", "BRANCHES"),
          new Field("FALL_TREES", "RISE"),
          new Field("FALL_TREES", "CLUMPS"),
          new Field("FALL_TREES", "RAGGED"),
          new Field("FALL_TREES", "WIDEST"),
          new Field("FALL_TREES", "ROUND"),
          new Field("FALL_TREES", "FLAT"),
          new Field("FALL_TREES", "DRAPE"),
          new Field("FALL_TREES", "STRANDS"),
          new Field("FALL_TREES", "LAYERS"),
          new Field("FALL_TREES", "SNOW"),
          new Field("FALL_TREES", "ROOTS"),
          new Field("FIREFLIES", "ENABLED"),
          new Field("FIREFLIES", "SCALE_MIN"),
          new Field("FIREFLIES", "SCALE_MAX"),
          new Field("FIREFLIES", "ORBIT_SPEED"),
          new Field("FIREFLIES", "BOB_AMPLITUDE"),
          new Field("FIREFLIES", "BOB_SPEED"),
          new Field("FIREFLIES", "EMISSION_STRENGTH"),
          new Field("FIREFLIES", "PULSE_AMPLITUDE"),
          new Field("FIREFLIES", "PULSE_SPEED"),
          new Field("FIREFLIES", "FLICKER_AMOUNT"),
          new Field("ALLAYS", "STAYS"),
          new Field("ALLAYS", "TRAVEL"),
          new Field("ALLAYS", "ARCH"),
          new Field("ALLAYS", "COMES"),
          new Field("ALLAYS", "MOVES"),
          new Field("ALLAYS", "AMONG"),
          new Field("ALLAYS", "BEHIND"),
          new Field("ALLAYS", "BURST"),
          new Field("ALLAYS", "BURST_LASTS"),
          new Field("ALLAYS", "LEFT"),
          new Field("ALLAYS", "LEFT_AWAY"),
          new Field("ALLAYS", "LEFT_SIZE"),
          new Field("ALLAYS", "LEFT_STAY"),
          new Field("ALLAYS", "LOWEST"),
          new Field("ALLAYS", "HIGHEST"),
          new Field("ALLAYS", "NEAREST"),
          new Field("ALLAYS", "FARTHEST"),
          new Field("ALLAYS", "LEAST"),
          new Field("ALLAYS", "SEEN"),
          new Field("ALLAYS", "SEEN_ABOVE"),
          new Field("ALLAYS", "TRAIL_LASTS"),
          new Field("ALLAYS", "TRAIL_SMALL_LASTS"),
          new Field("ALLAYS", "TRAIL_LIT"),
          new Field("ALLAYS", "SPARKLES"),
          new Field("ALLAYS", "SPARKLES_SMALL"),
          new Field("ALLAYS", "SPARKLE_SIZE"),
          new Field("ALLAYS", "SPARKLE_SMALL"),
          new Field("ALLAYS", "LINGER"),
          new Field("ALLAYS", "LINGER_SMALL"),
          new Field("ALLAYS", "SHAPES"),
          new Field("ALLAYS", "TRAIL_LIGHT"),
          new Field("ALLAYS", "SPARKLE_WHITE"),
          new Field("ALLAYS", "SPARKLE_COLORS"),
          new Field("ALLAYS", "SPARKLE_DRIFT"),
          new Field("ALLAYS", "FAR"),
          new Field("ALLAYS", "MOST"),
          new Field("PLAZA", "WIDTH"),
          new Field("PLAZA", "DEPTH"));

  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

  /** One setting. The web app says what its own are called, what they do and how far they go. */
  public record Field(String group, String key) {
    private JsonObject about() {
      return SettingsLoader.about(group, key);
    }

    /** Its own name, unless that only makes sense under the web app's heading. */
    public String title() {
      String label = about().get("label").getAsString();
      boolean clear = label.contains(" ") && FIELDS.stream().noneMatch(f -> isNamesake(f, label));
      if (clear) return label;
      // One word, like ENABLED, needs its heading too.
      return key.contains("_") ? words(key) : words(group + "_" + key);
    }

    private boolean isNamesake(Field other, String label) {
      return !other.equals(this) && other.about().get("label").getAsString().equals(label);
    }

    public String groupTitle() {
      return words(group);
    }

    /** What it does. The web app only leaves that out where the name says it. */
    public String tip() {
      if (!about().has("tip")) return title() + "'s " + kind() + ".";
      return about().get("tip").getAsString().replaceAll(BLOOM, "");
    }

    /** What there is to choose from, for one that isn't a number or a color. */
    public List<String> options() {
      return about().getAsJsonArray("options").asList().stream()
          .map(o -> o.getAsJsonObject().get("value").getAsString())
          .toList();
    }

    public String kind() {
      return about().get("kind").getAsString();
    }

    public double step() {
      return about().has("step") ? about().get("step").getAsDouble() : 1;
    }

    /** Where it starts. */
    JsonElement start() {
      return about().get("default");
    }

    private static String words(String key) {
      String s = key.toLowerCase(Locale.ROOT).replace('_', ' ');
      return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
  }

  private final Deque<JsonObject> before = new ArrayDeque<>();
  private final Deque<JsonObject> after = new ArrayDeque<>();
  private JsonObject changes;

  private WorldSettings(JsonObject changes) {
    this.changes = changes;
  }

  /** What the mod comes with. */
  public static WorldSettings shipped() {
    return new WorldSettings(SettingsLoader.minecraft());
  }

  public static WorldSettings read(String json) {
    return new WorldSettings(JsonParser.parseString(json).getAsJsonObject());
  }

  public String write() {
    return GSON.toJson(changes) + "\n";
  }

  /** Makes everything that reads the settings from now on use these. */
  public void use() {
    SettingsLoader.use(changes);
  }

  public static List<Field> fields() {
    return FIELDS;
  }

  public JsonElement value(Field f) {
    JsonObject group = changes.getAsJsonObject(f.group);
    return group != null && group.has(f.key) ? group.get(f.key) : f.start();
  }

  public boolean isChanged(Field f) {
    return !value(f).equals(f.start());
  }

  public void reset(Field f) {
    set(f, f.start());
  }

  public void set(Field f, boolean on) {
    set(f, new JsonPrimitive(on));
  }

  public void set(Field f, double value) {
    JsonObject about = f.about();
    double least = about.get("min").getAsDouble();
    double most = about.get("max").getAsDouble();
    if (!(value >= least && value <= most))
      throw new IllegalArgumentException("it goes from " + number(least) + " to " + number(most));
    set(f, number(value));
  }

  /** A color, as the web app writes them: a # and six digits. */
  public void set(Field f, String color) {
    if (!color.matches("#[0-9a-fA-F]{6}"))
      throw new IllegalArgumentException("a color looks like #0f0821");
    set(f, new JsonPrimitive(color));
  }

  public void choose(Field f, String option) {
    if (!f.options().contains(option))
      throw new IllegalArgumentException("it can be " + String.join(", ", f.options()));
    set(f, new JsonPrimitive(option));
  }

  /** A block, by the name Minecraft has for it. */
  public void setBlock(Field f, String block) {
    if (block.contains(" "))
      throw new IllegalArgumentException("only a building has a wall color of its own");
    set(f, new JsonPrimitive(block));
  }

  /** How wide a street is once its folder holds enough, for one of the steps. */
  public void setWidth(Field f, int tier, double width) {
    if (!(width >= 1)) throw new IllegalArgumentException("a street has to have a width");
    JsonArray tiers = value(f).getAsJsonArray().deepCopy();
    tiers.get(tier).getAsJsonObject().add("width", number(width));
    set(f, tiers);
  }

  /** How many items a folder needs for one of the widths, between the steps beside it. */
  public void setStart(Field f, int tier, double items) {
    JsonArray tiers = value(f).getAsJsonArray().deepCopy();
    double least = tier == 0 ? 0 : start(tiers, tier - 1) + 1;
    double most =
        tier == 0 ? 0 : tier + 1 < tiers.size() ? start(tiers, tier + 1) - 1 : Integer.MAX_VALUE;
    if (!(items >= least && items <= most))
      throw new IllegalArgumentException("each width has to start above the one before it");
    tiers.get(tier).getAsJsonObject().addProperty("min_descendants", (int) items);
    set(f, tiers);
  }

  private static double start(JsonArray tiers, int tier) {
    return tiers.get(tier).getAsJsonObject().get("min_descendants").getAsDouble();
  }

  private void set(Field f, JsonElement value) {
    if (value.equals(value(f))) return;
    JsonObject next = changes.deepCopy();
    if (!next.has(f.group)) next.add(f.group, new JsonObject());
    JsonObject group = next.getAsJsonObject(f.group);
    if (value.equals(f.start())) group.remove(f.key);
    else group.add(f.key, value);
    if (group.isEmpty()) next.remove(f.group);
    LayoutSettings sizes = SettingsLoader.worldLayout(SettingsLoader.withChanges(next));
    if (sizes.minFloors() > sizes.maxFloors() || sizes.minWidth() > sizes.maxWidth())
      throw new IllegalArgumentException("the smallest can't be over the largest");
    before.push(changes);
    after.clear();
    changes = next;
  }

  public boolean canUndo() {
    return !before.isEmpty();
  }

  public boolean canRedo() {
    return !after.isEmpty();
  }

  public void undo() {
    step(before, after);
  }

  public void redo() {
    step(after, before);
  }

  private void step(Deque<JsonObject> from, Deque<JsonObject> to) {
    if (from.isEmpty()) return;
    to.push(changes);
    changes = from.pop();
  }

  /** Whole numbers without a point, as the web app's file has them. */
  private static JsonPrimitive number(double n) {
    return n == Math.rint(n)
        ? new JsonPrimitive((long) n)
        : new JsonPrimitive(
            new BigDecimal(n).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros());
  }
}
