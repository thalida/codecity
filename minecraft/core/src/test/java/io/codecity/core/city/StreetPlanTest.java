package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.Fixtures;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

class StreetPlanTest {
  @SuppressWarnings("unused") // read by @FieldSource
  static final List<String> CASES = Fixtures.CASES;

  private static CityBuilding file(String path, String color, double age, Long created) {
    return new CityBuilding(
        path, new BlockRect(0, 0, 1, 1), 4, Facing.SOUTH, color, age, "x", false,
        new FileFacts(null, null, null, null, created, created, null, Picture.NONE));
  }

  @Test
  void aFolderCountsEverythingBelowIt() {
    Map<String, FolderFacts> facts =
        FolderFacts.of(
            List.of(
                file("a/one", "red", 80, 20L),
                file("a/b/two", "blue", 30, null),
                file("a/b/three", "blue", 60, 10L),
                file("top", "red", 90, 5L)));
    assertEquals(new FolderFacts(30, 10L, 10L, 2, 0), facts.get("a/b"));
    assertEquals(new FolderFacts(30, 10L, 20L, 3, 1), facts.get("a"));
    assertEquals(30, facts.get(".").age());
    assertEquals(5L, facts.get(".").created());
    assertEquals(4, facts.get(".").files());
    assertEquals(2, facts.get(".").folders());
  }

  @Test
  void aCardSaysWhatIsInAFolder() {
    FolderFacts f = new FolderFacts(30, 10L, 20L, 1200, 1);
    assertEquals(List.of("1,200 files", "1 folder"), f.contents());
    assertEquals(List.of("Edited Jan 21, 1970", "Created Jan 11, 1970"), f.dates(true));
    assertEquals(List.of("Edited Jan 21, 1970"), f.dates(false));
    assertEquals("1 year old", f.age(LocalDate.of(1971, 2, 1)));
    // One without files looks like the folder it's in, but has nothing to say about its dates.
    assertEquals(List.of("0 files"), f.empty().contents());
    assertEquals(List.of(), f.empty().dates(true));
  }

  @ParameterizedTest
  @FieldSource("CASES")
  void aRoadStartsWhereItLeavesTheOneItCameFrom(String name) {
    City c = CityFactoryTest.city(name);
    List<StreetPlan> plans = StreetPlan.of(c);
    assertEquals(c.streets().size(), plans.size());
    for (StreetPlan p : plans) {
      for (StreetPlan side : p.leaving()) {
        assertFalse(side.road().overlaps(p.road()), side.street().path());
        assertTrue(side.road().grow(1).overlaps(p.road()), side.street().path());
        BlockRect before = p.before(side);
        assertTrue(before.overlaps(p.road()), side.street().path());
        assertTrue(before.grow(1).overlaps(side.road()), side.street().path());
      }
    }
  }
}
