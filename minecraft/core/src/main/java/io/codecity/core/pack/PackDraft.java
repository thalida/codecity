package io.codecity.core.pack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.codecity.core.city.BuildingColors;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * A pack being changed in the editor. It keeps the pack's own JSON, so anything the editor doesn't
 * show survives being opened and saved.
 */
public final class PackDraft {
  /** What a block goes through as it wears, in order. */
  public enum Stage {
    NEW,
    WORN,
    /** What it is once something grew over it. How much of it is, the mod says. */
    GROWN,
    /** What is left where it was. */
    GONE;

    private final String key = name().toLowerCase(Locale.ROOT);
  }

  /** The colors a file type can have. CodeCity picks them by hue, so there's no gray or brown. */
  public static final List<String> FILE_COLORS = BuildingColors.families();

  private static final String FREQUENCY = "often";
  private static final String PART = "part";
  private static final String ERA = "era";
  private static final String PATCH = "patch";
  private static final String LEAST_PATCH = "a patch is at least 1 block";
  private static final String ALL = "all";

  private static final String BESIDE = "beside";
  private static final String NIGHT = "night";
  private static final String ICON = "icon";
  private static final String COLOR = "color";
  private static final String AIR = "air";
  private static final String LOUD = "loud";
  private static final String MUSIC = "music";
  private static final String LIGHT = "light";
  private static final String TOUCH = "touch";
  private static final String ARRIVAL = "arrival";
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

  /** The kinds of rows in a palette. All but the labels have one for each file color. */
  public enum Rows {
    LABELS("blocks"),
    WALLS("walls"),
    WINDOWS("windows"),
    LIGHTS("lights");

    private final String key;

    Rows(String key) {
      this.key = key;
    }
  }

  /** One of the blocks a label can turn into, and how often it does. */
  public record Choice(String block, int percent) {}

  /** A part of an era, both ends included. */
  public record Part(int from, int to) {
    /** The whole era. */
    public static final Part ALL = new Part(0, 100);

    /** From 1 in its middle to 0 at its ends. Where the era itself ends, there is no end to it. */
    private double share(double at) {
      double middle = from == 0 ? to == 100 ? at : 0 : to == 100 ? 100 : (from + to) / 2.0;
      double wide = Math.max(middle - from, to - middle);
      return wide == 0 ? at == middle ? 1 : 0 : Math.max(0, 1 - Math.abs(at - middle) / wide);
    }
  }

  private JsonObject pack;

  private PackDraft(JsonObject pack) {
    this.pack = pack;
  }

  public static PackDraft create(String name) {
    JsonObject pack = new JsonObject();
    pack.addProperty("name", name);
    return new PackDraft(pack);
  }

  public static PackDraft read(String json) {
    return new PackDraft(JsonParser.parseString(json).getAsJsonObject());
  }

  public String write() {
    return GSON.toJson(pack);
  }

  public String name() {
    return pack.get("name").getAsString();
  }

  public void rename(String name) {
    if (name.isBlank()) throw new IllegalArgumentException("a name can't be empty");
    change(next -> next.addProperty("name", name.strip()));
  }

  public List<String> labels() {
    List<String> labels = new ArrayList<>();
    if (pack.has("labels")) pack.getAsJsonArray("labels").forEach(e -> labels.add(e.getAsString()));
    return List.copyOf(labels);
  }

  public void addLabel(String label) {
    change(
        next -> {
          requireNew(labels(), label);
          List<String> labels = new ArrayList<>(labels());
          labels.add(label);
          setLabels(next, labels);
        });
  }

  public void renameLabel(String from, String to) {
    change(
        next -> {
          requireKnown(labels(), from);
          requireNew(labels(), to);
          List<String> labels = new ArrayList<>(labels());
          labels.replaceAll(label -> label.equals(from) ? to : label);
          setLabels(next, labels);
          for (String palette : palettes()) rename(rowsOf(next, palette, Rows.LABELS), from, to);
        });
  }

  public void removeLabel(String label) {
    change(
        next -> {
          requireKnown(labels(), label);
          setLabels(next, labels().stream().filter(l -> !l.equals(label)).toList());
          for (String palette : palettes()) rowsOf(next, palette, Rows.LABELS).remove(label);
        });
  }

  /** Lets another label take over: palettes without a row for it hand it the old one's row. */
  public void replaceLabel(String from, String to) {
    change(
        next -> {
          requireKnown(labels(), from);
          requireKnown(labels(), to);
          setLabels(next, labels().stream().filter(l -> !l.equals(from)).toList());
          for (String palette : palettes()) {
            JsonObject rows = rowsOf(next, palette, Rows.LABELS);
            if (rows.has(to)) rows.remove(from);
            else rename(rows, from, to);
          }
        });
  }

  public List<String> palettes() {
    return List.copyOf(existing(pack, "palettes").keySet());
  }

  public void addPalette(String name) {
    change(
        next -> {
          requireNew(palettes(), name);
          child(next, "palettes").add(name, new JsonObject());
        });
  }

  public void renamePalette(String from, String to) {
    change(
        next -> {
          requireKnown(palettes(), from);
          requireNew(palettes(), to);
          rename(child(next, "palettes"), from, to);
        });
  }

  public void copyPalette(String name, String copy) {
    change(
        next -> {
          requireKnown(palettes(), name);
          requireNew(palettes(), copy);
          JsonObject palettes = child(next, "palettes");
          palettes.add(copy, palettes.get(name).deepCopy());
        });
  }

  public void removePalette(String name) {
    change(
        next -> {
          requireKnown(palettes(), name);
          child(next, "palettes").remove(name);
        });
  }

  /** How often this palette is picked, compared with the others; 0 is never. */
  public int frequency(String palette) {
    JsonObject p = palette(palette);
    return p.has(FREQUENCY) ? p.get(FREQUENCY).getAsInt() : 1;
  }

  public void setFrequency(String palette, int frequency) {
    change(
        next -> {
          if (frequency < 0) throw new IllegalArgumentException("a frequency can't be below 0");
          requireKnown(palettes(), palette);
          child(next, "palettes").getAsJsonObject(palette).addProperty(FREQUENCY, frequency);
        });
  }

  /**
   * The part of the era this palette is for, from 0 (files about to leave it) to 100 (files that just got there). Two
   * styles meet when the last palettes of one share materials with the first of the next.
   */
  public Part part(String palette) {
    JsonObject p = palette(palette);
    if (!p.has(PART)) return Part.ALL;
    JsonObject part = p.getAsJsonObject(PART);
    return new Part(part.get("from").getAsInt(), part.get("to").getAsInt());
  }

  public void setPart(String palette, int from, int to) {
    change(
        next -> {
          requireKnown(palettes(), palette);
          child(next, "palettes").getAsJsonObject(palette).add(PART, range(from, to));
        });
  }

  /**
   * How often each palette comes up for one part of the era. Each does the most in the middle of its
   * own part, and less and less towards an end where others take over. If none is for it, all are.
   *
   * @param part from 0, just got there, to 1. A pack counts the percent that are left
   */
  public Map<String, Double> chances(double part) {
    Map<String, Double> out = new LinkedHashMap<>();
    Map<String, Double> all = new LinkedHashMap<>();
    for (String p : palettes()) {
      double often = frequency(p);
      double here = often * part(p).share(100 * (1 - part));
      if (here > 0) out.put(p, here);
      if (often > 0) all.put(p, often);
    }
    return out.isEmpty() ? all : out;
  }

  /** How much of the whole era gets this palette, from 0 to 1. */
  public double share(String palette) {
    int steps = 100;
    double out = 0;
    for (int i = 0; i < steps; i++) {
      Map<String, Double> here = chances((i + 0.5) / steps);
      double all = here.values().stream().mapToDouble(d -> d).sum();
      if (all > 0) out += here.getOrDefault(palette, 0.0) / all;
    }
    return out / steps;
  }

  /** About how many blocks across change together; 1 is every block on its own. */
  public int patch(String palette) {
    JsonObject p = palette(palette);
    return p.has(PATCH) ? p.get(PATCH).getAsInt() : 1;
  }

  public void setPatch(String palette, int blocks) {
    change(
        next -> {
          if (blocks < 1) throw new IllegalArgumentException(LEAST_PATCH);
          requireKnown(palettes(), palette);
          child(next, "palettes").getAsJsonObject(palette).addProperty(PATCH, blocks);
        });
  }

  /** The patch size of one label's own, or nothing if it goes by its palette's. */
  public Optional<Integer> patch(String palette, String label) {
    JsonObject rows = shownRows(palette, Rows.LABELS);
    if (!rows.has(label) || !rows.getAsJsonObject(label).has(PATCH)) return Optional.empty();
    return Optional.of(rows.getAsJsonObject(label).get(PATCH).getAsInt());
  }

  /** Whether all of a row is gone from a ruin, as with lights, and not only as much as falls. */
  public boolean all(String palette, Rows kind, String row) {
    JsonObject own = shownRows(palette, kind).getAsJsonObject(row);
    return own != null && own.has(ALL) && own.get(ALL).getAsBoolean();
  }

  public void setAll(String palette, Rows kind, String row, boolean all) {
    change(
        next -> {
          requireKnown(rows(palette, kind), row);
          JsonObject own = child(rowsOf(next, palette, kind), row);
          own.remove(ALL);
          if (all) own.addProperty(ALL, true);
        });
  }

  public void setPatch(String palette, String label, Optional<Integer> blocks) {
    change(
        next -> {
          if (blocks.orElse(1) < 1) throw new IllegalArgumentException(LEAST_PATCH);
          requireKnown(rows(palette, Rows.LABELS), label);
          JsonObject row = child(rowsOf(next, palette, Rows.LABELS), label);
          row.remove(PATCH);
          blocks.ifPresent(n -> row.addProperty(PATCH, n));
        });
  }

  public List<String> rows(String palette, Rows rows) {
    if (rows != Rows.LABELS) return FILE_COLORS;
    return List.copyOf(shownRows(palette, rows).keySet());
  }

  /** The labels this palette has no row for yet. */
  public List<String> unusedLabels(String palette) {
    List<String> used = rows(palette, Rows.LABELS);
    return labels().stream().filter(label -> !used.contains(label)).toList();
  }

  public void addRow(String palette, String label) {
    change(
        next -> {
          requireKnown(unusedLabels(palette), label);
          rowsOf(next, palette, Rows.LABELS).add(label, new JsonObject());
        });
  }

  /** Gives a row another label. Its blocks stay. */
  public void switchRow(String palette, String from, String to) {
    change(
        next -> {
          requireKnown(rows(palette, Rows.LABELS), from);
          requireKnown(unusedLabels(palette), to);
          rename(rowsOf(next, palette, Rows.LABELS), from, to);
        });
  }

  public void removeRow(String palette, String label) {
    change(
        next -> {
          requireKnown(rows(palette, Rows.LABELS), label);
          rowsOf(next, palette, Rows.LABELS).remove(label);
        });
  }

  /** The blocks for one stage, or none if it stays as it was before. */
  public List<Choice> blocks(String palette, Rows rows, String row, Stage stage) {
    requireKnown(rows(palette, rows), row);
    JsonObject own = shownRows(palette, rows).getAsJsonObject(row);
    if (own == null || !own.has(stage.key)) return List.of();
    List<Choice> choices = new ArrayList<>();
    for (JsonElement e : own.getAsJsonArray(stage.key)) {
      JsonObject choice = e.getAsJsonObject();
      choices.add(new Choice(choice.get("block").getAsString(), choice.get("percent").getAsInt()));
    }
    return List.copyOf(choices);
  }

  public void setBlocks(String palette, Rows rows, String row, Stage stage, List<Choice> choices) {
    change(
        next -> {
          requireKnown(rows(palette, rows), row);
          JsonObject own = child(rowsOf(next, palette, rows), row);
          own.remove(stage.key);
          if (choices.isEmpty()) return;
          JsonArray blocks = new JsonArray();
          for (Choice c : choices) {
            JsonObject choice = new JsonObject();
            choice.addProperty("block", c.block());
            choice.addProperty("percent", c.percent());
            blocks.add(choice);
          }
          own.add(stage.key, blocks);
        });
  }

  /** Adds a block with an even share, taken from the others in proportion. */
  public static List<Choice> with(List<Choice> choices, String block) {
    List<Choice> out = new ArrayList<>(choices);
    out.add(new Choice(block, 0));
    return withPercent(out, choices.size(), 100 / out.size());
  }

  public static List<Choice> without(List<Choice> choices, int index) {
    if (choices.size() == 1) return List.of();
    List<Choice> out = new ArrayList<>(withPercent(choices, index, 0));
    out.remove(index);
    return List.copyOf(out);
  }

  /** Sets one block's percent. The others keep their proportions and fill the rest of 100. */
  public static List<Choice> withPercent(List<Choice> choices, int index, int percent) {
    if (choices.size() == 1) return List.of(new Choice(choices.getFirst().block(), 100));
    int before = 0;
    for (int i = 0; i < choices.size(); i++) if (i != index) before += choices.get(i).percent();
    int left = 100 - Math.clamp(percent, 0, 100);
    int others = choices.size() - 1;
    List<Choice> out = new ArrayList<>();
    for (int i = 0; i < choices.size(); i++) {
      Choice c = choices.get(i);
      if (i == index) {
        out.add(new Choice(c.block(), Math.clamp(percent, 0, 100)));
        continue;
      }
      // Sharing out what is left one by one makes the whole come to exactly 100.
      int share = before == 0 ? left / others : Math.round((float) left * c.percent() / before);
      left -= share;
      before -= c.percent();
      others--;
      out.add(new Choice(c.block(), share));
    }
    return List.copyOf(out);
  }

  public void copyToEveryPalette(String palette, Rows rows) {
    change(
        next -> {
          requireKnown(palettes(), palette);
          JsonObject from = rowsOf(next, palette, rows);
          for (String other : palettes()) {
            child(next, "palettes").getAsJsonObject(other).add(rows.key, from.deepCopy());
          }
        });
  }

  /** Its era's place among those of all packs, or nothing if cities don't use it yet. */
  public Optional<Integer> era() {
    return pack.has(ERA) ? Optional.of(pack.get(ERA).getAsInt()) : Optional.empty();
  }

  public void setEra(Optional<Integer> era) {
    setBlocks(ERA, era);
  }

  private static JsonObject range(int from, int to) {
    if (from < 0 || to > 100 || from > to) {
      throw new IllegalArgumentException("a part can't go from " + from + " to " + to);
    }
    JsonObject range = new JsonObject();
    range.addProperty("from", from);
    range.addProperty("to", to);
    return range;
  }

  /** The most blocks of plot a building may leave empty beside it, or any number. */
  public Optional<Integer> mostBeside() {
    return pack.has(BESIDE) ? Optional.of(pack.get(BESIDE).getAsInt()) : Optional.empty();
  }

  public void setMostBeside(Optional<Integer> blocks) {
    setBlocks(BESIDE, blocks);
  }

  /** Whether it's compared with real builds at night, for eras that are mostly shown that way. */
  public boolean atNight() {
    return pack.has(NIGHT) && pack.get(NIGHT).getAsBoolean();
  }

  public void setAtNight(boolean night) {
    change(
        next -> {
          next.remove(NIGHT);
          if (night) next.addProperty(NIGHT, true);
        });
  }

  /**
   * What cards say about whatever this pack builds.
   *
   * @param at how many eras come before it
   */
  public Badge badge(int at) {
    return new Badge(name(), said(pack, ICON), said(pack, COLOR), at);
  }

  /** @param icon the game's name for an item, or blank for none */
  public void setIcon(String icon) {
    change(
        next -> {
          next.remove(ICON);
          if (!icon.isBlank()) next.addProperty(ICON, icon.strip());
        });
  }

  /** @param color like #d0504a, or blank for none */
  public void setColor(String color) {
    change(
        next -> {
          next.remove(COLOR);
          if (!color.isBlank()) next.addProperty(COLOR, color.strip());
        });
  }

  /** What its streets do around whoever walks them. */
  public Air air() {
    List<Air.Drift> drifts = new ArrayList<>();
    if (pack.has(AIR))
      for (JsonElement e : pack.getAsJsonArray(AIR)) {
        JsonObject d = e.getAsJsonObject();
        drifts.add(
            new Air.Drift(
                d.get("particle").getAsString(), d.get("new").getAsDouble(),
                d.get("old").getAsDouble()));
      }
    List<Air.Touch> touches = new ArrayList<>();
    if (pack.has(TOUCH))
      for (JsonElement e : pack.getAsJsonArray(TOUCH)) {
        JsonObject t = e.getAsJsonObject();
        touches.add(new Air.Touch(said(t, "blocks"), said(t, "sound"), said(t, "particle"), loud(t)));
      }
    Air.Arrival arrival = Air.Arrival.NONE;
    if (pack.has(ARRIVAL)) {
      JsonObject a = pack.getAsJsonObject(ARRIVAL);
      List<Integer> notes = new ArrayList<>();
      a.getAsJsonArray("notes").forEach(n -> notes.add(n.getAsInt()));
      arrival =
          new Air.Arrival(
              a.get("sound").getAsString(), List.copyOf(notes), a.get("apart").getAsDouble(),
              a.get("fades").getAsDouble(), loud(a));
    }
    return new Air(List.copyOf(drifts), said(pack, MUSIC), said(pack, LIGHT), List.copyOf(touches), arrival);
  }

  private static double loud(JsonObject in) {
    return in.has(LOUD) ? in.get(LOUD).getAsDouble() : 1;
  }

  private static String said(JsonObject in, String key) {
    return in.has(key) ? in.get(key).getAsString() : "";
  }

  public void setAir(Air air) {
    change(
        next -> {
          next.remove(AIR);
          next.remove(MUSIC);
          next.remove(LIGHT);
          next.remove(TOUCH);
          next.remove(ARRIVAL);
          JsonArray drifts = new JsonArray();
          for (Air.Drift d : air.drifts()) {
            for (double much : new double[] {d.fresh(), d.old()})
              if (!(much >= 0 && much <= 100))
                throw new IllegalArgumentException("it goes from 0 to 100");
            JsonObject drift = new JsonObject();
            drift.addProperty("particle", d.particle());
            drift.addProperty("new", d.fresh());
            drift.addProperty("old", d.old());
            drifts.add(drift);
          }
          if (!drifts.isEmpty()) next.add(AIR, drifts);
          if (!air.music().isBlank()) next.addProperty(MUSIC, air.music());
          if (!air.light().isBlank()) next.addProperty(LIGHT, air.light());
          JsonArray touches = new JsonArray();
          for (Air.Touch t : air.touches()) {
            JsonObject touch = new JsonObject();
            touch.addProperty("blocks", t.blocks());
            if (!t.sound().isBlank()) touch.addProperty("sound", t.sound());
            if (!t.particle().isBlank()) touch.addProperty("particle", t.particle());
            if (t.loud() != 1) touch.addProperty(LOUD, t.loud());
            touches.add(touch);
          }
          if (!touches.isEmpty()) next.add(TOUCH, touches);
          Air.Arrival a = air.arrival();
          if (a.sound().isBlank()) return;
          JsonObject arrival = new JsonObject();
          arrival.addProperty("sound", a.sound());
          JsonArray notes = new JsonArray();
          a.notes().forEach(notes::add);
          arrival.add("notes", notes);
          arrival.addProperty("apart", a.apart());
          arrival.addProperty("fades", a.fades());
          arrival.addProperty(LOUD, a.loud());
          next.add(ARRIVAL, arrival);
        });
  }

  private void setBlocks(String key, Optional<Integer> blocks) {
    change(
        next -> {
          if (blocks.orElse(0) < 0) throw new IllegalArgumentException("it can't be below 0");
          next.remove(key);
          blocks.ifPresent(n -> next.addProperty(key, n));
        });
  }

  /** Works on a copy, so a refused change leaves the pack alone. */
  private void change(Consumer<JsonObject> edit) {
    JsonObject next = pack.deepCopy();
    edit.accept(next);
    pack = next;
  }

  private JsonObject shownRows(String palette, Rows rows) {
    return existing(palette(palette), rows.key);
  }

  private JsonObject palette(String name) {
    requireKnown(palettes(), name);
    return pack.getAsJsonObject("palettes").getAsJsonObject(name);
  }

  private static JsonObject rowsOf(JsonObject pack, String palette, Rows rows) {
    JsonObject palettes = child(pack, "palettes");
    requireKnown(palettes.keySet(), palette);
    return child(palettes.getAsJsonObject(palette), rows.key);
  }

  /** For looking only: unlike {@link #child}, it leaves the pack as it was. */
  private static JsonObject existing(JsonObject parent, String key) {
    return parent.has(key) ? parent.getAsJsonObject(key) : new JsonObject();
  }

  private static JsonObject child(JsonObject parent, String key) {
    if (!parent.has(key)) parent.add(key, new JsonObject());
    return parent.getAsJsonObject(key);
  }

  private static void setLabels(JsonObject pack, List<String> labels) {
    JsonArray list = new JsonArray();
    labels.forEach(list::add);
    pack.add("labels", list);
  }

  /** Renames in place: removing and adding would move the entry to the end. */
  private static void rename(JsonObject parent, String from, String to) {
    for (String key : List.copyOf(parent.keySet())) {
      JsonElement value = parent.remove(key);
      parent.add(key.equals(from) ? to : key, value);
    }
  }

  private static void requireNew(Iterable<String> names, String name) {
    if (name.isBlank()) throw new IllegalArgumentException("a name can't be empty");
    for (String used : names) {
      if (used.equals(name)) throw new IllegalArgumentException(name + " is already used");
    }
  }

  private static void requireKnown(Iterable<String> names, String name) {
    for (String known : names) if (known.equals(name)) return;
    throw new IllegalArgumentException(name + " can't be used here");
  }
}
