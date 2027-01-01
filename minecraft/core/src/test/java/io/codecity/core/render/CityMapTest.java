package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.City;
import io.codecity.core.city.CityFactoryTest;
import java.util.List;
import org.junit.jupiter.api.Test;

class CityMapTest {
  @Test
  void oneNewFileDoesNotMakeTheRestLookAlike() {
    double[] ages = {1, 40, 41, 42, 43};
    assertEquals(0, CityMap.old(ages, 1));
    assertEquals(100, CityMap.old(ages, 43));
    assertTrue(CityMap.old(ages, 42) - CityMap.old(ages, 40) > 25);
  }

  @Test
  void noTwoRoadsLieOverEachOther() {
    City city = CityFactoryTest.city("weighted-2000");
    List<CityMap.Street> roads =
        CityMap.of(city, city.bounds(), b -> 0, t -> 0, s -> 0, s -> 0, List.of(), null).streets();
    assertEquals(city.streets().size(), roads.size());
    for (CityMap.Street a : roads) {
      assertTrue(a.at().area() > 0, a.name());
      for (CityMap.Street b : roads) assertTrue(a == b || !a.at().overlaps(b.at()), a + " " + b);
    }
  }

  @Test
  void filesOfOneDayAreAllNew() {
    assertEquals(0, CityMap.old(new double[] {30, 30, 30}, 30));
  }
}
