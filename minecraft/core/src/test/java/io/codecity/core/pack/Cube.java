package io.codecity.core.pack;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A building that is nothing but a cube of one label, with rain on one side of it.
 *
 * @param damp how many of its rows from the left the rain gets to
 */
record Cube(int side, int damp) {
  private static final Pattern LEVEL = Pattern.compile("^light\\[level=(\\d+)]");

  static Cube dry(int side) {
    return new Cube(side, 0);
  }

  int size() {
    return side * side * side;
  }

  boolean isDamp(int spot) {
    return spot % side < damp;
  }

  /** What each of its spots is made of, by their number. */
  Map<Integer, String> of(Palette p, String label) {
    Map<Integer, Palette.Spot> spots = new HashMap<>();
    for (int i = 0; i < size(); i++)
      spots.put(
          i,
          new Palette.Spot(
              label, i % side, i / side % side, i / side / side, isDamp(i), Palette.Part.STANDS));
    return p.paint(spots, 7, Cube::shines);
  }

  /** How much of it is made of something, from 0 to 1. */
  double share(Palette p, String label, String block) {
    return (double) of(p, label).values().stream().filter(block::equals).count() / size();
  }

  /** How bright the lamps of our styles are in the game. */
  static int shines(String block) {
    Matcher level = LEVEL.matcher(block);
    if (level.find()) return Integer.parseInt(level.group(1));
    if (block.matches("candle\\[candles=\\d,lit=true]")) return 3 * (block.charAt(15) - '0');
    if (block.endsWith("bulb[lit=true]"))
      return block.contains("oxidized") ? 4 : block.contains("weathered") ? 8 : 12;
    if (block.startsWith("soul_lantern")) return 10;
    return block.matches("lantern|sea_lantern|.*froglight|shroomlight") ? 15 : 0;
  }

  /** What a label is made of where there is only one. */
  static Optional<String> one(Palette p, String label) {
    return Optional.ofNullable(new Cube(1, 0).of(p, label).get(0));
  }
}
