package io.codecity.core.tree;

import io.codecity.core.tree.Orbit.Place;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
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
  private double looped;
  private T next;
  private Trip trip;
  private double passed;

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
    this.tree = tree;
    this.loop = loop;
    looped = 0;
    next = null;
    trip = null;
    seen.add(tree);
  }

  /** The tree it is at, or on its way from. */
  public T tree() {
    return tree;
  }

  public boolean isLooping() {
    return trip == null;
  }

  public Place at() {
    return trip == null ? loop.at(even) : trip.at(passed);
  }

  /**
   * Flies on for a moment.
   *
   * @param trees all it can go to
   * @param loops how it flies around one, or null if nobody knows yet
   * @param stay whether it can't leave now
   */
  public void step(
      double seconds, Rules rules, Collection<T> trees, Function<T, Loop> loops, boolean stay) {
    if (trip != null) {
      passed += seconds;
      if (passed < trip.takes()) return;
      even = trip.joins() + (passed - trip.takes()) * rules.speed;
      arrive(next, loops.apply(next));
      return;
    }
    even += seconds * rules.speed;
    looped += seconds * rules.speed / (2 * Math.PI);
    if (stay || looped < rules.stays) return;
    if (next == null) next = next(trees, loops);
    Loop to = next == null ? null : loops.apply(next);
    if (to == null) {
      // Nowhere to go, so it looks again after a while.
      next = null;
      looped = 0;
      return;
    }
    Place out = loop.speed(even).times(rules.speed);
    // One more loop has every direction in it, but for a tree right above or below.
    if (to.orbit().middle().minus(at()).along(out) < AHEAD && looped < rules.stays + 1) return;
    trip = Trip.between(at(), out, to, rules.speed, rules.fast, rules.arch);
    passed = 0;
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
