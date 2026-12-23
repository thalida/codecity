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

/** Reads the defaults that `just mc-export` copies out of the web app. */
public final class SettingsLoader {
  private SettingsLoader() {}

  public static LayoutSettings layoutDefaults() {
    return layout(defaults());
  }

  public static PaletteSettings paletteDefaults() {
    return palette(defaults());
  }

  static JsonObject defaults() {
    try (InputStream in =
        SettingsLoader.class.getResourceAsStream("/codecity/settings-defaults.json")) {
      if (in == null) throw new IllegalStateException("settings-defaults.json is missing");
      return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
          .getAsJsonObject();
    } catch (IOException e) {
      throw new IllegalStateException("settings-defaults.json can't be read", e);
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
    return new PaletteSettings(
        number(all, "BUILDINGS", "HALF_LIFE_DAYS"),
        Map.copyOf(hues),
        number(all, "FOOTPRINT", "HALO_WIDTH"));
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
