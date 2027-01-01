package io.codecity.core.pack;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.ColorStep;
import io.codecity.core.city.WearWords;
import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** What the labels on one building turn into: one palette, for one file's color and age. */
public final class Palette {
  /** The labels a file fills in through its color. Any other label may name the wall as a block. */
  public static final String WALL = "wall color";

  public static final String WINDOW = "window";
  /** What glows behind the glass, which can suit the file's color too. */
  public static final String LIGHT = "window light";
  private static final String AIR = "air";
  /** Lower than what was there, as where paving broke up. */
  private static final String SLAB = "_slab";

  private final Map<String, List<List<Choice>>> rows = new HashMap<>();
  private final Map<String, Integer> patches = new HashMap<>();
  private final Map<String, String> sure = new TreeMap<>();
  private final double age;
  private final int patch;

  /**
   * @param age from 0 (brand new) to 100 (oldest)
   */
  public Palette(PackDraft pack, String name, String color, double age) {
    this(color, age, pack.patch(name));
    labels(pack, name);
    read(pack, name, Rows.WALLS, color, WALL);
    read(pack, name, Rows.WINDOWS, color, WINDOW);
    if (rows.containsKey(LIGHT)) read(pack, name, Rows.LIGHTS, color, LIGHT);
  }

  private Palette(double age, int patch) {
    this.age = age;
    this.patch = patch;
  }

  private Palette(String color, double age, int patch) {
    this(age, patch);
    rows.put(
        WALL,
        Arrays.stream(ColorStep.values())
            .map(step -> List.of(new Choice(BuildingColors.ofFamily(color, step), 100)))
            .toList());
  }

  /** Only the file's color, for a pack without palettes. */
  public static Palette plain(String color, double age) {
    return new Palette(color, age, 1);
  }

  /** For what belongs to no single file, such as a street, so has no file color. */
  public static Palette uncolored(PackDraft pack, Optional<String> name, double age) {
    Palette p = new Palette(age, name.map(pack::patch).orElse(1));
    name.ifPresent(n -> p.labels(pack, n));
    return p;
  }

  private void labels(PackDraft pack, String name) {
    for (String label : pack.rows(name, Rows.LABELS)) {
      read(pack, name, Rows.LABELS, label, label);
      pack.patch(name, label).ifPresent(size -> patches.put(label, size));
      if (pack.sure(name, label).filter(from -> age >= from).isPresent())
        rows.get(label).getLast().stream()
            .map(Choice::block)
            .filter(b -> !b.equals(AIR) && !b.equals(WALL))
            .findFirst()
            .ifPresent(b -> sure.put(label, b));
    }
  }

  private void read(PackDraft pack, String name, Rows kind, String row, String label) {
    if (!pack.rows(name, kind).contains(row)) return;
    List<List<Choice>> ages = new ArrayList<>();
    // Walls already have the plain file color, so an age the pack leaves out still has its hue.
    List<List<Choice>> plain = rows.get(label);
    List<Choice> before = List.of();
    for (int a : PackDraft.AGES) {
      List<Choice> now = pack.blocks(name, kind, row, a);
      // An age left empty looks like the one before it.
      if (!now.isEmpty()) before = now;
      ages.add(before.isEmpty() && plain != null ? plain.get(ages.size()) : before);
    }
    rows.put(label, ages);
  }

  /** The same without anything falling out, for the parts something else still rests on. */
  public Palette unbroken() {
    Palette out = new Palette(age, patch);
    out.patches.putAll(patches);
    out.sure.putAll(sure);
    rows.forEach(
        (label, ages) ->
            out.rows.put(
                label, comesWithAge(label) ? ages : ages.stream().map(Palette::filled).toList()));
    return out;
  }

  private static List<Choice> filled(List<Choice> choices) {
    List<Choice> left = choices.stream().filter(c -> !c.block().equals(AIR)).toList();
    return left.isEmpty() ? choices : left;
  }

  /** Whether a new building can go without it, because it gathers there with age. */
  public boolean comesWithAge(String label) {
    List<Choice> brandNew = rows.getOrDefault(label, List.of(List.of())).getFirst();
    return brandNew.stream().anyMatch(c -> c.block().equals(AIR));
  }

  /** The labels a building this old has at least one of, and the block that is. */
  public Map<String, String> sure() {
    return Collections.unmodifiableMap(sure);
  }

  /** How many blocks of a label change together, if it says so itself. */
  public Optional<Integer> ownPatch(String label) {
    return Optional.ofNullable(patches.get(label));
  }

  /**
   * The block for one spot of a file's building, or empty if this palette doesn't say. The same spot
   * always gives the same block, and changes once, with its patch, as the file ages.
   */
  public Optional<String> block(String label, long file, int x, int y, int z) {
    List<List<Choice>> ages = rows.get(label);
    if (ages == null) return Optional.empty();
    int size = patches.getOrDefault(label, patch);
    if (size == PackDraft.WHOLE)
      return inTurn(label, ages).map(b -> b.equals(WALL) ? wall(file, x, y, z) : b);
    Patch in = patchAt(size, file, x, y, z);
    long spot = in.spot;
    double turn = part(spot, 1);
    int at = 0;
    for (int i = 1; i < PackDraft.AGES.size(); i++) {
      double from = PackDraft.AGES.get(i - 1);
      double to = PackDraft.AGES.get(i);
      if ((age - from) / (to - from) > turn || age >= to) at = i;
    }
    double broken = WearWords.broken(age);
    Optional<String> now = pick(ages.get(at), part(spot, 2));
    if (now.isPresent() && broken < 1 && in.out >= broken && isGone(label, now.get()))
      now = pick(whole(label, ages, at), part(spot, 6));
    return now.flatMap(
        b -> b.equals(WALL) && !label.equals(WALL) ? block(WALL, file, x, y, z) : Optional.of(b));
  }

  /** @param which from 0 up to 1 */
  private static Optional<String> pick(List<Choice> choices, double which) {
    double left = which * choices.stream().mapToInt(Choice::percent).sum();
    for (Choice c : choices) {
      left -= c.percent();
      if (left < 0) return Optional.of(c.block());
    }
    return Optional.empty();
  }

  /** Whether a block leaves a hole in what was there when it was new. */
  private boolean isGone(String label, String block) {
    if (comesWithAge(label)) return false;
    if (block.equals(AIR)) return true;
    List<Choice> brandNew = rows.get(label).getFirst();
    // Without any of its own, a new one is as it was drawn, which may well be a slab.
    return isSlab(block)
        && !brandNew.isEmpty()
        && brandNew.stream().noneMatch(c -> isSlab(c.block()));
  }

  private static boolean isSlab(String block) {
    return block.split("\\[", 2)[0].endsWith(SLAB);
  }

  /** What is there at an age besides holes, or at the last one before it that isn't all holes. */
  private List<Choice> whole(String label, List<List<Choice>> ages, int at) {
    for (int i = at; i >= 0; i--) {
      List<Choice> left = ages.get(i).stream().filter(c -> !isGone(label, c.block())).toList();
      if (!left.isEmpty() || ages.get(i).isEmpty()) return left;
    }
    return ages.get(at);
  }

  /** Each age's blocks one after another, for the time halfway from the age before to the next. */
  private Optional<String> inTurn(String label, List<List<Choice>> ages) {
    double from = 0;
    for (int i = 0; i < ages.size(); i++) {
      boolean last = i == ages.size() - 1;
      double to = last ? 100 : (PackDraft.AGES.get(i) + PackDraft.AGES.get(i + 1)) / 2.0;
      if (age < to || last) {
        List<Choice> now = WearWords.broken(age) > 0 ? ages.get(i) : whole(label, ages, i);
        return pick(now, (age - from) / (to - from))
            .or(() -> now.stream().reduce((a, b) -> b).map(Choice::block));
      }
      from = to;
    }
    return Optional.empty();
  }

  private String wall(long file, int x, int y, int z) {
    return block(WALL, file, x, y, z).orElseThrow();
  }

  /** @param out how far from its middle a spot is, where 1 is as far as a patch is wide */
  private record Patch(long spot, double out) {}

  /**
   * The patch a spot is in. Every cube of the patch size has one middle, somewhere inside it, and a
   * spot joins the nearest one, so patches come out uneven but never overlap.
   */
  private static Patch patchAt(int patch, long file, int x, int y, int z) {
    if (patch == 1) {
      long own = spot(file, x, y, z);
      return new Patch(own, part(own, 7));
    }
    long nearest = 0;
    double least = Double.MAX_VALUE;
    for (int i = -1; i <= 1; i++)
      for (int j = -1; j <= 1; j++)
        for (int k = -1; k <= 1; k++) {
          int a = Math.floorDiv(x, patch) + i;
          int b = Math.floorDiv(y, patch) + j;
          int c = Math.floorDiv(z, patch) + k;
          long cube = spot(file, a, b, c);
          double dx = (a + part(cube, 3)) * patch - x;
          double dy = (b + part(cube, 4)) * patch - y;
          double dz = (c + part(cube, 5)) * patch - z;
          double far = dx * dx + dy * dy + dz * dz;
          if (far >= least) continue;
          least = far;
          nearest = cube;
        }
    return new Patch(nearest, Math.sqrt(least) / patch);
  }

  private static long spot(long file, int x, int y, int z) {
    return ((file * 31 + x) * 1_000_003 + y) * 1_000_003 + z;
  }

  /** A steady number from 0 up to 1. */
  public static double part(long spot, int which) {
    long v = spot * 0x9E3779B97F4A7C15L + which * 0xD1B54A32D192ED03L;
    v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
    v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
    return ((v ^ (v >>> 31)) >>> 11) * 0x1.0p-53;
  }
}
