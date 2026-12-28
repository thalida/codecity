package io.codecity.core.pack;

import io.codecity.core.city.NaturalBreaks;
import io.codecity.core.city.NaturalBreaks.Group;
import io.codecity.core.pack.PackDraft.Ages;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Which style a file gets, from when it was created. Files made in one burst of work share a style,
 * two bursts never do, and a later burst always gets a newer one.
 */
public final class Eras {
  private final List<Group> bursts;
  private final int[] styles;
  private final int usual;
  private final long[] sorted;

  /**
   * @param created the day each file was made, or null where nobody knows
   * @param ages what each style is for, oldest style first; there has to be one
   */
  public Eras(Collection<Long> created, List<Ages> ages) {
    List<Long> days = created.stream().filter(Objects::nonNull).toList();
    bursts = NaturalBreaks.of(days, ages.size());
    sorted = days.stream().mapToLong(d -> d).sorted().toArray();
    styles = new int[bursts.size()];
    double[] middle = new double[bursts.size()];
    for (int i = 0; i < middle.length; i++) {
      Group b = bursts.get(i);
      middle[i] =
          days.stream()
              .filter(d -> d >= b.firstDay() && d <= b.lastDay())
              .mapToLong(d -> d)
              .average()
              .orElseThrow();
    }
    for (int i = 0; i < styles.length; i++) {
      double newest = middle[middle.length - 1];
      double age = middle.length == 1 ? 0 : 100 * (newest - middle[i]) / (newest - middle[0]);
      int fits = 0;
      while (fits < ages.size() - 1 && ages.get(fits).from() > age) fits++;
      // Later than the burst before, with enough styles left over for the ones after.
      int first = i == 0 ? 0 : styles[i - 1] + 1;
      styles[i] = Math.clamp(fits, first, ages.size() - styles.length + i);
    }
    usual =
        bursts.stream()
            .max(Comparator.comparingInt(Group::count))
            .map(b -> styles[bursts.indexOf(b)])
            .orElse(ages.size() - 1);
  }

  /**
   * Where a file comes among those of its own burst: 0 for the newest, 100 for the oldest, and the
   * middle where nobody knows.
   */
  public double part(Long created) {
    if (created == null) return 50;
    for (Group b : bursts) {
      if (created > b.lastDay()) continue;
      double newer = Arrays.stream(sorted).filter(d -> d > created && d <= b.lastDay()).count();
      double same = Arrays.stream(sorted).filter(d -> d == created).count();
      return 100 * (newer + same / 2) / b.count();
    }
    return 50;
  }

  /** The place in the list of the style for a file, or the most common one without a date. */
  public int style(Long created) {
    if (created == null) return usual;
    for (int i = 0; i < styles.length; i++)
      if (created <= bursts.get(i).lastDay()) return styles[i];
    return usual;
  }
}
