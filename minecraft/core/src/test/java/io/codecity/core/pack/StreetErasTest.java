package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.FileFacts;
import io.codecity.core.city.Picture;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class StreetErasTest {
  /** The edits each style starts at. */
  private static final List<Integer> EDITS = List.of(0, 3, 9);

  private static final Eras ERAS = new Eras(EDITS);

  private final List<CityBuilding> files = new ArrayList<>();

  private void file(String path, Integer edits) {
    files.add(
        new CityBuilding(
            path, new BlockRect(0, 0, 1, 1), 4, Facing.SOUTH, "red", 0, "x", false,
            new FileFacts(null, null, null, null, null, null, null, edits, Picture.NONE)));
  }

  /** What a street becomes with this many files of each style. */
  private int style(int... many) {
    files.clear();
    for (int s = 0; s < many.length; s++)
      for (int i = 0; i < many[s]; i++) file("a/" + s + "-" + i, EDITS.get(s));
    return ERAS.style(new StreetEras(files, ERAS).edits("a"));
  }

  @Test
  void aStreetGetsItsMostCommonStyle() {
    assertEquals(0, style(5, 1, 1));
    assertEquals(2, style(1, 1, 5));
    assertEquals(0, style(4, 3, 3));
    assertEquals(2, style(3, 0, 3), "the newer of two with as many");
  }

  @Test
  void aStreetWasEditedAsMuchAsItsFilesOfThatStyleOnAverage() {
    for (int edits : new int[] {3, 3, 7, 7, 8}) file("a/" + files.size(), edits);
    file("a/old", 0);
    file("a/busy", 900);
    assertEquals(6, new StreetEras(files, ERAS).edits("a"));
  }

  @Test
  void aStreetWithoutFilesGoesByTheOneItLeaves() {
    file("a/one", 3);
    file("b/two", null);
    file("three", 9);
    file("four", 9);
    StreetEras streets = new StreetEras(files, ERAS);
    assertEquals(3, streets.edits("a"));
    assertEquals(3, streets.edits("a/none/at/all"));
    assertEquals(9, streets.edits("b"));
    assertEquals(null, new StreetEras(Collections.emptyList(), ERAS).edits("a"));
  }
}
