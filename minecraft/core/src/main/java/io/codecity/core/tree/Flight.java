package io.codecity.core.tree;

import io.codecity.core.tree.Orbit.Place;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.DoubleFunction;
import java.util.function.Function;

/**
 * Someone's allay on its round past the trees they worked on. It circles one for a while and then
 * flies on to the closest it hasn't been to, until it has seen them all and starts over.
 *
 * @param <T> a tree
 */
public final class Flight<T> {
  /** How straight ahead the next tree has to be before it leaves. */
  private static final double AHEAD = 0.8;
  private static final double TURN = 2 * Math.PI;
  /** At how many places on a loop it could leave. */
  private static final int TRIES = 128;

  /**
   * @param speed how fast loops go, in radians a second
   * @param stays how many loops it flies around a tree
   * @param fast how fast it flies to the next, in blocks a second
   * @param arch how high it goes on the way, as a share of how far that is
   */
  public record Rules(double speed, double stays, double fast, double arch) {}

  private final Set<T> seen = new HashSet<>();
  private T tree;
  private Loop loop;
  private double even;
  /** Where on its loop it came, and where it is done or looks for another tree again. */
  private double came;
  private double done;
  private T next;
  private double leaves;
  private Trip trip;
  /** For how many seconds it has been on its way, or less than 0 while it circles. */
  private double passed;
  private T last;
  private Trip before;

  /** @param even where on its loop it starts, in radians */
  public Flight(T tree, Loop loop, double even) {
    put(tree, loop, even);
  }

  /** Has it circle a tree right away, wherever it was, and go on from there. */
  public void put(T tree, Loop loop, double even) {
    this.even = even;
    arrive(tree, loop);
  }

  private void arrive(T tree, Loop loop) {
    last = this.tree;
    before = trip;
    this.tree = tree;
    this.loop = loop;
    came = even;
    done = 0;
    next = null;
    trip = null;
    passed = -1;
    seen.add(tree);
  }

  /** The tree it is at, or on its way from. */
  public T tree() {
    return tree;
  }

  public boolean isLooping() {
    return passed < 0;
  }

  public Place at() {
    return isLooping() ? loop.at(even) : trip.at(passed);
  }

  /**
   * How it goes on from a tree it is at or just was, from 0, where it leaves its loop, to 1, where
   * it joins the next. Null while that isn't known.
   */
  public DoubleFunction<Place> way(T from) {
    Trip way = from.equals(tree) ? trip : from.equals(last) ? before : null;
    return way == null ? null : t -> way.at(t * way.takes());
  }

  /**
   * Flies on for a moment.
   *
   * @param trees all it can go to
   * @param loops how it flies around one, or null if nobody knows yet
   */
  public void step(double seconds, Rules rules, Collection<T> trees, Function<T, Loop> loops) {
    if (isLooping()) {
      even += seconds * rules.speed;
      if (trip == null) plan(rules, trees, loops);
      if (trip == null || even < leaves) return;
      passed = (even - leaves) / rules.speed;
    } else passed += seconds;
    if (passed < trip.takes()) return;
    even = trip.joins() + (passed - trip.takes()) * rules.speed;
    arrive(next, loops.apply(next));
  }

  /** Finds out where it goes from here as soon as it can, so its whole way can be shown. */
  private void plan(Rules rules, Collection<T> trees, Function<T, Loop> loops) {
    done = Math.max(done, came + rules.stays * TURN);
    boolean over = even >= done;
    // A closer one may still be worked out.
    if (!over && trees.stream().anyMatch(t -> loops.apply(t) == null)) return;
    next = next(trees, loops);
    if (next == null) {
      // Nowhere to go, so it looks again after a while.
      if (over) done = even + TURN;
      return;
    }
    Loop to = loops.apply(next);
    leaves = Math.max(even, done);
    // One more loop has every direction in it, but for a tree right above or below.
    double latest = leaves + TURN;
    while (leaves < latest && ahead(to) < AHEAD) leaves += TURN / TRIES;
    trip =
        Trip.between(
            loop.at(leaves), loop.speed(leaves).times(rules.speed), to, rules.speed, rules.fast,
            rules.arch);
  }

  /** How straight ahead another tree is where it would leave, from -1 to 1. */
  private double ahead(Loop to) {
    return to.orbit().middle().minus(loop.at(leaves)).along(loop.speed(leaves));
  }

  private T next(Collection<T> trees, Function<T, Loop> loops) {
    if (seen.containsAll(trees)) {
      seen.clear();
      seen.add(tree);
    }
    Place here = loop.orbit().middle();
    T best = null;
    double least = Double.MAX_VALUE;
    for (T t : trees) {
      Loop there = seen.contains(t) ? null : loops.apply(t);
      if (there == null) continue;
      double far = there.orbit().middle().minus(here).length();
      if (far >= least) continue;
      least = far;
      best = t;
    }
    return best;
  }
}
