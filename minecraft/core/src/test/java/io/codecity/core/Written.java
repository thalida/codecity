package io.codecity.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Answers compared with the ones written down. When one changes on purpose, copy what the failed
 * test wrote over the old one.
 */
public final class Written {
  private final List<String> says = new ArrayList<>();

  public void say(Object... parts) {
    List<String> out = new ArrayList<>();
    for (Object p : parts)
      out.add(p instanceof Double d ? String.format(Locale.ROOT, "%.6f", d) : "" + p);
    says.add(String.join(" | ", out));
  }

  public void compare(String name) throws IOException {
    String now = String.join("\n", says) + "\n";
    String before;
    try (var in = Written.class.getResourceAsStream("/answers/" + name + ".txt")) {
      before = in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
    if (now.equals(before)) return;
    Path out = Path.of("build", "answers", name + ".txt");
    Files.createDirectories(out.getParent());
    Files.writeString(out, now);
    List<String> was = before.lines().toList();
    for (int i = 0; i < was.size(); i++)
      assertEquals(was.get(i), i < says.size() ? says.get(i) : "", "All of it is in " + out);
    assertEquals(was.size(), says.size(), "All of it is in " + out);
  }
}
