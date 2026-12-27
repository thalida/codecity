package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SignPostTest {
  /** Whether a street of that name runs under a sign that hangs off the post the other way. */
  private static boolean runsUnder(City c, SignPost p, SignPost.Arm name, SignPost.Arm sign) {
    return c.streets().stream()
        .filter(s -> s.name().equals(name.name()))
        .anyMatch(s -> s.base().contains(p.x() + sign.dx(), p.z() + sign.dz()));
  }

  @Test
  void postsStandOffTheRoadWithTheirSignsOverIt() {
    City c = CityFactoryTest.city("nested-600");
    List<SignPost> posts = SignPost.of(c);
    assertFalse(posts.isEmpty());
    for (SignPost p : posts) {
      assertFalse(c.streets().stream().anyMatch(s -> s.base().contains(p.x(), p.z())), "" + p);
      assertFalse(c.buildings().stream().anyMatch(b -> b.base().contains(p.x(), p.z())), "" + p);
      assertTrue(runsUnder(c, p, p.main(), p.side()), "side of " + p);
      assertTrue(runsUnder(c, p, p.side(), p.main()), "main of " + p);
    }
  }

  @Test
  void namesBreakWhereAWordEnds() {
    assertEquals(List.of("", "api", "", ""), SignLines.of("api", 9, 4));
    assertEquals(List.of("", "Branch", "Select", ""), SignLines.of("BranchSelect", 9, 4));
    assertEquals(List.of("pre-", "commit-", "hooks", ""), SignLines.of("pre-commit-hooks", 7, 4));
  }

  @Test
  void aNameWithNoWordsStillFits() {
    List<String> lines = SignLines.of("a".repeat(90), 9, 4);
    assertEquals(4, lines.size());
    assertTrue(lines.stream().allMatch(l -> l.length() <= 9), "" + lines);
    assertTrue(lines.getLast().endsWith("\u2026"), "" + lines);
  }
}
