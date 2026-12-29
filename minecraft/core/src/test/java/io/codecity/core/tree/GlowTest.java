package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeGlow;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.Tree.Part;
import io.codecity.core.tree.Tree.Spot;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GlowTest {
  private static final TreeLook LOOK = SettingsLoader.trees();
  private static final Map<Spot, Part> TREE = Tree.grow(5, 20, 14, LOOK.form(0.8));

  private static Part beside(Map<Spot, Part> in, Spot s, int x, int y, int z) {
    return in.get(new Spot(s.x() + x, s.y() + y, s.z() + z));
  }

  @Test
  void whatHangsAlwaysHangsOnSomething() {
    Map<Spot, Part> lit = Glow.on(TREE, 5, new TreeGlow(15, 3, 0.1, 0.5, 6, 0.5, LOOK.glow().blocks()));
    int berries = 0;
    int lichen = 0;
    for (var e : lit.entrySet()) {
      Spot s = e.getKey();
      if (e.getValue() instanceof Part.Berries b) {
        berries++;
        Part above = beside(lit, s, 0, 1, 0);
        assertTrue(above instanceof Part.Leaves || above instanceof Part.Lamp
            || above instanceof Part.Berries a && !a.tip());
        assertEquals(b.tip(), !(beside(lit, s, 0, -1, 0) instanceof Part.Berries));
      }
      if (e.getValue() instanceof Part.Lichen l) {
        lichen++;
        Part bark =
            switch (l.on()) {
              case NORTH -> beside(lit, s, 0, 0, -1);
              case SOUTH -> beside(lit, s, 0, 0, 1);
              case WEST -> beside(lit, s, -1, 0, 0);
              case EAST -> beside(lit, s, 1, 0, 0);
            };
        assertInstanceOf(Part.Wood.class, bark);
      }
      // The light that nobody sees would look like a hole anywhere else.
      if (e.getValue() instanceof Part.Light)
        for (int side = -1; side <= 1; side += 2) {
          assertTrue(TREE.containsKey(new Spot(s.x() + side, s.y(), s.z())));
          assertTrue(TREE.containsKey(new Spot(s.x(), s.y() + side, s.z())));
          assertTrue(TREE.containsKey(new Spot(s.x(), s.y(), s.z() + side)));
        }
    }
    assertTrue(berries > 20 && lichen > 20);
    assertTrue(lit.containsValue(new Part.Light()) && lit.containsValue(new Part.Lamp()));
  }

  @Test
  void canBeTurnedOff() {
    assertEquals(TREE, Glow.on(TREE, 5, new TreeGlow(0, 3, 0, 0, 4, 0, LOOK.glow().blocks())));
    assertFalse(TREE.isEmpty());
  }
}
