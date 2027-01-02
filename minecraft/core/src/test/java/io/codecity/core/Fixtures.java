package io.codecity.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.codecity.core.facts.Facts;
import io.codecity.core.layout.StartArea;
import io.codecity.core.facts.Eras;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.ManifestParser;
import io.codecity.core.settings.SettingsLoader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** The expected results `just mc-export` writes from the TypeScript source. */
public final class Fixtures {
  public static final List<String> CASES =
      List.of("one-file", "edge-files", "names", "weighted-200", "nested-600", "weighted-2000");

  /** The start area the TypeScript source kept empty for them. */
  public static final StartArea START = new StartArea(192, 224);

  private Fixtures() {}

  public static JsonObject json(String name) {
    try (Reader in =
        new InputStreamReader(
            Fixtures.class.getResourceAsStream("/parity/" + name + ".json"),
            StandardCharsets.UTF_8)) {
      return JsonParser.parseReader(in).getAsJsonObject();
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  public static Manifest manifest(JsonObject parityCase) {
    try {
      return ManifestParser.parse(new StringReader(parityCase.get("manifest").toString()));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  /** What is known about one that has one style and no past. */
  public static Facts facts(Manifest m) {
    return Facts.of("a/b", m, new Eras(List.of(0)), SettingsLoader.worldPalette());
  }

  public static Manifest manifest(String name) {
    return manifest(json(name));
  }

  /** One of them as CodeCity sends a repo people worked on, with all that can be missing. */
  public static JsonObject lived(String name) {
    return Lived.in(json(name).getAsJsonObject("manifest"));
  }
}
