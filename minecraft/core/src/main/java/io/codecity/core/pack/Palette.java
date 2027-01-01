package io.codecity.core.pack;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.ColorStep;
import io.codecity.core.city.WearWords;
import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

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
  /** The age each of a label's looks is for. */
  private final Map<String, List<Integer>> ages = new HashMap<>();
  private final Map<String, Integer> patches = new HashMap<>();
  private final Set<String> sure = new TreeSet<>();
  private final double age;
  /** How far it is through the ages a pack describes, which is less than its age at first. */
  private final double shows;
  private final double lead = SettingsLoader.wearLead();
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
    this.shows = WearWords.shows(age);
    this.patch = patch;
  }

  private Palette(String color, double age, int patch) {
    this(age, patch);
    rows.put(
        WALL,
        Arrays.stream(ColorStep.values())
            .map(step -> List.of(new Choice(BuildingColors.ofFamily(color, step), 100)))
            .toList());
    ages.put(WALL, PackDraft.AGES);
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
      if (pack.sure(name, label)) sure.add(label);
    }
  }

  private void read(PackDraft pack, String name, Rows kind, String row, String label) {
    if (!pack.rows(name, kind).contains(row)) return;
    List<Integer> at = pack.ages(name, kind, row);
    List<List<Choice>> looks = new ArrayList<>();
    // Walls already have the plain file color, so an age the pack leaves out still has its hue.
    List<List<Choice>> plain = rows.get(label);
    List<Choice> before = List.of();
    for (int a : at) {
      List<Choice> now = pack.blocks(name, kind, row, a);
      // An age left empty looks like the one before it.
      if (!now.isEmpty()) before = now;
      looks.add(before.isEmpty() && plain != null ? plain.get(stage(PackDraft.AGES, a)) : before);
    }
    rows.put(label, looks);
    ages.put(label, at);
    // A spot keeps its place among them as they age, so it never looks new again once it is worn.
    looks.replaceAll(
        now -> now.stream().sorted(Comparator.comparingInt(c -> worse(label, c.block()))).toList());
  }

  /** The same without anything falling out, for the parts something else still rests on. */
  public Palette unbroken() {
    Palette out = new Palette(age, patch);
    out.patches.putAll(patches);
    out.sure.addAll(sure);
    out.ages.putAll(ages);
    rows.forEach(
        (label, looks) ->
            out.rows.put(
                label, comesWithAge(label) ? looks : looks.stream().map(Palette::filled).toList()));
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

  /** The labels whose first one is always where it's seen from the street. */
  public Set<String> sure() {
    return Collections.unmodifiableSet(sure);
  }

  /** What the first of them is by now, if its turn has come. */
  public Optional<String> first(String label, double turn) {
    return rows.get(label).get(at(label, turn)).stream()
        .map(Choice::block)
        .filter(b -> !b.equals(AIR))
        .findFirst();
  }

  /** How many blocks of a label change together, if it says so itself. */
  public Optional<Integer> ownPatch(String label) {
    return Optional.ofNullable(patches.get(label));
  }

  /**
   * The block for one spot of a file's building, or empty if this palette doesn't say. The same spot
   * always gives the same block, and changes once, with its patch, as the file ages.
   *
   * @param exposed whether rain or damp gets to it first, as under a ledge or along the ground
   */
  public Optional<String> block(
      String label, long file, int x, int y, int z, boolean exposed) {
    return block(label, file, x, y, z, turn(label, file, x, y, z, exposed));
  }

  /** @param turn when it changes, from 0 for at the first bit of wear to 1 for last of all */
  public Optional<String> block(String label, long file, int x, int y, int z, double turn) {
    List<List<Choice>> looks = rows.get(label);
    if (looks == null) return Optional.empty();
    int size = patches.getOrDefault(label, patch);
    if (size == PackDraft.WHOLE)
      return inTurn(label, looks)
          .flatMap(b -> b.equals(WALL) ? block(WALL, file, x, y, z, turn) : Optional.of(b));
    Patch in = patchAt(size, file, x, y, z);
    long spot = in.spot;
    int at = at(label, turn);
    double broken = WearWords.broken(age);
    Optional<String> now = pick(looks.get(at), part(spot, 2));
    if (now.isPresent() && broken < 1 && in.out >= broken && isGone(label, now.get()))
      now = still(label, looks, at, part(spot, 2));
    return now.flatMap(
        b -> b.equals(WALL) && !label.equals(WALL)
                ? block(WALL, file, x, y, z, turn)
                : Optional.of(b));
  }

  /** Which of a label's looks a spot has by now. */
  private int at(String label, double turn) {
    List<Integer> ages = this.ages.get(label);
    int at = 0;
    for (int i = 1; i < ages.size(); i++) {
      double from = ages.get(i - 1);
      double to = ages.get(i);
      if ((shows - from) / (to - from) > turn || shows >= to) at = i;
    }
    return at;
  }

  /** The last of these ages something this old has reached. */
  private static int stage(List<Integer> ages, int age) {
    int at = 0;
    for (int i = 0; i < ages.size(); i++) if (age >= ages.get(i)) at = i;
    return at;
  }

  /**
   * When a spot changes, from 0 to 1, together with its patch. The rest starts as soon as what is
   * exposed, but with fewer at first.
   */
  public double turn(String label, long file, int x, int y, int z, boolean exposed) {
    int size = patches.getOrDefault(label, patch);
    double own = size == PackDraft.WHOLE ? 0 : part(patchAt(size, file, x, y, z).spot, 1);
    if (label.equals(LIGHT)) return own;
    return exposed && !comesWithAge(label) ? own * (1 - lead) : Math.pow(own, 1 - lead);
  }

  /** Whether anything shows its age at all. */
  public boolean isWorn() {
    return age > 0;
  }

  /** How bad a block looks: 0 as it was when new, 1 for worn and 2 for a hole. */
  private int worse(String label, String block) {
    if (isGone(label, block)) return 2;
    return rows.get(label).getFirst().stream().anyMatch(c -> isSame(c.block(), block)) ? 0 : 1;
  }

  /** Packs may leave out that a block is the game's own. */
  private static boolean isSame(String a, String b) {
    return a.replaceFirst("^minecraft:", "").equals(b.replaceFirst("^minecraft:", ""));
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

  /** What is there until a spot falls out: what it was before, or else the most worn besides holes. */
  private Optional<String> still(String label, List<List<Choice>> ages, int at, double which) {
    for (int i = at; i >= 0; i--) {
      Optional<String> was = pick(ages.get(i), which);
      if (was.isEmpty() || !isGone(label, was.get())) return was;
      if (ages.get(i).stream().anyMatch(c -> !isGone(label, c.block())))
        return Optional.of(whole(label, ages, i).getLast().block());
    }
    return Optional.empty();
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
  private Optional<String> inTurn(String label, List<List<Choice>> looks) {
    List<Integer> ages = this.ages.get(label);
    double from = 0;
    for (int i = 0; i < ages.size(); i++) {
      boolean last = i == ages.size() - 1;
      double to = last ? 100 : (ages.get(i) + ages.get(i + 1)) / 2.0;
      if (shows < to || last) {
        List<Choice> now = WearWords.broken(age) > 0 ? looks.get(i) : whole(label, looks, i);
        return pick(now, (shows - from) / (to - from))
            .or(() -> now.stream().reduce((a, b) -> b).map(Choice::block));
      }
      from = to;
    }
    return Optional.empty();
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
