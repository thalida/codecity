package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    assertEquals(found.size(), e.squares().size());
    assertTrue(e.visit(-5, -5, 60).isEmpty());
    assertFalse(e.visit(40, -5, 60).isEmpty());
  }
}
