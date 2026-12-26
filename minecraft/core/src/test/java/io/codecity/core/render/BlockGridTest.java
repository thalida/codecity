package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.layout.Rect;
import org.junit.jupiter.api.Test;

class BlockGridTest {
  @Test
  void edgesRoundOneWay() {
    assertEquals(0, BlockGrid.edge(0));
    assertEquals(1, BlockGrid.edge(2));
    assertEquals(0, BlockGrid.edge(-2));
    assertEquals(-1, BlockGrid.edge(-2.1));
    assertEquals(2, BlockGrid.edge(6));
    assertEquals(-1, BlockGrid.edge(-6));
    assertEquals(BlockGrid.edge(130), BlockGrid.edge(130 - 1e-10));
  }

  @Test
  void rectsKeepSharedEdges() {
    BlockRect a = BlockGrid.of(new Rect(5, 0, 10, 8));
    BlockRect b = BlockGrid.of(new Rect(15, 0, 10, 8));
    assertEquals(a.maxX(), b.minX());
    assertFalse(a.overlaps(b));
  }

  @Test
  void maxIsExclusive() {
    BlockRect r = new BlockRect(-2, -2, 2, 2);
    assertTrue(r.contains(-2, -2));
    assertTrue(r.contains(1, 1));
    assertFalse(r.contains(2, 1));
    assertEquals(new BlockRect(-5, -5, 5, 5), r.grow(3));
    assertEquals(new BlockRect(-2, -2, 9, 3), r.union(new BlockRect(8, 0, 9, 3)));
  }
}
