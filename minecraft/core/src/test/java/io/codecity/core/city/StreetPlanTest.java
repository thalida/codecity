package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.Fixtures;
import io.codecity.core.render.BlockRect;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

class StreetPlanTest {
  @SuppressWarnings("unused") // read by @FieldSource
  static final List<String> CASES = Fixtures.CASES;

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
