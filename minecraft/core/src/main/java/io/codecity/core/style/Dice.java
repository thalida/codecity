package io.codecity.core.style;

/** Choices that look random but are always the same for the same file. */
final class Dice {
  private Dice() {}

  static long seed(String path) {
    long h = 0xcbf29ce484222325L;
    for (int i = 0; i < path.length(); i++) h = (h ^ path.charAt(i)) * 0x100000001b3L;
    return mix(h);
  }

  static long seed(long seed, long... more) {
    for (long m : more) seed = mix(seed + 0x9e3779b97f4a7c15L + m * 0x632be59bd9b4e019L);
    return seed;
  }

  /** From 0 up to but not including 1. */
  static double roll(long seed, long... more) {
    return (seed(seed, more) >>> 11) * 0x1.0p-53;
  }

  static int pick(int choices, long seed, long... more) {
    return (int) (roll(seed, more) * choices);
  }

  private static long mix(long z) {
    z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
    z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
    return z ^ (z >>> 31);
  }
}
