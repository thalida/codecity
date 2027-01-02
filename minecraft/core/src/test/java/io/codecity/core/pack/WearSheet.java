package io.codecity.core.pack;

import io.codecity.core.pack.PackDraft.Rows;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Writes down what every label of every palette turns into as it wears, so two versions can be
 * compared. `just mc-wear` does that.
 */
class WearSheet {
  private static final String TO = "codecity.wearSheet";
  private static final int STEP = 5;
  private static final int SIDE = 7;
  /** A ruin gets more spots, as its shares are what styles are compared by. */
  private static final int RUIN_SIDE = 28;
  private static final List<Rows> COLORED = List.of(Rows.WALLS, Rows.WINDOWS, Rows.LIGHTS);

  @Test
  @EnabledIfSystemProperty(named = TO, matches = ".+")
  void write() throws IOException {
    List<String> out = new ArrayList<>();
    for (Path file : WearTest.packs()) {
      PackDraft pack = PackDraft.read(Files.readString(file));
      for (String palette : pack.palettes()) {
        String in = pack.name() + " | " + palette + " | ";
        for (String label : pack.rows(palette, Rows.LABELS))
          if (!label.equals(Palette.LIGHT)) add(out, pack, palette, in + label, label, "red");
        for (String color : PackDraft.FILE_COLORS)
          for (Rows rows : COLORED) {
            String label =
                switch (rows) {
                  case WALLS -> Palette.WALL;
                  case WINDOWS -> Palette.WINDOW;
                  default -> Palette.LIGHT;
                };
            add(out, pack, palette, in + label + " " + color, label, color);
          }
      }
    }
    Files.write(Path.of(System.getProperty(TO)), out);
  }

  private static void add(
      List<String> out, PackDraft pack, String palette, String name, String label, String color) {
    for (int age = 0; age <= 100; age += STEP) {
      Palette now = new Palette(pack, palette, color, age / 100.0, List.of());
      for (boolean exposed : new boolean[] {false, true}) {
        Map<String, Integer> blocks = new TreeMap<>();
        int side = age == 100 && !exposed ? RUIN_SIDE : SIDE;
        Cube cube = new Cube(side, exposed ? side : 0);
        Map<Integer, String> made = cube.of(now, label);
        for (int i = 0; i < cube.size(); i++)
          blocks.merge(made.getOrDefault(i, "as drawn"), 1, Integer::sum);
        out.add(name + " | " + age + (exposed ? " damp" : " dry") + " | " + blocks);
      }
    }
  }
}
