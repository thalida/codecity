package io.codecity.core.city;

import io.codecity.core.pack.Eras;
import io.codecity.core.scan.FileNode;
import io.codecity.core.settings.Aging;
import io.codecity.core.settings.PaletteSettings;
import io.codecity.core.settings.SettingsLoader;
import java.time.Instant;
import java.util.List;

/**
 * How worn a building is. It wears while nobody touches its file. An edit repairs part of that, and
 * one that takes the file to a new era builds it anew.
 */
public final class Wear {
  private static final double SECONDS_PER_DAY = 86400;

  private Wear() {}

  /** From 0 for new to 100. A file git knows nothing about goes by its date. */
  static double of(FileNode file, Eras eras, Instant now, PaletteSettings settings) {
    Aging aging = settings.aging();
    if (!file.workedOn().isEmpty()) return 100 * left(sinceBuilt(file, eras), now, aging);
    Instant edited = BuildingColors.date(file.modified());
    if (edited == null) return SettingsLoader.wornWithoutDate();
    return 100 * aging.worn(days(edited.getEpochSecond(), now));
  }

  /** How many days a file was left alone if it looks this worn, the other way around. */
  public static double alone(double worn, PaletteSettings settings) {
    return worn <= 0 ? 0 : settings.aging().days(worn / 100);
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
