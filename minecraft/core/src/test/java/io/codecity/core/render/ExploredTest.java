package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.CityFactoryTest;
import io.codecity.core.layout.Facing;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExploredTest {
  @Test
  void whatIsNearIsFoundOnce() {
    Explored e = new Explored();
    List<Long> found = e.visit(-5, -5, 60);
    assertTrue(e.has(-5, -5));
    assertTrue(e.has(-45, -5));
    assertFalse(e.has(-90, -5));
    assertFalse(e.has(90, 90));
    assertEquals(found.size(), e.size());
    assertTrue(e.visit(-5, -5, 60).isEmpty());
    assertFalse(e.visit(40, -5, 60).isEmpty());
  }

  @Test
  void walkingEverywhereFindsEveryFile() {
    CityMap city =
        CityMap.of(
            CityFactoryTest.city("weighted-200"), b -> new CityMap.Door(Facing.SOUTH, 0, 0));
    Explored e = new Explored();
    assertEquals(0, e.share(city));
    assertEquals(1, Explored.EVERYTHING.share(city));
    CityMap.House first = city.houses().getFirst();
    e.visit(first.x(), first.z(), 0);
    double some = e.share(city);
    assertTrue(some > 0 && some < 1);
    for (CityMap.House h : city.houses()) e.visit(h.x(), h.z(), 0);
    assertEquals(1, e.share(city));
  }
}
