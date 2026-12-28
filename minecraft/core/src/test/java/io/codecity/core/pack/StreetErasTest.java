package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.FileFacts;
import io.codecity.core.city.Picture;
import io.codecity.core.layout.Facing;
import io.codecity.core.pack.PackDraft.Ages;
import io.codecity.core.render.BlockRect;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class StreetErasTest {
  /** One day for each style, oldest first, too far apart to share one. */
  private static final List<Long> DAYS = List.of(0L, 50L, 100L);

  private static final Eras ERAS =
      new Eras(DAYS, List.of(new Ages(80, 100), new Ages(20, 79), new Ages(0, 19)));

  private final List<CityBuilding> files = new ArrayList<>();

  private void file(String path, Long created) {
    files.add(
        new CityBuilding(
            path, new BlockRect(0, 0, 1, 1), 4, Facing.SOUTH, "red", 0, "x", false,
            new FileFacts(null, null, null, null, created, created, Picture.NONE)));
  }

  /** What a street becomes with this many files of each style. */
  private int style(double near, int... many) {
    files.clear();
    for (int s = 0; s < many.length; s++)
      for (int i = 0; i < many[s]; i++) file("a/" + s + "-" + i, DAYS.get(s));
    return ERAS.style(new StreetEras(files, ERAS, near).day("a"));
  }

  @Test
  void aStreetGetsItsMostCommonStyle() {
    assertEquals(0, style(1 / 3.0, 5, 1, 1));
    assertEquals(2, style(1 / 3.0, 1, 1, 5));
  }

  @Test
  void twoExtremesNeverMeetInTheMiddle() {
    assertEquals(2, style(1 / 3.0, 1, 0, 1));
    assertEquals(0, style(1 / 3.0, 3, 0, 2));
  }

  @Test
  void stylesNextToItPullAStreetTowardsThem() {
    int[] many = {4, 3, 3};
    assertEquals(0, style(0, many));
    assertEquals(1, style(0.5, many));
  }

  @Test
  void aStreetWithoutFilesGoesByTheOneItLeaves() {
    file("a/one", 50L);
    file("b/two", null);
    file("three", 100L);
    file("four", 100L);
    StreetEras streets = new StreetEras(files, ERAS, 1 / 3.0);
    assertEquals(50L, streets.day("a"));
    assertEquals(50L, streets.day("a/none/at/all"));
    assertEquals(100L, streets.day("b"));
    assertEquals(null, new StreetEras(Collections.emptyList(), ERAS, 0).day("a"));
  }
}
