package io.codecity.core.render;

import java.util.function.ToDoubleFunction;

/** Makes a name fit by leaving out its middle, as how it starts and ends says most. */
public final class Shortened {
  private static final String LEFT_OUT = "\u2026";

  private Shortened() {}

  /**
   * @param room how wide it may be
   * @param width how wide a text is
   */
  public static String of(String name, double room, ToDoubleFunction<String> width) {
    if (width.applyAsDouble(name) <= room) return name;
    int[] letters = name.codePoints().toArray();
    int least = 0;
    int most = letters.length - 1;
    while (least < most) {
      int kept = (least + most + 1) / 2;
      if (width.applyAsDouble(keeping(letters, kept)) <= room) least = kept;
      else most = kept - 1;
    }
    return keeping(letters, least);
  }

  private static String keeping(int[] letters, int kept) {
    int first = (kept + 1) / 2;
    int last = kept / 2;
    return new String(letters, 0, first)
        + LEFT_OUT
        + new String(letters, letters.length - last, last);
  }
}
