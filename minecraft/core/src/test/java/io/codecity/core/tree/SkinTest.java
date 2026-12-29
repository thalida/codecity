package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.tree.Tree.Part;
import io.codecity.core.tree.Tree.Spot;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SkinTest {
  @Test
  void leavesOutWhatNobodySees() {
    Part wood = new Part.Wood(null);
    Map<Spot, Part> two = Map.of(new Spot(0, 0, 0), wood, new Spot(0, 1, 0), new Part.Leaves());
    assertEquals(10 * Skin.SIDE, Skin.of(two).length);
    Map<Spot, Part> root = Map.of(new Spot(0, 0, 0), wood, new Spot(1, -1, 0), wood);
    assertEquals(6 * Skin.SIDE, Skin.of(root).length);
  }
}
