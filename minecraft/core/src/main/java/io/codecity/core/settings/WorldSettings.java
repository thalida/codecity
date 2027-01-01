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
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The file with every setting of the mod, while it's being changed. Its "values" are what each one
 * is, and its "editor" is the few there are to choose from, with what follows each of them.
 */
public final class WorldSettings {
  private static final Gson GSON =
      new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

  /** Where a value is. */
  public record Field(String group, String key) {
    static Field of(String name) {
      int dot = name.indexOf('.');
      return new Field(name.substring(0, dot), name.substring(dot + 1));
    }
  }

  /**
   * One value someone can choose.
   *
   * @param row what it belongs to in a table, or empty
   * @param about how far it goes and what there is to choose from
   */
  public record Part(String row, String title, Field field, JsonObject about) {
    public double step() {
      return about.has("step") ? about.get("step").getAsDouble() : 1;
    }

    /** What there is to choose from, for one that isn't a number, a color or a block. */
    public List<String> options() {
      return options(about);
    }

    private static List<String> options(JsonObject about) {
      return about.getAsJsonArray("options").asList().stream().map(JsonElement::getAsString).toList();
    }

    /** What it is set with. */
    public String kind(JsonElement value) {
      if (value.isJsonArray()) return "tierWidths";
      if (value.getAsJsonPrimitive().isBoolean()) return "toggle";
      if (value.getAsJsonPrimitive().isNumber()) return "number";
      if (value.getAsString().startsWith("#")) return "color";
      return about.has("options") ? "select" : "block";
    }
  }

  /**
   * One setting in the editor: a single value, or a table or list of them.
   *
   * @param follow what moves along with it, and how much of it each one is
   */
  public record Setting(
      String heading, String title, String tip, List<Part> parts, Map<Field, Double> follow) {}

  private static final WorldSettings SHIPPED = shipped();

  private final Deque<JsonObject> before = new ArrayDeque<>();
  private final Deque<JsonObject> after = new ArrayDeque<>();
  private final List<Setting> settings;
  private JsonObject file;
  /** The same with everything that isn't in the file itself. */
  private JsonObject all;

  private WorldSettings(JsonObject file) {
    settings = settings(file);
    now(file);
  }

  private void now(JsonObject file) {
    this.file = file;
    all = SettingsLoader.everything(file);
  }

  /** What the mod comes with. */
  public static WorldSettings shipped() {
    return new WorldSettings(SettingsLoader.shipped());
  }

  public static WorldSettings read(String json) {
    return new WorldSettings(JsonParser.parseString(json).getAsJsonObject());
  }

  public String write() {
    return GSON.toJson(file) + "\n";
  }

  /** Makes everything that reads the settings from now on use these. */
  public void use() {
    SettingsLoader.use(file);
  }

  /** What there is to choose, in the order of the file. */
  public List<Setting> settings() {
    return settings;
  }

  static List<Setting> settings(JsonObject file) {
    List<Setting> all = new ArrayList<>();
    for (var heading : file.getAsJsonObject("editor").entrySet())
      for (JsonElement e : heading.getValue().getAsJsonArray()) {
        JsonObject s = e.getAsJsonObject();
        String title = s.get("title").getAsString();
        Map<Field, Double> follow = new LinkedHashMap<>();
        if (s.has("with"))
          s.getAsJsonObject("with").entrySet()
              .forEach(f -> follow.put(Field.of(f.getKey()), f.getValue().getAsDouble()));
        all.add(
            new Setting(
                heading.getKey(), title, s.get("tip").getAsString(),
                parts(title, s, file.getAsJsonObject("values")), follow));
      }
    return List.copyOf(all);
  }

  private static List<Part> parts(String title, JsonObject s, JsonObject values) {
    if (s.has("of")) return List.of(new Part("", title, Field.of(s.get("of").getAsString()), s));
    List<Part> parts = new ArrayList<>();
    if (s.has("holds"))
      for (var part : s.getAsJsonObject("holds").entrySet()) {
        boolean plain = part.getValue().isJsonPrimitive();
        JsonObject about = plain ? s : part.getValue().getAsJsonObject();
        JsonElement of = plain ? part.getValue() : about.get("of");
        parts.add(new Part("", part.getKey(), Field.of(of.getAsString()), about));
      }
    else
      for (var row : s.getAsJsonObject("rows").entrySet())
        for (var column : s.getAsJsonObject("each").entrySet()) {
          JsonObject about = column.getValue().getAsJsonObject();
          Field field = new Field(row.getValue().getAsString(), column.getKey());
          // A row can leave some out, as a young tree has no snow.
          if (!values.getAsJsonObject(field.group).has(field.key)) continue;
          parts.add(new Part(row.getKey(), about.get("title").getAsString(), field, about));
        }
    return List.copyOf(parts);
  }

  public JsonElement value(Field f) {
    JsonObject group = file.getAsJsonObject("values").getAsJsonObject(f.group);
    return group != null && group.has(f.key)
        ? group.get(f.key)
        : SettingsLoader.value(all, f.group, f.key);
  }

  public boolean isChanged(Setting s) {
    return s.parts.stream().anyMatch(p -> isChanged(p.field));
  }

  public boolean isChanged(Field f) {
    return !value(f).equals(SHIPPED.value(f));
  }

  public void reset(Field f) {
    set(f, SHIPPED.value(f));
  }

  public void set(Field f, boolean on) {
    set(f, new JsonPrimitive(on));
  }

  public void set(Field f, double value) {
    if (Double.isNaN(value)) throw new IllegalArgumentException("that needs a number");
    about(f)
        .ifPresent(
            about -> {
              double least = about.get("min").getAsDouble();
              double most = about.get("max").getAsDouble();
              if (value < least || value > most)
                throw new IllegalArgumentException(
                    "it goes from " + number(least) + " to " + number(most));
            });
    set(f, number(value));
  }

  /** What the editor says about a value, if it is one to choose there. */
  private Optional<JsonObject> about(Field f) {
    return settings.stream()
        .flatMap(s -> s.parts.stream())
        .filter(p -> p.field.equals(f))
        .map(Part::about)
        .findFirst();
  }

  /** A color, as the web app writes them: a # and six digits. */
  public void set(Field f, String color) {
    if (!color.matches("#[0-9a-fA-F]{6}"))
      throw new IllegalArgumentException("a color looks like #0f0821");
    set(f, new JsonPrimitive(color));
  }

  public void choose(Field f, String option) {
    List<String> options = Part.options(about(f).orElseThrow());
    if (!options.contains(option))
      throw new IllegalArgumentException("it can be " + String.join(", ", options));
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
    JsonObject next = file.deepCopy();
    JsonObject values = next.getAsJsonObject("values");
    if (!values.has(f.group)) values.add(f.group, new JsonObject());
    values.getAsJsonObject(f.group).add(f.key, value);
    LayoutSettings sizes = SettingsLoader.worldLayout(SettingsLoader.everything(next));
    if (sizes.minFloors() > sizes.maxFloors() || sizes.minWidth() > sizes.maxWidth())
      throw new IllegalArgumentException("the smallest can't be over the largest");
    before.push(file);
    after.clear();
    now(next);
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
    to.push(file);
    now(from.pop());
  }

  /** Whole numbers without a point, as the web app's file has them. */
  private static JsonPrimitive number(double n) {
    return n == Math.rint(n)
        ? new JsonPrimitive((long) n)
        : new JsonPrimitive(
            new BigDecimal(n).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros());
  }
}
