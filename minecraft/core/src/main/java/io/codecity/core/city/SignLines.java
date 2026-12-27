package io.codecity.core.city;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Fits a folder's name on a sign: broken where a word ends, in the middle of the lines. */
public final class SignLines {
  private static final String CUT = "\u2026";

  private SignLines() {}

  /**
   * @param wide how many letters fit on a line
   * @param lines how many lines the sign has
   */
  public static List<String> of(String name, int wide, int lines) {
    List<String> out = new ArrayList<>();
    String line = "";
    // Before a capital, and after whatever isn't a letter or a number.
    for (String word : name.split("(?<=[a-z0-9])(?=[A-Z])|(?<=[^A-Za-z0-9])")) {
      if (line.length() + word.length() > wide && !line.isEmpty()) {
        out.add(line);
        line = "";
      }
      line += word;
      while (line.length() > wide) {
        out.add(line.substring(0, wide));
        line = line.substring(wide);
      }
    }
    if (!line.isEmpty()) out.add(line);
    if (out.size() > lines) {
      String last = out.get(lines - 1);
      out = new ArrayList<>(out.subList(0, lines));
      out.set(lines - 1, last.substring(0, Math.min(last.length(), wide - 1)) + CUT);
    }
    out.addAll(0, Collections.nCopies((lines - out.size()) / 2, ""));
    while (out.size() < lines) out.add("");
    return out;
  }
}
