package io.codecity.core.amount;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * Who goes first when only some of many things change. An amount says how many of them have by now,
 * and this only says which, so putting some ahead never makes it more.
 */
public final class Turns {
  private Turns() {}

  /**
   * The turn of each, from 0 for the first up to 1. Its turn has come once the amount is over that.
   *
   * @param order the lowest goes first
   * @param size how much of it all each one is, such as how many blocks
   * @param luck of each, from 0 up to 1, so that of many places with only one in half are early
   */
  public static <T> Map<T, Double> of(
      Collection<T> all, ToDoubleFunction<T> order, ToDoubleFunction<T> size,
      ToDoubleFunction<T> luck) {
    List<T> line = new ArrayList<>(all);
    line.sort(Comparator.comparingDouble(order));
    double whole = line.stream().mapToDouble(size).sum();
    Map<T, Double> out = new IdentityHashMap<>();
    double before = 0;
    for (T t : line) {
      double own = size.applyAsDouble(t);
      out.put(t, (before + own * luck.applyAsDouble(t)) / whole);
      before += own;
    }
    return out;
  }
}
