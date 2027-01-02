package io.codecity.core.layout;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.Fixtures;
import io.codecity.core.facts.RepoPath;
import io.codecity.core.scan.Manifest;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Every street runs on past the last thing on it, so there is room before the wall there. */
class StreetEndTest {
  private static final LayoutSettings S = SettingsLoader.worldLayout();

  @ParameterizedTest
  @ValueSource(strings = {"edge-files", "weighted-200", "nested-600"})
  void everyStreetRunsOnPastItsLastThing(String name) {
    Manifest m = Fixtures.manifest(name);
    CityLayout city =
        LayoutEngine.layout(
            m, Fixtures.facts(m), S, SettingsLoader.worldPlaza(), dir -> 0);
    assertFalse(city.streets().isEmpty());
    for (PlacedStreet s : city.streets()) {
      if (s.dir().children().isEmpty()) continue;
      List<Rect> on = new ArrayList<>();
      for (PlacedBuilding b : city.buildings())
        if (isIn(b.file().path(), s)) on.add(b.rect());
      for (PlacedStreet o : city.streets())
        if (!o.root() && isIn(o.dir().path(), s)) on.add(o.rect());
      double low = end(s, s.rect(), -1);
      double high = end(s, s.rect(), 1);
      double before = on.stream().mapToDouble(r -> end(s, r, -1)).min().orElseThrow() - low;
      double after = high - on.stream().mapToDouble(r -> end(s, r, 1)).max().orElseThrow();
      double least = s.root() ? S.rootEndPad() : S.parentJoinPad();
      // The main street starts at the plaza, where there is no wall.
      double room = s.root() ? after : Math.min(before, after);
      assertTrue(room >= least - 1e-6, s.dir().path());
    }
  }

  private static boolean isIn(String path, PlacedStreet s) {
    return s.dir().path().equals(RepoPath.above(path));
  }

  private static double end(PlacedStreet s, Rect r, int way) {
    return s.axis() == Axis.X ? r.x() + way * r.w() / 2 : r.y() + way * r.d() / 2;
  }
}
