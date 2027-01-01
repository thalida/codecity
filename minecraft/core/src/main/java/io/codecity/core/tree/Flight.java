package io.codecity.core.tree;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

/**
 * Someone's allay on its round past the trees they worked on. It spirals up around one and then
 * flies on to the closest it hasn't been to, until it has seen them all and starts over.
 *
 * @param <T> a tree
 */
public final class Flight<T> {
  /** How long before the top it may leave, if the next tree is straight ahead there. */
  private static final double EARLY = Math.PI;
  /** At how many places on the way it could leave. */
  private static final int TRIES = 64;

  /**
   * @param speed how fast it goes around a tree, in radians a second
   * @param fast how fast it flies to the next, in blocks a second
   * @param arch how high it goes on the way, as a share of how far that is
   */
  public record Rules(double speed, double fast, double arch) {}

  private final Set<T> seen = new HashSet<>();
  private T tree;
  private Spiral path;
  /** How far along its path it is, and where it leaves that. */
  private double along;
  private double leaves;
  private T next;
  private Trip trip;
  /** For how many seconds it has been on its way, or less than 0 while it is at a tree. */
  private double passed;

  /** @param along how far along the path it starts, in radians */
  public Flight(T tree, Spiral path, double along) {
    put(tree, path, along);
  }

  /** Has it go around a tree right away, wherever it was, and go on from there. */
  public void put(T tree, Spiral path, double along) {
    this.tree = tree;
    this.path = path;
    this.along = along;
    next = null;
    trip = null;
    passed = -1;
    seen.add(tree);
  }

  /** The tree it is at, or on its way from. */
  public T tree() {
    return tree;
  }

  public boolean isAtTree() {
    return passed < 0;
  }

  public Place at() {
    return isAtTree() ? path.at(along) : trip.at(passed);
  }

  /**
   * Flies on for a moment.
   *
   * @param trees all it can go to. From one that isn't among them it leaves as soon as it can
   * @param paths how it flies around one, or null if nobody knows yet
   */
  public void step(double seconds, Rules rules, Collection<T> trees, Function<T, Spiral> paths) {
    if (isAtTree()) {
      along += seconds * rules.speed;
      if (trip != null && !trees.contains(next)) trip = null;
      if (trip == null) plan(rules, trees, paths);
      if (trip == null || along < leaves) return;
      passed = (along - leaves) / rules.speed;
    } else passed += seconds;
    if (passed < trip.takes()) return;
    put(next, trip.joins(), (passed - trip.takes()) * rules.speed);
  }

  /** Finds out where it goes from here, which can take a moment to work out. */
  private void plan(Rules rules, Collection<T> trees, Function<T, Spiral> paths) {
    boolean stays = trees.isEmpty() || trees.contains(tree);
    // A closer one may still be worked out.
    boolean waits = stays && along < path.top();
    if (waits && trees.stream().anyMatch(t -> paths.apply(t) == null)) return;
    next = next(trees, paths);
    if (next == null) return;
    Spiral to = paths.apply(next);
    double first = stays ? Math.max(along, path.top() - EARLY) : along;
    double last = stays ? Math.max(first, path.top()) : first + EARLY;
    leaves = last;
    for (int i = 0; i < TRIES; i++) {
      double here = first + (last - first) * i / TRIES;
      if (ahead(to, here) > ahead(to, leaves)) leaves = here;
    }
    trip =
        Trip.between(
            path.at(leaves), path.speed(leaves).times(rules.speed), to, rules.speed, rules.fast,
            rules.arch);
  }

  /** How straight ahead another tree is for who leaves there, from -1 to 1. */
  private double ahead(Spiral to, double along) {
    return to.middle().minus(path.at(along)).along(path.speed(along));
  }

  private T next(Collection<T> trees, Function<T, Spiral> paths) {
    if (seen.containsAll(trees)) {
      seen.clear();
      seen.add(tree);
    }
    Place here = path.middle();
    T best = null;
    double least = Double.MAX_VALUE;
    for (T t : trees) {
      Spiral there = seen.contains(t) ? null : paths.apply(t);
      if (there == null) continue;
      double far = there.middle().minus(here).length();
      if (far >= least) continue;
      least = far;
      best = t;
    }
    return best;
  }
}
