package io.codecity.core.pack;

import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What the labels on one building turn into: one palette, for one file's color and age. */
public final class Palette {
  /** The labels a file fills in through its color. */
  public static final String WALL = "wall color";

  public static final String WINDOW = "window";

  private final Map<String, List<List<Choice>>> rows = new HashMap<>();
  private final double age;

  /**
   * @param age from 0 (brand new) to 100 (oldest)
   */
  public Palette(PackDraft pack, String name, String color, double age) {
    this.age = age;
    for (String label : pack.rows(name, Rows.LABELS)) read(pack, name, Rows.LABELS, label, label);
    read(pack, name, Rows.WALLS, color, WALL);
    read(pack, name, Rows.WINDOWS, color, WINDOW);
  }

  private void read(PackDraft pack, String name, Rows kind, String row, String label) {
    if (!pack.rows(name, kind).contains(row)) return;
    List<List<Choice>> ages = new ArrayList<>();
    List<Choice> before = List.of();
    for (int a : PackDraft.AGES) {
      List<Choice> now = pack.blocks(name, kind, row, a);
      // An age left empty looks like the one before it.
      if (!now.isEmpty()) before = now;
      ages.add(before);
    }
    rows.put(label, ages);
  }

  /**
   * The block for one spot, or empty if this palette doesn't say. The same spot always gives the same
   * block, and changes once at its own moment as the file ages.
   */
  public Optional<String> block(String label, long spot) {
    List<List<Choice>> ages = rows.get(label);
    if (ages == null) return Optional.empty();
    double turn = part(spot, 1);
    int at = 0;
    for (int i = 1; i < PackDraft.AGES.size(); i++) {
      double from = PackDraft.AGES.get(i - 1);
      double to = PackDraft.AGES.get(i);
      if ((age - from) / (to - from) > turn || age >= to) at = i;
    }
    List<Choice> choices = ages.get(at);
    double all = choices.stream().mapToInt(Choice::percent).sum();
    double left = part(spot, 2) * all;
    for (Choice c : choices) {
      left -= c.percent();
      if (left < 0) return Optional.of(c.block());
    }
    return Optional.empty();
  }

  /** A steady number from 0 up to 1. */
  static double part(long spot, int which) {
    long v = spot * 0x9E3779B97F4A7C15L + which * 0xD1B54A32D192ED03L;
    v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
    v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
    return ((v ^ (v >>> 31)) >>> 11) * 0x1.0p-53;
  }
}
