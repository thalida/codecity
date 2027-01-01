package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;

class BlockRectTest {
  private static BlockRect block(int x, int z) {
    return new BlockRect(x, z, x + 1, z + 1);
  }

  private static Set<BlockRect> blocks(List<BlockRect> all) {
    Set<BlockRect> out = new HashSet<>();
    for (BlockRect r : all)
      for (int x = r.minX(); x < r.maxX(); x++)
        for (int z = r.minZ(); z < r.maxZ(); z++)
          assertTrue(out.add(block(x, z)), "Twice: " + x + " " + z);
    return out;
  }

  @Test
  void joinedBlocksCoverTheSameGroundOnce() {
    SplittableRandom random = new SplittableRandom(7);
    Set<BlockRect> some = new HashSet<>();
    for (int i = 0; i < 300; i++) some.add(block(random.nextInt(-12, 12), random.nextInt(-12, 12)));
    assertEquals(some, blocks(BlockRect.joined(some)));
  }

  @Test
  void aSquareOfBlocksIsOnePiece() {
    Set<BlockRect> some = blocks(List.of(new BlockRect(-3, 2, 5, 9)));
    assertEquals(List.of(new BlockRect(-3, 2, 5, 9)), BlockRect.joined(some));
  }
}
