package io.codecity.core.tree;

import io.codecity.core.layout.Axis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.DoubleFunction;

/**
 * One tree, grown the way builders shape them by hand: the outline of its crown first, then a bent
 * trunk, branches that reach that outline, and a bunch of leaves at the end of every branch.
 */
public final class Tree {
  /** So branches one after another point well away from each other, as on real plants. */
  private static final double GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));

  /** How many of the eight layers in a block snow on a tree can get. */
  private static final int DEEPEST = 3;

  /** How far out the tips of several trunks are, as a share of the crown, and how unlike in height. */
  private static final double OUTWARD = 0.5;
  private static final double LOWER = 0.09;

  private static final int[][] SIDES = {
    {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
  };

  /** Where a block goes, counted from the middle of the trunk on the ground. */
  public record Spot(int x, int y, int z) {}

  /** Wood lying along an axis, where null is upright, or leaves, or the snow on them. */
  public sealed interface Part {
    record Wood(Axis along) implements Part {}

    record Leaves() implements Part {}

    /** @param thick how many of the eight layers that fill a block */
    record Snow(int thick) implements Part {}
  }

  private record Point(double x, double y, double z) {
    Point plus(double dx, double dy, double dz) {
      return new Point(x + dx, y + dy, z + dz);
    }

    Point towards(Point o, double t) {
      return new Point(x + (o.x - x) * t, y + (o.y - y) * t, z + (o.z - z) * t);
    }

    /** How many blocks apart, one direction after the other. */
    double far(Point o) {
      return Math.abs(x - o.x) + Math.abs(y - o.y) + Math.abs(z - o.z);
    }

    Spot spot() {
      return new Spot((int) Math.floor(x + 0.5), (int) Math.floor(y), (int) Math.floor(z + 0.5));
    }
  }

  /** @param size from its middle to its edge */
  private record Bunch(Point at, double size) {}

  private final Map<Spot, Part> parts = new HashMap<>();
  private final List<Bunch> bunches = new ArrayList<>();
  private final SplittableRandom random;
  private final TreeForm form;
  private final long seed;
  private final double height;
  private final double reach;
  private final double bunch;

  private Tree(long seed, double height, double width, TreeForm form) {
    this.seed = seed;
    this.random = new SplittableRandom(seed);
    this.form = form;
    this.height = height;
    this.reach = width / 2;
    this.bunch = Math.max(1.6, width * form.clump() / 2);
  }

  /** The same seed always grows the same tree, and keeps its character at another size. */
  public static Map<Spot, Part> grow(long seed, double height, double width, TreeForm form) {
    Tree tree = new Tree(seed, height, width, form);
    tree.grow();
    return tree.parts;
  }

  /** About how far from the foot of its trunk a tree's leaves get. */
  public static double reach(double height, double width, TreeForm form) {
    return width / 2 + form.lean() * height / 2;
  }

  /** How far from the foot of its trunk any of its blocks can be. */
  public static double farthest(double height, double width, TreeForm form) {
    double drift = (form.lean() + form.twist()) * height * 1.3;
    double roots = height * form.trunk() * (1 + form.roots());
    return Math.max(width / 2 + drift, roots) + 2;
  }

  private void grow() {
    double way = random.nextDouble(2 * Math.PI);
    double phase = random.nextDouble(2 * Math.PI);
    if (form.layers() > 0) layered(way, phase);
    else branched(way, phase);
    drape();
    dropLoose();
    snow();
  }

  /** An evergreen: skirts of branches, each narrower than the one under it, with trunk between. */
  private void layered(double way, double phase) {
    double top = height - 2;
    trunks(top, way, phase);
    roots(way, phase);
    double base = height * form.bare();
    int many = (int) Math.max(2, Math.round((height - base) * form.layers()));
    double each = (height - base) / many;
    for (int n = 0; n < many; n++) {
      double y = base + each * n;
      boolean last = n == many - 1;
      double wide = Math.max(1.6, reach * outline((double) n / many));
      for (int s = 0; s < form.stems(); s++) {
        int stem = s;
        double own = wide * (1 - apart(y) / reach);
        double high = last ? top(height, s) - y : each * 0.8;
        skirt(up -> stem(stem, y + up, way, phase), Math.max(1.6, own), Math.max(1, high));
      }
    }
  }

  /**
   * One cone of branches, with a wavy edge that hangs down by the form's rise.
   *
   * @param trunk where its middle is, so many blocks over its foot
   */
  private void skirt(DoubleFunction<Point> trunk, double wide, double high) {
    double hang = Math.tan(Math.toRadians(form.rise()));
    int points = (int) Math.max(5, Math.round(wide * 1.2));
    double turn = random.nextDouble(2 * Math.PI);
    int out = (int) Math.ceil(wide);
    int down = (int) Math.ceil(Math.abs(hang) * wide) + 1;
    for (int x = -out; x <= out; x++)
      for (int z = -out; z <= out; z++) {
        double far = Math.hypot(x, z);
        double wave = 0.5 + 0.5 * Math.sin(points * Math.atan2(z, x) + turn);
        double edge = wide * (1 - form.ragged() * wave);
        if (far > edge) continue;
        double tall = high * (1 - far / edge) + 1;
        for (int y = -down; y <= high + 1; y++) {
          double up = y - hang * far;
          Spot s = trunk.apply(Math.max(0, y)).plus(x, Math.min(0, y), z).spot();
          if (up < 0 || up > tall || s.y() < 1 || s.y() > height) continue;
          parts.putIfAbsent(s, new Part.Leaves());
        }
      }
  }

  /** On leaves the sky can see, in drifts a few blocks wide. */
  private void snow() {
    if (form.snow() == 0) return;
    Map<Spot, Integer> tops = new HashMap<>();
    for (Spot s : parts.keySet()) tops.merge(new Spot(s.x(), 0, s.z()), s.y(), Math::max);
    tops.forEach(
        (column, y) -> {
          Spot over = new Spot(column.x(), y + 1, column.z());
          Part under = parts.get(new Spot(column.x(), y, column.z()));
          if (!(under instanceof Part.Leaves) || over.y() > height) return;
          double drift = noise(new Spot(over.x() >> 2, over.y() >> 2, over.z() >> 2));
          if (drift < form.snow())
            parts.put(over, new Part.Snow(1 + (int) ((form.snow() - drift) * DEEPEST)));
        });
  }

  private void branched(double way, double phase) {
    double top = height - Math.max(1.2, bunch * (0.55 + 0.45 * outline(1)) * form.flat());
    int limbs = (int) Math.max(3, Math.round(2 + height * form.limbsPerBlock()));
    double turn = random.nextDouble(2 * Math.PI);
    trunks(top, way, phase);
    roots(way, phase);
    double base = height * form.bare();
    for (int n = 0; n < limbs; n++) {
      double up = (n + random.nextDouble(0.2, 0.8)) / limbs;
      turn += GOLDEN_ANGLE + random.nextDouble(-0.35, 0.35);
      double wide = outline(up);
      double size = bunch * (0.55 + 0.45 * wide);
      double far = Math.max(1, reach * wide * random.nextDouble(0.85, 1) - size * 0.8);
      double high = base + (top - base) * up;
      // Branches leave the trunk low enough to climb to where their leaves are.
      double climb = far * Math.tan(Math.toRadians(form.rise() * random.nextDouble(0.7, 1.3)));
      double from = Math.clamp(high - climb, Math.min(base * 0.7, top), top);
      int stem = nearest(turn, way);
      Point foot = stem(stem, Math.min(from, top(top, stem)), way, phase);
      if (up < form.dead()) stump(foot, turn, far, high);
      else limb(foot, trunk(from, way, phase), turn, far, high, size);
    }
    for (int s = 0; s < form.stems(); s++)
      bunches.add(
          new Bunch(stem(s, top(top, s), way, phase), bunch * (0.55 + 0.45 * outline(1))));
    for (Bunch b : bunches) leaves(b);
  }

  /** Leaves out the odd one that hangs on to nothing. */
  private void dropLoose() {
    Deque<Spot> next = new ArrayDeque<>();
    Set<Spot> held = new HashSet<>();
    parts.forEach(
        (s, p) -> {
          if (p instanceof Part.Wood) next.add(s);
        });
    held.addAll(next);
    while (!next.isEmpty()) {
      Spot at = next.remove();
      for (int[] to : SIDES) {
        Spot beside = new Spot(at.x + to[0], at.y + to[1], at.z + to[2]);
        if (parts.containsKey(beside) && held.add(beside)) next.add(beside);
      }
    }
    parts.keySet().retainAll(held);
  }

  /** Leans more the higher it gets, and winds once around on the way. */
  private Point trunk(double y, double way, double phase) {
    double t = y / height;
    double lean = form.lean() * height * Math.pow(t, 1.6);
    double wind = form.twist() * height * Math.sin(Math.PI * Math.min(1, t * 1.1));
    double turn = phase + t * 2 * Math.PI;
    return new Point(
        Math.cos(way) * lean + Math.cos(turn) * wind, y, Math.sin(way) * lean + Math.sin(turn) * wind);
  }

  /** Every trunk, each up to a height of its own. */
  private void trunks(double top, double way, double phase) {
    for (int s = 0; s < form.stems(); s++) {
      // Those of a tree with many are thinner, as they share what feeds them.
      for (double y = 0; y <= top(top, s); y += 0.5) {
        double share = y < parts() ? 1 : 1.1 / Math.sqrt(form.stems());
        disc(stem(s, y, way, phase), thick(y) * Math.min(1, share));
      }
    }
  }

  private double top(double top, int stem) {
    return top * (1 - LOWER * stem);
  }

  /** How high up the trunks part. */
  private double parts() {
    return height * form.bare() * form.split();
  }

  /** How far from the middle of them all each of several trunks is. */
  private double apart(double y) {
    if (form.stems() == 1 || y <= parts()) return 0;
    return reach * OUTWARD * Math.pow((y - parts()) / (height - parts()), 0.75);
  }

  private static double way(int stem, int stems, double way) {
    return way + 2 * Math.PI * (stem + 0.5) / stems;
  }

  private Point stem(int stem, double y, double way, double phase) {
    double to = way(stem, form.stems(), way);
    return trunk(y, way, phase).plus(Math.cos(to) * apart(y), 0, Math.sin(to) * apart(y));
  }

  /** The trunk on the side a branch grows to. */
  private int nearest(double turn, double way) {
    int best = 0;
    for (int s = 1; s < form.stems(); s++)
      if (Math.cos(turn - way(s, form.stems(), way)) > Math.cos(turn - way(best, form.stems(), way)))
        best = s;
    return best;
  }

  /** From the middle of the trunk to its bark. */
  private double thick(double y) {
    double t = y / height;
    double foot = Math.pow(Math.max(0, 1 - t / 0.16), 2) * 0.45;
    return height * form.trunk() / 2 * (1 - 0.75 * t + foot);
  }

  private void disc(Point at, double thick) {
    int out = (int) Math.ceil(thick);
    for (int x = -out; x <= out; x++)
      for (int z = -out; z <= out; z++)
        if (x * x + z * z <= thick * thick || x == 0 && z == 0)
          parts.put(at.plus(x, 0, z).spot(), new Part.Wood(null));
  }

  /** Only a trunk wider than a block has any that show. */
  private void roots(double lean, double phase) {
    double foot = thick(0);
    if (foot < 1) return;
    int many = 4 + random.nextInt(2);
    double turn = random.nextDouble(2 * Math.PI);
    for (int n = 0; n < many; n++) {
      double way = turn + 2 * Math.PI * n / many + random.nextDouble(-0.3, 0.3);
      double far = foot * (1 + form.roots() * random.nextDouble(0.5, 1));
      double high = foot * random.nextDouble(0.7, 1.3);
      Point from =
          trunk(high, lean, phase).plus(Math.cos(way) * foot * 0.6, 0, Math.sin(way) * foot * 0.6);
      Point bend = new Point(Math.cos(way) * foot * 1.1, 0.4, Math.sin(way) * foot * 1.1);
      branch(from, bend, new Point(Math.cos(way) * far, -0.5, Math.sin(way) * far), 0);
    }
  }

  /**
   * How wide the crown is, as a share of where it is widest.
   *
   * @param up from 0, its foot, to 1, its top
   */
  private double outline(double up) {
    double widest = form.widest();
    if (up < widest) return 0.6 + 0.4 * up / widest;
    double t = widest == 1 ? 0 : (up - widest) / (1 - widest);
    return Math.max(0.15, Math.pow(1 - Math.pow(t, form.round()), 1 / form.round()));
  }

  /** What is left of a branch that died. */
  private void stump(Point from, double way, double far, double high) {
    double out = thick(from.y) + far * random.nextDouble(0.25, 0.5);
    Point tip =
        new Point(from.x + Math.cos(way) * out, (from.y + high) / 2, from.z + Math.sin(way) * out);
    branch(from, from.towards(tip, 0.5), tip, 0);
  }

  /** @param middle of the whole tree where the branch starts, which its crown is around */
  private void limb(Point from, Point middle, double way, double far, double high, double size) {
    Point tip = new Point(middle.x + Math.cos(way) * far, high, middle.z + Math.sin(way) * far);
    double aside = far * form.twist() * random.nextDouble(-5, 5);
    Point bend =
        from.towards(tip, 0.55)
            .plus(-Math.sin(way) * aside, (from.y - high) * 0.2, Math.cos(way) * aside);
    branch(from, bend, tip, thick(from.y) * 0.6);
    bunches.add(new Bunch(tip, size));
    if (far < size * 1.4) return;
    double side = random.nextBoolean() ? 1 : -1;
    for (double t : new double[] {0.45, 0.75}) {
      double off = way + side * random.nextDouble(0.6, 1.1);
      side = -side;
      Point fork = along(from, bend, tip, t);
      double more = far * random.nextDouble(0.35, 0.5);
      double end = Math.min(height - size * form.flat(), Math.max(fork.y, high) - random.nextDouble(size * 0.5));
      Point to = new Point(fork.x + Math.cos(off) * more, end, fork.z + Math.sin(off) * more);
      branch(fork, fork.towards(to, 0.5), to, 0);
      bunches.add(new Bunch(to, size * random.nextDouble(0.75, 1)));
    }
  }

  private static Point along(Point a, Point bend, Point b, double t) {
    return a.towards(bend, t).towards(bend.towards(b, t), t);
  }

  /** @param thick from its middle to its bark where it starts, down to one block at its end */
  private void branch(Point a, Point bend, Point b, double thick) {
    // By way of its bend, as one that curves a lot is much longer than it is far.
    double step = 0.5 / Math.max(1, a.far(bend) + bend.far(b));
    Point was = a;
    for (double t = 0; t <= 1; t += step) {
      Point now = along(a, bend, b, t);
      double x = Math.abs(now.x - was.x);
      double y = Math.abs(now.y - was.y);
      double z = Math.abs(now.z - was.z);
      Part wood = new Part.Wood(y >= x && y >= z ? null : x >= z ? Axis.X : Axis.Y);
      double r = thick * (1 - t);
      int out = r < 0.8 ? 0 : (int) Math.ceil(r);
      for (int i = -out; i <= out; i++)
        for (int j = -out; j <= out; j++)
          for (int k = -out; k <= out; k++)
            if (i * i + j * j + k * k <= r * r || out == 0)
              parts.putIfAbsent(now.plus(i, j, k).spot(), wood);
      was = now;
    }
  }

  /** Round on top, flatter underneath and uneven all over. */
  private void leaves(Bunch b) {
    double wide = Math.max(1.5, b.size * random.nextDouble(0.85, 1.15));
    double high = Math.max(1.2, wide * form.flat());
    int out = (int) Math.ceil(wide);
    for (int x = -out; x <= out; x++)
      for (int y = -out; y <= out; y++)
        for (int z = -out; z <= out; z++) {
          double tall = y < 0 ? Math.max(1.1, high * 0.5) : high;
          double d = Math.sqrt((x * x + z * z) / (wide * wide) + y * y / (tall * tall));
          Spot s = b.at.plus(x, y, z).spot();
          if (s.y() < 1 || s.y() > height || d > 1 - form.ragged() * noise(s)) continue;
          parts.putIfAbsent(s, new Part.Leaves());
        }
  }

  /** Strands of leaves that hang from the underside of the crown, longest at its edge. */
  private void drape() {
    if (form.drape() == 0) return;
    List<Spot> under = new ArrayList<>();
    parts.forEach(
        (s, p) -> {
          if (p instanceof Part.Leaves && !parts.containsKey(new Spot(s.x(), s.y() - 1, s.z())))
            under.add(s);
        });
    for (Spot s : under) {
      double luck = noise(s);
      if (luck > form.strands()) continue;
      double edge = Math.min(1, Math.hypot(s.x(), s.z()) / reach);
      int far = (int) (height * form.drape() * edge * (0.4 + 0.6 * luck / form.strands()));
      for (int n = 1; n <= far && s.y() - n >= 2; n++)
        if (parts.putIfAbsent(new Spot(s.x(), s.y() - n, s.z()), new Part.Leaves()) != null) break;
    }
  }

  /** From 0 to 1, the same for the same block of the same tree. */
  private double noise(Spot s) {
    return new SplittableRandom(seed ^ (s.x() * 73_856_093L ^ s.y() * 19_349_663L ^ s.z() * 83_492_791L))
        .nextDouble();
  }
}
