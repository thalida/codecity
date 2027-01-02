package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.City;
import io.codecity.core.city.CityFactoryTest;
import java.util.List;
import org.junit.jupiter.api.Test;

class CityMapTest {
  @Test
  void noTwoRoadsLieOverEachOther() {
    City city = CityFactoryTest.city("weighted-2000");
    List<CityMap.Street> roads =
        CityMap.of(city, city.bounds(), b -> 0, t -> 0, s -> 0, List.of(), null).streets();
    assertEquals(city.streets().size(), roads.size());
    for (CityMap.Street a : roads) {
      assertTrue(a.at().area() > 0, a.name());
      for (CityMap.Street b : roads) assertTrue(a == b || !a.at().overlaps(b.at()), a + " " + b);
    }
  }

  /** One number for how worn something is, so the map can't disagree with a building or its card. */
  @Test
  void theMapShowsHowWornThingsAre() {
    City city = CityFactoryTest.city("weighted-200");
    CityMap map =
        CityMap.of(city, city.bounds(), b -> 0, t -> 0, s -> 0, List.of(), null);
    for (int i = 0; i < city.buildings().size(); i++)
      assertEquals(
          city.file(city.buildings().get(i)).work().wear(), map.houses().get(i).wear());
    for (int i = 0; i < city.streets().size(); i++)
      assertEquals(
          city.folder(city.streets().get(i)).work().wear(), map.streets().get(i).wear());
  }
}
