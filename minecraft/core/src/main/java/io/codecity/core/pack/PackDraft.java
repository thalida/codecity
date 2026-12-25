package io.codecity.core.pack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * A pack being changed in the editor. It keeps the pack's own JSON, so anything the editor doesn't
 * show survives being opened and saved.
 */
public final class PackDraft {
  /** The ages a block can change at: 0 is brand new, 100 is oldest. */
  public static final List<Integer> AGES = List.of(0, 50, 100);

  public static final List<String> FILE_COLORS =
      List.of(
          "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
          "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

  private static final String EVERY_COLOR = "any color";
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

  /** The three kinds of rows in a palette. Walls and windows have one for each file color. */
  public enum Rows {
    LABELS("blocks"),
    WALLS("walls"),
    WINDOWS("windows");

    private final String key;

    Rows(String key) {
      this.key = key;
    }
  }

  /** One of the blocks a label can turn into, and how often it does. */
  public record Choice(String block, int percent) {}

  /** The file ages a pack is used for, both ends included. */
  public record Ages(int from, int to) {}

  private JsonObject pack;
  private final Deque<JsonObject> undo = new ArrayDeque<>();
  private final Deque<JsonObject> redo = new ArrayDeque<>();

  private PackDraft(JsonObject pack) {
    this.pack = pack;
  }

  public static PackDraft create(String name) {
    JsonObject pack = new JsonObject();
    pack.addProperty("name", name);
    return new PackDraft(pack);
  }

  public static PackDraft read(String json) {
    JsonObject pack = JsonParser.parseString(json).getAsJsonObject();
    JsonObject palettes = existing(pack, "palettes");
    for (String name : palettes.keySet()) {
      JsonObject windows = existing(palettes.getAsJsonObject(name), Rows.WINDOWS.key);
      JsonElement shared = windows.remove(EVERY_COLOR);
      if (shared == null) continue;
      for (String color : FILE_COLORS) {
        if (!windows.has(color)) windows.add(color, shared.deepCopy());
      }
    }
    return new PackDraft(pack);
  }

  public String write() {
    return GSON.toJson(pack);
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

  /** The blocks set for exactly this age, or none if it goes on using the age before it. */
  public List<Choice> blocks(String palette, Rows rows, String row, int age) {
    requireKnown(rows(palette, rows), row);
    JsonObject ages = shownRows(palette, rows).getAsJsonObject(row);
    if (ages == null || !ages.has(String.valueOf(age))) return List.of();
    List<Choice> choices = new ArrayList<>();
    JsonArray blocks = ages.getAsJsonArray(String.valueOf(age));
    for (JsonElement e : blocks) {
      if (e.isJsonPrimitive()) {
        choices.add(new Choice(e.getAsString(), 100 / blocks.size()));
      } else {
        JsonObject choice = e.getAsJsonObject();
        choices.add(
            new Choice(choice.get("block").getAsString(), choice.get("percent").getAsInt()));
      }
    }
    return List.copyOf(choices);
  }

  public void setBlocks(String palette, Rows rows, String row, int age, List<Choice> choices) {
    change(
        next -> {
          requireKnown(rows(palette, rows), row);
          if (!AGES.contains(age)) {
            throw new IllegalArgumentException("blocks can't change at age " + age);
          }
          JsonObject ages = child(rowsOf(next, palette, rows), row);
          ages.remove(String.valueOf(age));
          if (choices.isEmpty()) return;
          JsonArray blocks = new JsonArray();
          for (Choice c : choices) {
            JsonObject choice = new JsonObject();
            choice.addProperty("block", c.block());
            choice.addProperty("percent", c.percent());
            blocks.add(choice);
          }
          ages.add(String.valueOf(age), blocks);
        });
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

  /** The file ages this pack is used for, or nothing if it isn't used yet. */
  public Optional<Ages> ages() {
    if (!pack.has("ages")) return Optional.empty();
    JsonObject ages = pack.getAsJsonObject("ages");
    return Optional.of(new Ages(ages.get("from").getAsInt(), ages.get("to").getAsInt()));
  }

  public void setAges(int from, int to) {
    change(
        next -> {
          if (from < 0 || to > 100 || from > to) {
            throw new IllegalArgumentException("ages can't go from " + from + " to " + to);
          }
          JsonObject ages = new JsonObject();
          ages.addProperty("from", from);
          ages.addProperty("to", to);
          next.add("ages", ages);
        });
  }

  public boolean canUndo() {
    return !undo.isEmpty();
  }

  public boolean canRedo() {
    return !redo.isEmpty();
  }

  public void undo() {
    if (canUndo()) step(undo, redo);
  }

  public void redo() {
    if (canRedo()) step(redo, undo);
  }

  private void step(Deque<JsonObject> from, Deque<JsonObject> to) {
    to.push(pack);
    pack = from.pop();
  }

  /** Works on a copy, so a refused change leaves the pack and its undo steps alone. */
  private void change(Consumer<JsonObject> edit) {
    JsonObject next = pack.deepCopy();
    edit.accept(next);
    undo.push(pack);
    redo.clear();
    pack = next;
  }

  private JsonObject shownRows(String palette, Rows rows) {
    requireKnown(palettes(), palette);
    return existing(pack.getAsJsonObject("palettes").getAsJsonObject(palette), rows.key);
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
