package io.codecity.core.city;

import io.codecity.core.pack.Eras;
import io.codecity.core.scan.FileNode;
import io.codecity.core.settings.Aging;
import io.codecity.core.settings.PaletteSettings;
import java.time.Instant;
import java.util.List;

/**
 * How worn a building is. It wears while nobody touches its file. An edit repairs part of that, and
 * one that takes the file to a new era builds it anew.
 */
public final class Wear {
  private static final double SECONDS_PER_DAY = 86400;
  /** For a file without any date. */
  private static final double UNKNOWN = 50;

  private Wear() {}

  /** From 0 for new to 100. A file git knows nothing about goes by its date. */
  static double of(FileNode file, Eras eras, Instant now, PaletteSettings settings) {
    double all = all(file, eras, now, settings);
    // Nothing shows at first, and then it catches up at twice the pace.
    return Math.clamp(2 * (all - settings.fresh()), 0, all);
  }

  /** How many days a file was left alone if it looks this worn, the other way around. */
  public static double alone(double worn, PaletteSettings settings) {
    if (worn <= 0) return 0;
    return settings.aging().days(Math.max(worn, worn / 2 + settings.fresh()) / 100);
  }

  private static double all(FileNode file, Eras eras, Instant now, PaletteSettings settings) {
    Aging aging = settings.aging();
    if (!file.workedOn().isEmpty()) return 100 * left(sinceBuilt(file, eras), now, aging);
    Instant edited = BuildingColors.date(file.modified());
    return edited == null ? UNKNOWN : 100 * aging.worn(days(edited.getEpochSecond(), now));
  }

  private static double days(long since, Instant now) {
    return Math.max(0, now.getEpochSecond() - since) / SECONDS_PER_DAY;
  }

  /** The weeks it was worked on, latest first, back to the one its building went up in. */
  private static List<Integer> sinceBuilt(FileNode file, Eras eras) {
    List<Integer> days = file.workedOn();
    int edits = file.edits() == null ? 0 : file.edits();
    int repairs = Math.max(0, edits - eras.from().get(eras.style(edits)));
    return days.subList(0, Math.min(days.size(), repairs + 1));
  }

  /** How worn it is now, after what every edit since took off. */
  private static double left(List<Integer> days, Instant now, Aging aging) {
    double worn = 0;
    for (int i = days.size() - 1; i > 0; i--)
      worn = aging.repaired(on(worn, Math.max(0, days.get(i - 1) - days.get(i)), aging));
    return on(worn, days((long) (days.getFirst() * SECONDS_PER_DAY), now), aging);
  }

  /** Something repaired goes on as if it had only ever been left alone until it was this worn. */
  private static double on(double worn, double days, Aging aging) {
    return aging.worn(aging.days(worn) + days);
  }
}
