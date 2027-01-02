package io.codecity.core.pack;

import io.codecity.core.Written;
import io.codecity.core.amount.Amount;
import io.codecity.core.pack.PackDraft.Rows;
import io.codecity.core.settings.SettingsLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** What every part of every style is made of from new to a ruin, written down in percent. */
class StylesTest {
  private static final List<Integer> WEAR = List.of(0, 10, 33, 50, 67, 100);
  private static final int SIDE = 12;
  /** One spot in this many is where rain gets to. */
  private static final int DAMP = 3;

  @ParameterizedTest
  @MethodSource("io.codecity.core.pack.WearTest#packs")
  void nothingWearsDifferently(Path file) throws IOException {
    PackDraft pack = PackDraft.read(Files.readString(file));
    String palette = pack.chances(0.5).keySet().iterator().next();
    List<String> labels = new ArrayList<>(pack.rows(palette, Rows.LABELS));
    labels.addAll(List.of(Palette.WALL, Palette.WINDOW));
    Written says = new Written();
    for (int wear : WEAR)
      says.say(
          "arrival", wear,
          pack.air().arrival()
              .played(
                  new Amount(wear / 100.0), SettingsLoader.archSlowest(),
                  SettingsLoader.ruinKeeps())
              .stream()
              .map(n -> String.format(Locale.ROOT, "%.2f %.3f %.3f", n.after(), n.loud(), n.pitch()))
              .toList());
    for (String label : labels)
      for (int wear : WEAR) says.say(label, wear, made(pack, palette, label, wear));
    says.compare(file.getFileName().toString().replace(".json", ""));
  }

  private static Map<String, Long> made(PackDraft pack, String palette, String label, int wear) {
    Palette now = new Palette(pack, palette, "red", wear / 100.0);
    Map<String, Integer> spots = new TreeMap<>();
    for (int x = 0; x < SIDE; x++)
      for (int y = 0; y < SIDE; y++)
        for (int z = 0; z < SIDE; z++)
          spots.merge(
              now.block(label, 7, x, y, z, (x + y + z) % DAMP == 0).orElse("as drawn"), 1,
              Integer::sum);
    Map<String, Long> out = new TreeMap<>();
    spots.forEach((b, n) -> out.put(b, Math.round(100.0 * n / (SIDE * SIDE * SIDE))));
    return out;
  }
}
