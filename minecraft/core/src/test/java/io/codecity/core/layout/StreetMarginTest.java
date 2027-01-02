package io.codecity.core.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

/** Every side street, with all that's along it, keeps its distance from the rest of the city. */
class StreetMarginTest {
  private static final LayoutSettings S = SettingsLoader.worldLayout();

  private record Thing(String path, Rect rect) {
    boolean in(String dir) {
      return path.equals(dir) || path.startsWith(dir + "/");
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"edge-files", "names", "weighted-200", "nested-600"})
  void nothingComesNearAWholeStreet(String name) {
    assertTrue(S.streetMargin() > 0);
    Manifest m = Fixtures.manifest(name);
    CityLayout city = LayoutEngine.layout(
            m, Fixtures.facts(m), S, SettingsLoader.worldPlaza(), dir -> 0);
    List<Thing> things = new ArrayList<>();
    city.buildings().forEach(b -> things.add(new Thing(b.file().path(), b.rect())));
    city.streets().forEach(s -> things.add(new Thing(s.dir().path(), s.rect())));
    PlacedStreet main = city.streets().getLast();

    List<String> close = new ArrayList<>();
    for (PlacedStreet side : city.streets()) {
      if (side.root()) continue;
      String up = RepoPath.above(side.dir().path());
      PlacedStreet parent =
          city.streets().stream().filter(s -> s.dir().path().equals(up)).findFirst().orElse(main);
      for (Thing other : things) {
        if (other.in(side.dir().path()) || other.path().equals(parent.dir().path())) continue;
        boolean sibling = parent.root() || other.in(parent.dir().path());
        if (sibling && across(parent, side.rect()) * across(parent, other.rect()) < 0) continue;
        for (Thing mine : things) {
          if (!mine.in(side.dir().path())) continue;
          if (apart(mine.rect(), other.rect()) < S.streetMargin() - 1e-6)
            close.add(mine.path() + " is " + apart(mine.rect(), other.rect()) + " from " + other);
        }
      }
    }
    assertEquals(List.of(), close.stream().limit(5).toList());
  }

  /** Which side of a street something is on. */
  private static double across(PlacedStreet street, Rect r) {
    return street.axis() == Axis.X ? r.y() - street.y() : r.x() - street.x();
  }

  private static double apart(Rect a, Rect b) {
    double x = Math.abs(a.x() - b.x()) - (a.w() + b.w()) / 2;
    double y = Math.abs(a.y() - b.y()) - (a.d() + b.d()) / 2;
    return Math.max(x, y);
  }
}
