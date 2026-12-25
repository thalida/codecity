package io.codecity.core.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the defaults that `just mc-export` copies out of the web app, and the Minecraft color of each
 * file type.
 */
public final class SettingsLoader {
  // Built in, never offered in the menu: whole buildings need wider plots than the web app's boxes,
  // and look right at fewer floors.
  private static final Map<String, Number> WORLD_DIMENSIONS =
      Map.of("MIN_WIDTH", 112, "MAX_WIDTH", 192, "MIN_FLOORS", 1, "MAX_FLOORS", 32);

  private SettingsLoader() {}

  public static LayoutSettings layoutDefaults() {
    return layout(defaults());
  }

  /** What cities are laid out with: the web app's defaults, plus the sizes the mod fixes. */
  public static LayoutSettings worldLayout() {
    JsonObject all = defaults();
    JsonObject dims = all.getAsJsonObject("BUILDING_DIMENSIONS");
    WORLD_DIMENSIONS.forEach((key, size) -> dims.getAsJsonObject(key).addProperty("default", size));
    return layout(all);
  }

  public static PaletteSettings paletteDefaults() {
    return palette(defaults());
  }

  public static FacadeSettings facadeDefaults() {
    return facade(defaults());
  }

  static JsonObject defaults() {
    return read("settings-defaults.json");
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

  static LayoutSettings layout(JsonObject all) {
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
        number(all, dims, "FULL_WIDTH_KB"),
        number(all, dims, "DISTANCE_FROM_ROAD"),
        number(all, dims, "DATA_HEIGHT_RATIO"),
        number(all, streets, "BUILDING_GAP"),
        number(all, streets, "STREET_GAP"),
        number(all, streets, "ROOT_END_PAD"),
        number(all, streets, "PARENT_JOIN_PAD"),
        number(all, "GEM_SIZING", "RADIUS_AS_STREET_FRAC"),
        number(all, "GEM_SIZING", "MIN_RADIUS"),
        List.copyOf(tiers));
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
        number(all, "BUILDINGS", "HALF_LIFE_DAYS"),
        Map.copyOf(hues),
        Map.copyOf(colors),
        number(all, "FOOTPRINT", "HALO_WIDTH"));
  }

  static FacadeSettings facade(JsonObject all) {
    String store = "BUILDINGS";
    boolean grime = value(all, store, "GRIME_ENABLED").getAsBoolean();
    var coverage = value(all, store, "GRIME_COVERAGE").getAsJsonArray();
    return new FacadeSettings(
        value(all, store, "WINDOW_COLS_MAX").getAsInt(),
        number(all, store, "WIDTH_PER_WINDOW_COL"),
        number(all, store, "GAP_BASE_THRESHOLD"),
        number(all, store, "GAP_AGE_BONUS"),
        number(all, store, "LIT_FRESHNESS_EXPONENT"),
        grime ? coverage.get(0).getAsDouble() : 0,
        grime ? coverage.get(1).getAsDouble() : 0);
  }

  private static double number(JsonObject all, String store, String key) {
    return value(all, store, key).getAsDouble();
  }

  private static JsonElement value(JsonObject all, String store, String key) {
    JsonObject fields = all.getAsJsonObject(store);
    if (fields == null || !fields.has(key)) {
      throw new IllegalStateException("No setting " + store + "." + key);
    }
    return fields.getAsJsonObject(key).get("default");
  }
}
