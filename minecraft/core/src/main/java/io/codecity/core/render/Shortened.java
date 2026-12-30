package io.codecity.core.render;

import java.util.ArrayList;
import java.util.List;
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

  /**
   * Leaves out whole folders in the middle of a path, and letters only when even its first and last
   * folder are too long together.
   */
  public static String path(String path, double room, ToDoubleFunction<String> width) {
    if (width.applyAsDouble(path) <= room) return path;
    List<String> folders = List.of(path.split("/"));
    for (int kept = folders.size() - 1; kept >= 2; kept--) {
      List<String> some = new ArrayList<>(folders.subList(0, kept / 2));
      some.add(LEFT_OUT);
      some.addAll(folders.subList(folders.size() - (kept + 1) / 2, folders.size()));
      String cut = String.join("/", some);
      if (width.applyAsDouble(cut) <= room) return cut;
    }
    return of(path, room, width);
  }

  /**
   * Names after each other, as many as fit, and how many more there are. The first is always there,
   * without its middle if it has to be.
   */
  public static String list(List<String> names, double room, ToDoubleFunction<String> width) {
    for (int kept = names.size(); kept > 0; kept--) {
      String some = String.join(", ", names.subList(0, kept)) + more(names.size() - kept);
      if (width.applyAsDouble(some) <= room) return some;
    }
    if (names.isEmpty()) return "";
    String more = more(names.size() - 1);
    return of(names.getFirst(), room - width.applyAsDouble(more), width) + more;
  }

  /**
   * Puts as many of these on each line as fit, and starts a new line only between two.
   *
   * @param between what goes between two on the same line
   */
  public static List<String> lines(
      List<String> facts, String between, double room, ToDoubleFunction<String> width) {
    List<String> out = new ArrayList<>();
    for (String fact : facts) {
      String longer = out.isEmpty() ? null : out.getLast() + between + fact;
      if (longer != null && width.applyAsDouble(longer) <= room) out.set(out.size() - 1, longer);
      else out.add(fact);
    }
    return out;
  }

  /**
   * The first few lines of something longer, the last ending in dots if there was more.
   *
   * @param most how many lines, at least 1
   */
  public static List<String> start(
      List<String> lines, int most, double room, ToDoubleFunction<String> width) {
    if (lines.size() <= most) return lines;
    List<String> out = new ArrayList<>(lines.subList(0, most));
    String last = out.removeLast();
    while (!last.isEmpty() && width.applyAsDouble(last + LEFT_OUT) > room)
      last = last.substring(0, last.offsetByCodePoints(last.length(), -1)).stripTrailing();
    out.add(last + LEFT_OUT);
    return out;
  }

  private static String more(int left) {
    return left == 0 ? "" : " and " + left + " more";
  }

  private static String keeping(int[] letters, int kept) {
    int first = (kept + 1) / 2;
    int last = kept / 2;
    return new String(letters, 0, first)
        + LEFT_OUT
        + new String(letters, letters.length - last, last);
  }
}
