package io.codecity.core.city;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.codecity.core.scan.FileNode;
import io.codecity.core.settings.PaletteSettings;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Which of CodeCity's icons a file gets, as in the web app, and where on the sheet each one is. */
public final class FileIcons {
  private static final JsonObject TABLE = load();
  private static final Map<String, String> BY_NAME = icons("names");
  private static final Map<String, String> BY_EXTENSION = icons("extensions");
  private static final String FILE = TABLE.get("file").getAsString();
  private static final String DATA = TABLE.get("data").getAsString();
  /** The one for a folder. */
  public static final String FOLDER = TABLE.get("folder").getAsString();
  /** The one for the repo itself: the gem at the start of its city. */
  public static final String GEM = TABLE.get("repo").getAsString();
  private static final Map<String, Spot> SHEET = sheet();
  /** The dark badge that goes behind every icon. */
  public static final Spot BADGE = slot(names().size());

  /** A part of the sheet, each side from 0 to 1. */
  public record Spot(float left, float top, float right, float bottom) {}

  private FileIcons() {}

  /** The icon's name. A port of getFileIconName in fileIcons.ts. */
  public static String of(FileNode f) {
    String named = BY_NAME.get(f.name().toLowerCase(Locale.ROOT));
    if (named != null) return named;
    String typed = BY_EXTENSION.get(f.extension().toLowerCase(Locale.ROOT));
    if (typed != null) return typed;
    return f.isData() ? DATA : FILE;
  }

  public static List<String> all() {
    return List.copyOf(SHEET.keySet());
  }

  /** Where an icon is. One this version doesn't know, from a newer server, is a plain file. */
  public static Spot spot(String icon) {
    return SHEET.getOrDefault(icon, SHEET.get(FILE));
  }

  /** An icon some file of this color has, a different one for each number until they run out. */
  public static String example(String color, PaletteSettings palette, long number) {
    List<String> found =
        BY_EXTENSION.entrySet().stream()
            .filter(e -> BuildingColors.color(e.getKey(), palette).equals(color))
            .map(Map.Entry::getValue)
            .distinct()
            .sorted()
            .toList();
    return found.isEmpty() ? FILE : found.get((int) Math.floorMod(number, (long) found.size()));
  }

  private static Map<String, String> icons(String table) {
    Map<String, String> out = new HashMap<>();
    TABLE
        .getAsJsonObject(table)
        .entrySet()
        .forEach(e -> out.put(e.getKey(), e.getValue().getAsString()));
    return Map.copyOf(out);
  }

  private static Map<String, Spot> sheet() {
    List<String> names = names();
    Map<String, Spot> out = new HashMap<>();
    for (int i = 0; i < names.size(); i++) out.put(names.get(i), slot(i));
    return Map.copyOf(out);
  }

  private static List<String> names() {
    List<String> names = new ArrayList<>();
    TABLE.getAsJsonArray("sheet").forEach(e -> names.add(e.getAsString()));
    return names;
  }

  private static Spot slot(int i) {
    int across = TABLE.get("across").getAsInt();
    float w = 1f / across;
    float h = 1f / TABLE.get("down").getAsInt();
    int column = i % across;
    int row = i / across;
    return new Spot(column * w, row * h, (column + 1) * w, (row + 1) * h);
  }

  private static JsonObject load() {
    try (InputStream in = FileIcons.class.getResourceAsStream("/codecity/file-icons.json")) {
      if (in == null) throw new IllegalStateException("file-icons.json is missing");
      return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
          .getAsJsonObject();
    } catch (IOException e) {
      throw new IllegalStateException("file-icons.json can't be read", e);
    }
  }
}
