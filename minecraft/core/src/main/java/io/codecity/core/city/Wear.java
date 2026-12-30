package io.codecity.core.city;

import io.codecity.core.pack.Eras;
import io.codecity.core.scan.FileNode;
import io.codecity.core.settings.PaletteSettings;
import java.time.Instant;
import java.util.List;

/**
 * How worn a building is. It wears while nobody touches its file. An edit repairs part of that, and
 * one that takes the file to a new era builds it anew.
 */
final class Wear {
  private static final double SECONDS_PER_DAY = 86400;

  private Wear() {}

  /** From 0 for new to nearly 100. A file git knows nothing about goes by its date. */
  static double of(FileNode file, Eras eras, Instant now, PaletteSettings settings) {
    double all = all(file, eras, now, settings);
    // Nothing shows at first, and then it catches up at twice the pace.
    return Math.clamp(2 * (all - settings.fresh()), 0, all);
  }

  private static double all(FileNode file, Eras eras, Instant now, PaletteSettings settings) {
    if (file.workedOn().isEmpty()) {
      return 100 * (1 - BuildingColors.recency(file.modified(), now, settings.halfLifeDays()));
    }
    double days = neglect(sinceBuilt(file, eras), now, settings.repair());
    return 100 * days / (days + Math.max(1, settings.halfLifeDays()));
  }

  /** The weeks it was worked on, latest first, back to the one its building went up in. */
  private static List<Integer> sinceBuilt(FileNode file, Eras eras) {
    List<Integer> days = file.workedOn();
    int edits = file.edits() == null ? 0 : file.edits();
    int repairs = Math.max(0, edits - eras.from().get(eras.style(edits)));
    return days.subList(0, Math.min(days.size(), repairs + 1));
  }

  /** How many days of nobody touching it still show. */
  private static double neglect(List<Integer> days, Instant now, double repair) {
    double left = 0;
    for (int i = days.size() - 1; i > 0; i--) {
      left = (left + Math.max(0, days.get(i - 1) - days.get(i))) * (1 - repair);
    }
    return left + Math.max(0, now.getEpochSecond() / SECONDS_PER_DAY - days.getFirst());
  }
}
