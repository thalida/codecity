package io.codecity.core.pack;

import io.codecity.core.amount.Amount;
import io.codecity.core.amount.Turns;
import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.WearWords;
import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import io.codecity.core.pack.PackDraft.Stage;
import io.codecity.core.settings.SettingsLoader;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

/** What the labels on one building turn into: one palette, for one file's color and wear. */
public final class Palette {
  /** The labels a file fills in through its color. Any other label may name the wall as a block. */
  public static final String WALL = "wall color";

  public static final String WINDOW = "window";
  /** What glows behind the glass, which can suit the file's color too. */
  public static final String LIGHT = "window light";
  private static final String AIR = "air";
  /** What the label of anything starts with that moss grows on. */
  private static final String MOSSY = "mossy ";

  /**
   * What one label is made of as it goes from new to worn to gone.
   *
   * @param grown what moss and cobwebs make of it, or nothing where none gather
   * @param gone what is left where a worn one fell, or nothing if it never does
   * @param all whether all of it is gone in the end, as with lights, and not only so much
   */
  private record Look(
      List<Choice> fresh, List<Choice> worn, List<Choice> grown, List<Choice> gone,
      boolean all) {
    private static final Look NONE = new Look(List.of(), List.of(), List.of(), List.of(), false);

    private boolean comesWithAge() {
      return fresh.stream().anyMatch(c -> c.block().equals(AIR));
    }

    /** Whether it falls like a wall does, so that only as much of it goes as a ruin loses. */
    private boolean falls() {
      return !gone.isEmpty() && !all && !comesWithAge();
    }

    /** Whether all it can be shines, so that it dims as it wears and never goes out. */
    private boolean dims(ToIntFunction<String> light) {
      return !all && !worn.isEmpty()
          && Stream.concat(fresh.stream(), worn.stream())
              .allMatch(c -> light.applyAsInt(c.block()) > 0);
    }
  }

  /**
   * One block of a building or a street with a label.
   *
   * @param damp whether rain or damp gets to it first, as under a ledge or along the ground
   * @param part which part of it, as each loses its own share
   */
  public record Spot(String label, int x, int y, int z, boolean damp, Part part) {}

  /** A street is three things that wear side by side. A building is all in what stands. */
  public enum Part {
    PAVING,
    GATE,
    STANDS
  }

  /** Blocks that change together, and how many of them it has. */
  private static final class Patch {
    private final long id;
    private int many;
    private int damp;

    private Patch(long id) {
      this.id = id;
    }
  }

  /** Who waits in one line: all that can fall, all that only wears, or one label on its own. */
  private record Line(String label, boolean falls, Part part) {}

  private final Map<String, Look> rows = new HashMap<>();
  private final Map<String, Integer> patches = new HashMap<>();
  /** How worn it is, from 0 to 1. */
  private final double worn;
  /** How far along falling is: it starts where something counts as worn, and ends at a full ruin. */
  private final double falling;
  private final int patch;
  /** Whether any of what can fall does. */
  private final boolean breaks;

  /**
   * @param wear from 0, new, to 1, a full ruin
   * @param turned the labels of what is made as in the next style by now, as {@link #turned} has them
   */
  public Palette(
      PackDraft pack, String name, String color, double wear, List<String> turned) {
    this(color, wear, pack.patch(name));
    labels(pack, name, turned);
    read(pack, name, Rows.WALLS, color, WALL);
    read(pack, name, Rows.WINDOWS, color, WINDOW);
    if (rows.containsKey(LIGHT)) read(pack, name, Rows.LIGHTS, color, LIGHT);
  }

  private Palette(double wear, int patch, boolean breaks) {
    this.worn = Math.clamp(wear, 0, 1);
    double from = WearWords.WORN.from();
    this.falling = Math.clamp((wear - from) / (1 - from), 0, 1);
    this.patch = patch;
    this.breaks = breaks;
  }

  private Palette(String color, double wear, int patch) {
    this(wear, patch, true);
    rows.put(
        WALL,
        new Look(
            List.of(new Choice(BuildingColors.vivid(color), 100)),
            List.of(new Choice(BuildingColors.faded(color), 100)), List.of(),
            List.of(), false));
  }

  /** Only the file's color, for a pack without palettes. */
  public static Palette plain(String color, double wear) {
    return new Palette(color, wear, 1);
  }

  /** For what belongs to no single file, such as a street, so has no file color. */
  public static Palette uncolored(
      PackDraft pack, Optional<String> name, double wear, List<String> turned) {
    Palette p = new Palette(wear, name.map(pack::patch).orElse(1), true);
    name.ifPresent(n -> p.labels(pack, n, turned));
    return p;
  }

  private void labels(PackDraft pack, String name, List<String> turned) {
    for (String label : pack.rows(name, Rows.LABELS)) label(pack, name, label);
    pack.next().ifPresent(n -> turned.forEach(l -> {
      rows.remove(l);
      patches.remove(l);
      label(pack, n, l);
    }));
  }

  /**
   * The parts that are made as in the next style by now. Each is there as a whole or not at all, and
   * what moss grows on goes with the part it is on.
   *
   * @param part how far it is to the next style, from 0
   * @param has whether there is anything with this label, as what isn't there can't turn
   */
  public static List<String> turned(PackDraft pack, double part, Predicate<String> has) {
    List<String> all = pack.next().map(n -> pack.rows(n, Rows.LABELS)).orElse(List.of());
    List<String> own =
        all.stream()
            .filter(l -> !l.startsWith(MOSSY) && (has.test(l) || has.test(MOSSY + l)))
            .toList();
    List<String> now = own.subList(0, new Amount(part).step(own.size() + 1));
    return all.stream()
        .filter(l -> now.contains(l.startsWith(MOSSY) ? l.substring(MOSSY.length()) : l))
        .toList();
  }

  private void label(PackDraft pack, String name, String label) {
    read(pack, name, Rows.LABELS, label, label);
    pack.patch(name, label).ifPresent(size -> patches.put(label, size));
  }

  /** What the pack leaves out stays as it is: a wall keeps its hue, and the rest never changes. */
  private void read(PackDraft pack, String name, Rows kind, String row, String label) {
    if (!pack.rows(name, kind).contains(row)) return;
    Look plain = rows.getOrDefault(label, Look.NONE);
    List<Choice> fresh = pack.blocks(name, kind, row, Stage.NEW);
    List<Choice> worn = pack.blocks(name, kind, row, Stage.WORN);
    List<Choice> grown = pack.blocks(name, kind, row, Stage.GROWN);
    List<Choice> gone = pack.blocks(name, kind, row, Stage.GONE);
    rows.put(
        label,
        new Look(
            fresh.isEmpty() ? plain.fresh : fresh, worn.isEmpty() ? plain.worn : worn,
            grown.isEmpty() ? plain.grown : grown, gone.isEmpty() ? plain.gone : gone,
            plain.all || pack.all(name, kind, row)));
  }

  /** The same without anything falling out, for the parts something else still rests on. */
  public Palette unbroken() {
    Palette out = new Palette(worn, patch, false);
    out.patches.putAll(patches);
    out.rows.putAll(rows);
    return out;
  }

  /** Whether it is worn enough for anything to have fallen out. */
  public boolean falls() {
    return falling > 0;
  }

  /** Whether a new building can go without it, because it gathers there with age. */
  public boolean comesWithAge(String label) {
    Look look = rows.get(label);
    return look != null && look.comesWithAge();
  }

  /** What is left of a label's block there once it has fallen, or nothing if it never does. */
  public Optional<String> gone(String label, long file, int x, int y, int z) {
    return pick(rows.getOrDefault(label, Look.NONE).gone, part(spot(file, x, y, z), 2));
  }

  /** About how many blocks across of a label change together. */
  public int patch(String label) {
    return patches.getOrDefault(label, patch);
  }

  /**
   * What each of these blocks is made of, or nothing where this palette doesn't say. How worn it all
   * is says how many have changed by now, and damp places only go first.
   *
   * @param spots all of one building or street, by what stands for each
   * @param light how bright the game's blocks shine, by their name
   */
  public <K> Map<K, String> paint(
      Map<K, Spot> spots, long file, ToIntFunction<String> light) {
    Map<String, Boolean> lamps = new HashMap<>();
    rows.forEach((label, look) -> lamps.put(label, look.dims(light)));
    Map<Line, Map<Long, Patch>> lines = new LinkedHashMap<>();
    Map<K, Patch> of = new HashMap<>();
    Map<K, Patch> under = new HashMap<>();
    spots.forEach(
        (k, s) -> {
          Look look = rows.get(s.label);
          if (look == null) return;
          long id = patchAt(patch(s.label), file, s.x, s.y, s.z);
          of.put(k, join(lines, line(s, look), id, s));
          if (!look.grown.isEmpty())
            under.put(k, join(lines, new Line("over " + s.label, false, s.part), id, s));
        });
    double lead = SettingsLoader.wearLead();
    Map<Patch, Double> turns = new IdentityHashMap<>();
    for (Map<Long, Patch> line : lines.values())
      turns.putAll(
          Turns.of(
              line.values(), p -> part(p.id, 1) - lead * p.damp / p.many, p -> p.many,
              p -> part(p.id, 6)));
    double grown = SettingsLoader.grown() * worn;
    Map<K, String> out = new HashMap<>();
    of.forEach(
        (k, p) -> {
          String label = spots.get(k).label;
          Look look = rows.get(label);
          double turn = turns.get(p);
          Optional<String> block;
          if (!fell(look, turn) && under.containsKey(k) && turns.get(under.get(k)) < grown)
            block = block(look.grown, turn, p.id);
          else if (!fell(look, turn) && lamps.get(label))
            block = pick(look.fresh, part(p.id, 2)).map(b -> dimmed(look, b, p.id, light));
          else block = block(stage(look, turn), turn, p.id);
          block.ifPresent(b -> out.put(k, b));
        });
    return out;
  }

  private static Patch join(Map<Line, Map<Long, Patch>> lines, Line line, long id, Spot s) {
    Patch p =
        lines.computeIfAbsent(line, l -> new LinkedHashMap<>()).computeIfAbsent(id, Patch::new);
    p.many++;
    // Every window goes by how worn the building is, and none sooner for being damp.
    if (s.damp && !s.label.equals(LIGHT)) p.damp++;
    return p;
  }

  private static Line line(Spot s, Look look) {
    boolean own = look.all || look.comesWithAge();
    return new Line(own ? s.label : "", look.falls(), s.part);
  }

  private Optional<String> block(List<Choice> from, double turn, long patch) {
    return pick(from, part(patch, 2))
        .flatMap(
            b -> {
              Look wall = rows.get(WALL);
              List<Choice> now = wall == null ? List.of() : stage(wall, turn);
              return !b.equals(WALL) || now == from
                  ? Optional.of(b) : pick(now, part(patch, 2));
            });
  }

  private boolean fell(Look look, double turn) {
    double gone = look.all ? falling : breaks ? SettingsLoader.ruined() * falling : 0;
    return !look.gone.isEmpty() && turn < gone;
  }

  private List<Choice> stage(Look look, double turn) {
    if (fell(look, turn)) return look.gone;
    return turn < worn && !look.worn.isEmpty() ? look.worn : look.fresh;
  }

  /**
   * A lamp keeps as much of its light as a ruin keeps of anything. Between two blocks, one brighter
   * than that and one darker, as many lamps get each as it takes.
   */
  private String dimmed(Look look, String bright, long patch, ToIntFunction<String> light) {
    double wanted = light.applyAsInt(bright) * WearWords.left(worn);
    String over = bright;
    String under = null;
    for (Choice c : look.worn) {
      int has = light.applyAsInt(c.block());
      if (has >= wanted && has < light.applyAsInt(over)) over = c.block();
      if (has < wanted && (under == null || has > light.applyAsInt(under))) under = c.block();
    }
    if (under == null) return over;
    int most = light.applyAsInt(over);
    boolean darker =
        part(patch, 7) < (most - wanted) / (most - light.applyAsInt(under));
    return darker ? under : over;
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

  /**
   * The patch a spot is in. Every cube of the patch size has one middle, somewhere inside it, and a
   * spot joins the nearest one, so patches come out uneven but never overlap.
   */
  private static long patchAt(int patch, long file, int x, int y, int z) {
    if (patch == 1) return spot(file, x, y, z);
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
    return nearest;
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
