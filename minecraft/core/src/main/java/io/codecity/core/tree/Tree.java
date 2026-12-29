package io.codecity.core.tree;

import io.codecity.core.layout.Axis;
import io.codecity.core.layout.Facing;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * One tree, grown the way builders shape them by hand: a bent trunk first, then branches off it, then
 * a bunch of leaves at the end of every branch, with room to see the sky between the bunches.
 */
public final class Tree {
  /** So branches one after another point well away from each other, as on real plants. */
  private static final double GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));

  private static final int[][] SIDES = {
    {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
  };

  /** Where a block goes, counted from the middle of the trunk on the ground. */
  public record Spot(int x, int y, int z) {}

  /** Wood lying along an axis, where null is upright, or leaves, or what lights them up. */
  public sealed interface Part {
    record Wood(Axis along) implements Part {}

    /** @param light from 0, under a bunch, to 1, on top of it */
    record Leaves(double light) implements Part {}

    /** A light nobody sees, only what it shines on. */
    record Light() implements Part {}

    record Lamp() implements Part {}

    /** @param tip whether it is the lowest one of those hanging together */
    record Berries(boolean tip) implements Part {}

    /** @param on the side of it that has the bark */
    record Lichen(Facing on) implements Part {}
  }

  private record Point(double x, double y, double z) {
    Point plus(double dx, double dy, double dz) {
      return new Point(x + dx, y + dy, z + dz);
    }

    Point towards(Point o, double t) {
      return new Point(x + (o.x - x) * t, y + (o.y - y) * t, z + (o.z - z) * t);
    }

    Spot spot() {
      return new Spot((int) Math.floor(x + 0.5), (int) Math.floor(y), (int) Math.floor(z + 0.5));
    }
  }

  private final Map<Spot, Part> parts = new HashMap<>();
  private final List<Point> bunches = new ArrayList<>();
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
    double top = height - bunch;
    int limbs = (int) Math.max(3, Math.round(2 + height * form.limbsPerBlock()));
    double turn = random.nextDouble(2 * Math.PI);
    for (double y = 0; y <= top; y += 0.5) disc(trunk(y, way, phase), thick(y));
    roots();
    for (int n = 0; n < limbs; n++) {
      double up = (n + random.nextDouble(0.2, 0.8)) / limbs;
      turn += GOLDEN_ANGLE + random.nextDouble(-0.35, 0.35);
      double y = height * (form.bare() + (0.9 - form.bare()) * up);
      limb(trunk(Math.min(y, top), way, phase), turn, up);
    }
    bunches.add(trunk(top, way, phase));
    for (Point p : bunches) leaves(p);
    dropLoose();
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
  private void roots() {
    double foot = thick(0);
    if (foot < 1) return;
    int many = 4 + random.nextInt(2);
    double turn = random.nextDouble(2 * Math.PI);
    for (int n = 0; n < many; n++) {
      double way = turn + 2 * Math.PI * n / many + random.nextDouble(-0.3, 0.3);
      double far = foot * (1 + form.roots() * random.nextDouble(0.5, 1));
      double high = foot * random.nextDouble(0.7, 1.3);
      Point from = new Point(Math.cos(way) * foot * 0.6, high, Math.sin(way) * foot * 0.6);
      Point bend = new Point(Math.cos(way) * foot * 1.1, 0.4, Math.sin(way) * foot * 1.1);
      branch(from, bend, new Point(Math.cos(way) * far, -0.5, Math.sin(way) * far));
    }
  }

  /** @param up from 0, the lowest big branch, to 1, the highest */
  private void limb(Point from, double way, double up) {
    // Widest a little under the middle of the crown.
    double spread = Math.sin(Math.PI * (0.32 + 0.58 * up));
    double far = Math.max(1.5, reach * spread * random.nextDouble(0.8, 1) - bunch * 0.8);
    double climb = far * Math.tan(Math.toRadians(form.rise() * random.nextDouble(0.7, 1.3)));
    double high = Math.min(height - bunch * 0.7, from.y + climb);
    Point tip = new Point(from.x + Math.cos(way) * far, high, from.z + Math.sin(way) * far);
    double aside = far * form.twist() * random.nextDouble(-5, 5);
    Point bend =
        from.towards(tip, 0.55)
            .plus(-Math.sin(way) * aside, -climb * 0.25, Math.cos(way) * aside);
    branch(from, bend, tip);
    bunches.add(tip);
    if (far < bunch * 1.6) return;
    double side = random.nextBoolean() ? 1 : -1;
    for (double t : new double[] {0.5, 0.75}) {
      double off = way + side * random.nextDouble(0.6, 1.1);
      side = -side;
      Point fork = along(from, bend, tip, t);
      double more = far * random.nextDouble(0.35, 0.5);
      Point end =
          fork.plus(Math.cos(off) * more, more * random.nextDouble(0.1, 0.6), Math.sin(off) * more);
      end = new Point(end.x, Math.min(end.y, height - bunch * 0.7), end.z);
      branch(fork, fork.towards(end, 0.5), end);
      bunches.add(end);
    }
  }

  private static Point along(Point a, Point bend, Point b, double t) {
    return a.towards(bend, t).towards(bend.towards(b, t), t);
  }

  /** One block thick, lying the way it runs. */
  private void branch(Point a, Point bend, Point b) {
    double far = Math.abs(a.x - b.x) + Math.abs(a.y - b.y) + Math.abs(a.z - b.z);
    double step = 0.5 / Math.max(1, far);
    Point was = a;
    for (double t = 0; t <= 1; t += step) {
      Point now = along(a, bend, b, t);
      double x = Math.abs(now.x - was.x);
      double y = Math.abs(now.y - was.y);
      double z = Math.abs(now.z - was.z);
      parts.putIfAbsent(
          now.spot(), new Part.Wood(y >= x && y >= z ? null : x >= z ? Axis.X : Axis.Y));
      was = now;
    }
  }

  /** Round on top, flatter underneath and uneven all over. */
  private void leaves(Point at) {
    double wide = bunch * random.nextDouble(0.8, 1.2);
    double high = wide * 0.8;
    int out = (int) Math.ceil(wide);
    for (int x = -out; x <= out; x++)
      for (int y = -out; y <= out; y++)
        for (int z = -out; z <= out; z++) {
          double tall = y < 0 ? Math.max(1.5, high * 0.5) : high;
          double d = Math.sqrt((x * x + z * z) / (wide * wide) + y * y / (tall * tall));
          Spot s = at.plus(x, y, z).spot();
          if (s.y() < 1 || s.y() > height || d > 1 - form.ragged() * noise(s)) continue;
          double light = Math.clamp(0.5 + 0.5 * y / high + 0.3 * (noise(s) - 0.5), 0, 1);
          parts.merge(s, new Part.Leaves(light), Tree::lighter);
        }
  }

  private static Part lighter(Part a, Part b) {
    return a instanceof Part.Leaves x && b instanceof Part.Leaves y && y.light() > x.light() ? b : a;
  }

  /** From 0 to 1, the same for the same block of the same tree. */
  private double noise(Spot s) {
    return noise(seed, s);
  }

  static double noise(long seed, Spot s) {
    return new SplittableRandom(seed ^ (s.x() * 73_856_093L ^ s.y() * 19_349_663L ^ s.z() * 83_492_791L))
        .nextDouble();
  }
}
