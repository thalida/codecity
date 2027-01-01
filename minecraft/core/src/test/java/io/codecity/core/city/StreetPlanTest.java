package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.Fixtures;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import java.util.ArrayList;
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
        new FileFacts(null, null, null, null, created, created, null, null, Picture.NONE));
  }

  @Test
  void aFolderCountsEverythingBelowIt() {
    Map<String, FolderFacts> facts =
        FolderFacts.of(
            List.of(
                file("a/one", "red", 80, 20L),
                file("a/b/two", "blue", 30, null),
                file("a/b/three", "blue", 60, 10L),
                file("top", "red", 90, 5L)),
            0);
    FolderFacts deep = facts.get("a/b");
    assertEquals(10L, deep.edited());
    assertEquals(2, deep.files());
    assertEquals(20L, facts.get("a").edited());
    assertEquals(3, facts.get("a").files());
    assertEquals(1, facts.get("a").folders());
    assertEquals(4, facts.get(".").files());
    assertEquals(2, facts.get(".").folders());
  }

  /** How worn the street of a folder with buildings this worn is. */
  private static FolderFacts worn(double near, double... ages) {
    List<CityBuilding> files = new ArrayList<>();
    for (double age : ages) files.add(file("a/" + files.size(), "red", age, null));
    return FolderFacts.of(files, near).get("a");
  }

  @Test
  void aStreetIsAsWornAsMostOfItsBuildings() {
    // One fresh building doesn't make an old street new, nor the other way around.
    assertEquals(90, worn(0.33, 0, 80, 90, 100).age(), 1e-9);
    assertEquals(0, worn(0.33, 0, 0, 0, 90).age());
    // Of as many fresh as very worn ones it's the fresh ones, and never something in between.
    assertEquals(0, worn(0.33, 0, 100).age());
  }

  @Test
  void buildingsWornAlmostAsMuchPullAStreetTowardsThem() {
    double[] ages = {0, 0, 0, 20, 30, 40, 50};
    assertEquals(0, worn(0, ages).age());
    assertEquals(25, worn(0.6, ages).age(), 1e-9);
  }

  @Test
  void aStreetWasLeftAloneAsLongAsTheBuildingsThatMakeItWorn() {
    FolderFacts facts =
        FolderFacts.of(
                List.of(
                    file("a/new", "red", 0, 900L), file("a/one", "red", 80, 100L),
                    file("a/two", "red", 90, 300L), file("a/unknown", "red", 95, null)),
                0)
            .get("a");
    assertEquals(200L, facts.usual());
    assertEquals(900L, facts.edited());
    // A street without files looks like the one it's on, so it says the same.
    assertEquals(200L, facts.empty().usual());
  }

  @Test
  void aCardSaysWhatIsInAFolder() {
    FolderFacts f = new FolderFacts(30, 10L, 20L, 1200, 1);
    assertEquals(List.of("1,200 files", "1 folder"), f.contents());
    assertEquals(List.of("Edited Jan 21, 1970"), f.dates());
    // One without files looks like the folder it's in, but has nothing to say about its dates.
    assertEquals(List.of("0 files"), f.empty().contents());
    assertEquals(List.of(), f.empty().dates());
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
