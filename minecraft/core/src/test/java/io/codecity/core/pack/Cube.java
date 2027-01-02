package io.codecity.core.pack;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** A building that is nothing but a cube of one label, with rain on one side of it. */
record Cube(int side, int damp) {
  /** @param damp how many of its rows from the left the rain gets to */
  Cube {}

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
          i, new Palette.Spot(label, i % side, i / side % side, i / side / side, isDamp(i)));
    return p.paint(spots, 7);
  }

  /** How much of it is made of something, from 0 to 1. */
  double share(Palette p, String label, String block) {
    return (double) of(p, label).values().stream().filter(block::equals).count() / size();
  }

  /** What a label is made of where there is only one. */
  static Optional<String> one(Palette p, String label) {
    return Optional.ofNullable(new Cube(1, 0).of(p, label).get(0));
  }
}
