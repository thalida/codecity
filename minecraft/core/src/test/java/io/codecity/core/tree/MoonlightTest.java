package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.Tree.Part;
import io.codecity.core.tree.Tree.Spot;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MoonlightTest {
  @Test
  void hangsInTheAirAndNeverInATree() {
    TreeLook look = SettingsLoader.trees();
    for (int month = 0; month < 12; month += 3) {
      Map<Spot, Part> tree = Tree.grow(5, 30, 24, look.form(0.9, month + 0.5));
      Set<Spot> lights = Moonlight.around(tree, look.lightEvery());
      assertFalse(lights.isEmpty());
      assertTrue(lights.stream().noneMatch(tree::containsKey));
    }
  }
}
