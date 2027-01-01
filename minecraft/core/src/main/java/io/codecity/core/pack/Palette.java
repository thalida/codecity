package io.codecity.core.pack;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.ColorStep;
import io.codecity.core.city.WearWords;
import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import io.codecity.core.pack.PackDraft.Stage;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** What the labels on one building turn into: one palette, for one file's color and age. */
public final class Palette {
  /** The labels a file fills in through its color. Any other label may name the wall as a block. */
  public static final String WALL = "wall color";

  public static final String WINDOW = "window";
  /** What glows behind the glass, which can suit the file's color too. */
  public static final String LIGHT = "window light";
  private static final String AIR = "air";

  /**
   * What one label is made of as it goes from new to worn to gone.
   *
   * @param gone what is left where a worn one fell, or nothing if it never does
   * @param all whether all of it is gone in the end, as with lights, and not only so much
   */
  private record Look(List<Choice> fresh, List<Choice> worn, List<Choice> gone, boolean all) {}

  private final Map<String, Look> rows = new HashMap<>();
  private final Map<String, Integer> patches = new HashMap<>();
  /** How worn it is, from 0 to 1. */
  private final double worn;
  private final double curve = SettingsLoader.wearCurve();
  private final double lead = SettingsLoader.wearLead();
  /** How much longer a block holds once it looks worn, as a share of all the time there is. */
  private final double holds = 1 - SettingsLoader.ruined();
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
    this.worn = Math.clamp(age / 100, 0, 1);
    this.patch = patch;
  }

  private Palette(String color, double age, int patch) {
    this(age, patch);
    rows.put(
        WALL,
        new Look(
            List.of(new Choice(BuildingColors.ofFamily(color, ColorStep.VIVID), 100)),
            List.of(new Choice(BuildingColors.ofFamily(color, ColorStep.FADED), 100)), List.of(), false));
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
    }
  }

  /** What the pack leaves out stays as it is: a wall keeps its hue, and the rest never changes. */
  private void read(PackDraft pack, String name, Rows kind, String row, String label) {
    if (!pack.rows(name, kind).contains(row)) return;
    Look plain = rows.getOrDefault(label, new Look(List.of(), List.of(), List.of(), false));
    List<Choice> fresh = pack.blocks(name, kind, row, Stage.NEW);
    List<Choice> worn = pack.blocks(name, kind, row, Stage.WORN);
    List<Choice> gone = pack.blocks(name, kind, row, Stage.GONE);
    rows.put(
        label,
        new Look(
            fresh.isEmpty() ? plain.fresh : fresh, worn.isEmpty() ? plain.worn : worn,
            gone.isEmpty() ? plain.gone : gone, plain.all || pack.all(name, kind, row)));
  }

  /** The same without anything falling out, for the parts something else still rests on. */
  public Palette unbroken() {
    Palette out = new Palette(100 * worn, patch);
    out.patches.putAll(patches);
    rows.forEach(
        (label, l) ->
            out.rows.put(label, l.all ? l : new Look(l.fresh, l.worn, List.of(), false)));
    return out;
  }

  /** Whether it is worn enough for anything to have fallen out. */
  public boolean falls() {
    return worn > holds;
  }

  /** Whether a new building can go without it, because it gathers there with age. */
  public boolean comesWithAge(String label) {
    Look look = rows.get(label);
    return look != null && look.fresh.stream().anyMatch(c -> c.block().equals(AIR));
  }

  /** How many blocks of a label change together, if it says so itself. */
  public Optional<Integer> ownPatch(String label) {
    return Optional.ofNullable(patches.get(label));
  }

  /**
   * The block for one spot of a file's building, or empty if this palette doesn't say. The same spot
   * always gives the same block. It is new, then worn, then gone, together with its patch.
   *
   * @param exposed whether rain or damp gets to it first, as under a ledge or along the ground
   */
  public Optional<String> block(
      String label, long file, int x, int y, int z, boolean exposed) {
    return block(label, file, x, y, z, turn(label, file, x, y, z, exposed));
  }

  public Optional<String> block(String label, long file, int x, int y, int z, Turn turn) {
    Look look = rows.get(label);
    if (look == null) return Optional.empty();
    int size = patches.getOrDefault(label, patch);
    Patch in = patchAt(size == PackDraft.WHOLE ? 1 : size, file, x, y, z);
    Optional<String> now =
        size == PackDraft.WHOLE ? inTurn(look) : pick(stage(look, turn, in.out), part(in.spot, 2));
    return now.flatMap(
        b ->
            b.equals(WALL) && !label.equals(WALL)
                ? block(WALL, file, x, y, z, turn)
                : Optional.of(b));
  }

  private List<Choice> stage(Look look, Turn turn, double out) {
    // What is worn from the start, as one that is only ever drawn, has nothing to wait for.
    double turned = turn.worn(curve);
    if (worn == 0 || worn <= turned || look.worn.isEmpty() && look.gone.isEmpty()) return look.fresh;
    boolean falls = !look.gone.isEmpty() && worn > falls(look, turned, out);
    return falls ? look.gone : look.worn.isEmpty() ? look.fresh : look.worn;
  }

  /**
   * How worn everything is when a block falls that has looked worn since {@code turned}. Patches
   * fall from their middle out, and a light goes dark halfway from then to the end.
   */
  private double falls(Look look, double turned, double out) {
    if (look.all) return (turned + 1) / 2;
    double first = turned + holds;
    return first >= 1 ? 1 : first + Math.min(out, 1 - 1e-9) * (1 - first);
  }

  /** All of a building alike: one look after another, each for as long as the others. */
  private Optional<String> inTurn(Look look) {
    List<List<Choice>> looks = new ArrayList<>(List.of(look.fresh, look.worn));
    if (look.all) looks.add(look.gone);
    looks.removeIf(List::isEmpty);
    if (looks.isEmpty()) return Optional.empty();
    double at = looks.size() * Math.pow(worn, curve);
    int in = Math.min(looks.size() - 1, (int) at);
    List<Choice> now = looks.get(in);
    return pick(now, at - in).or(() -> Optional.of(now.getLast().block()));
  }

  /** When a spot changes, together with its patch. */
  public Turn turn(String label, long file, int x, int y, int z, boolean exposed) {
    int size = patches.getOrDefault(label, patch);
    double own = size == PackDraft.WHOLE ? 0 : part(patchAt(size, file, x, y, z).spot, 1);
    // Every window goes by how worn the building is, and none sooner for being damp.
    return new Turn(own, label.equals(LIGHT) ? 1 : exposed ? 1 / (1 + lead) : 1 + lead);
  }

  /**
   * When a spot changes, all the way from new to gone.
   *
   * @param at from 0 for at the first bit of wear to 1 for last of all
   * @param pace below 1 for one that is ahead of the rest, as where it's damp, and over 1 for one
   *     that is behind
   */
  public record Turn(double at, double pace) implements Comparable<Turn> {
    /** How worn everything is by then, from 0 to 1. */
    private double worn(double curve) {
      return Math.pow(at, 1 / (curve * pace));
    }

    @Override
    public int compareTo(Turn other) {
      return Comparator.comparingDouble(Turn::pace).thenComparingDouble(Turn::at).compare(this, other);
    }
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
