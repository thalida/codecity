package io.codecity.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class PaletteTest {
  private static final int SPOTS = 20_000;

  private static PackDraft pack() {
    PackDraft pack = PackDraft.create("A pack");
    pack.addLabel("frame");
    pack.addPalette("One");
    pack.addRow("One", "frame");
    pack.setBlocks("One", Rows.LABELS, "frame", 0, List.of(new Choice("a", 70), new Choice("b", 30)));
    pack.setBlocks("One", Rows.LABELS, "frame", 100, List.of(new Choice("old", 100)));
    pack.setBlocks("One", Rows.WALLS, "red", 0, List.of(new Choice("red wall", 100)));
    pack.setBlocks("One", Rows.WALLS, "blue", 0, List.of(new Choice("blue wall", 100)));
    pack.setBlocks("One", Rows.WINDOWS, "red", 0, List.of(new Choice("red glass", 100)));
    return pack;
  }

  private static double share(double age, String label, String block) {
    Palette p = new Palette(pack(), "One", "red", age);
    Optional<String> wanted = Optional.of(block);
    return LongStream.range(0, SPOTS).filter(s -> p.block(label, s).equals(wanted)).count()
        / (double) SPOTS;
  }

  @Test
  void mixesBlocksByTheirPercents() {
    assertEquals(.7, share(0, "frame", "a"), .02);
    assertEquals(.3, share(0, "frame", "b"), .02);
  }

  @Test
  void theFileColorsWallsAndWindows() {
    assertEquals(1, share(0, Palette.WALL, "red wall"));
    assertEquals(1, share(0, Palette.WINDOW, "red glass"));
    assertEquals(
        Optional.of("blue wall"), new Palette(pack(), "One", "blue", 0).block(Palette.WALL, 5));
  }

  @Test
  void anEmptyAgeLooksLikeTheOneBefore() {
    assertEquals(share(0, "frame", "a"), share(50, "frame", "a"));
    assertEquals(1, share(100, Palette.WALL, "red wall"));
  }

  @Test
  void agesALittleAtATimeAndNeverBack() {
    double before = 0;
    for (int age = 50; age <= 100; age += 5) {
      double now = share(age, "frame", "old");
      assertTrue(now >= before, "got newer at " + age);
      assertEquals((age - 50) / 50.0, now, .02);
      before = now;
    }
  }

  @Test
  void saysNothingAboutLabelsItDoesNotHave() {
    assertEquals(Optional.empty(), new Palette(pack(), "One", "red", 0).block("roof", 1));
    assertEquals(Optional.empty(), new Palette(pack(), "One", "green", 0).block(Palette.WALL, 1));
  }
}
