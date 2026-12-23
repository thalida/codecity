package io.codecity.core.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class KitTest {
  private static final Map<SectionKind, Integer> LEAST =
      Map.of(
          SectionKind.WINDOW, 3,
          SectionKind.GROUND, 2,
          SectionKind.TOP, 2,
          SectionKind.CORNER, 2,
          SectionKind.NARROW, 2);

  @ParameterizedTest
  @EnumSource
  void hasEveryKind(Style style) {
    for (SectionKind kind : SectionKind.values()) {
      Set<Section> found = new HashSet<>();
      for (int seed = 0; seed < 500; seed++) found.add(Kit.of(style).section(kind, seed));
      assertTrue(found.size() >= LEAST.get(kind), style + " " + kind + ": " + found.size());
    }
  }

  @ParameterizedTest
  @EnumSource
  void sectionsMeetFlush(Style style) {
    for (Section s : Kit.of(style).sections()) {
      for (int width = 1; width <= (s.kind() == SectionKind.CORNER ? 1 : 4); width++) {
        for (int up = 0; up < 4; up++) {
          for (int along = 0; along < width; along++) {
            assertNotNull(s.role(along, up, 0, width), s + " " + along + "," + up);
          }
        }
      }
    }
  }

  /** At every width a bay can have, a window section still shows its window. */
  @ParameterizedTest
  @EnumSource
  void windowsSurviveSqueezing(Style style) {
    for (Section s : Kit.of(style).sections()) {
      if (s.kind() == SectionKind.CORNER) continue;
      for (int width = 2; width <= 4; width++) {
        for (int up = 1; up <= 2; up++) {
          int glass = 0;
          for (int along = 0; along < width; along++) {
            if (Section.PANE.equals(s.role(along, up, 0, width))) glass++;
          }
          assertTrue(glass == 1 || glass == 2, s + " at " + width);
        }
      }
    }
  }

  @ParameterizedTest
  @EnumSource
  void everyRoleHasABlock(Style style) {
    Kit kit = Kit.of(style);
    for (int seed = 0; seed < 200; seed++) {
      Materials m = kit.materials(seed);
      for (Condition condition : Condition.values()) {
        for (String role : m.roles()) {
          String block = m.block(role, condition, seed);
          assertTrue(block.matches("minecraft:[a-z_]+(\\[[a-z_=,{}]+])?"), role + ": " + block);
          if (block.contains("copper") || block.contains("lightning_rod")) {
            assertTrue(block.contains(":waxed_"), block);
          }
          assertFalse(block.matches(".*(lava|magma|wither_rose|:fire).*"), block);
          if (block.contains("_leaves")) assertTrue(block.contains("persistent=true"), block);
        }
      }
      for (Section s : kit.sections()) {
        for (String role : s.roles()) {
          assertTrue(m.roles().contains(role) || Section.FROM_BUILDING.contains(role), role);
        }
      }
    }
  }

  @ParameterizedTest
  @EnumSource
  void fewTrimsPerBuilding(Style style) {
    for (int seed = 0; seed < 500; seed++) {
      Materials m = Kit.of(style).materials(seed);
      Set<String> trims = new HashSet<>();
      for (String role : Set.of("trim", "accent", "base")) {
        trims.add(m.block(role, Condition.PRISTINE, 0));
      }
      assertTrue(trims.size() >= 2 && trims.size() <= 3, trims.toString());
    }
  }

  @ParameterizedTest
  @EnumSource
  void conditionShowsInTheTrim(Style style) {
    int changed = 0;
    for (int seed = 0; seed < 50; seed++) {
      Materials m = Kit.of(style).materials(seed);
      for (String role : m.roles()) {
        assertEquals(m.block(role, Condition.PRISTINE, seed), m.block(role, Condition.PRISTINE, seed));
        if (!m.block(role, Condition.ABANDONED, seed)
            .equals(m.block(role, Condition.PRISTINE, seed))) changed++;
      }
    }
    assertTrue(changed > 50, style + ": " + changed);
  }
}
