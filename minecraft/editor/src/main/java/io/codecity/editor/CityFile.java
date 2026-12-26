package io.codecity.editor;

import io.codecity.core.settings.WorldSettings;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/** The project's file of CodeCity's settings. What isn't saved to it yet is kept in a draft. */
final class CityFile {
  private final Path file;
  private final Path draft;
  private final WorldSettings now;
  private String saved;

  CityFile(Path file, Path draft) {
    this.file = file;
    this.draft = draft;
    saved = WorldSettings.read(read(file)).write();
    now = WorldSettings.read(Files.exists(draft) ? read(draft) : saved);
    now.use();
  }

  WorldSettings now() {
    return now;
  }

  boolean unsaved() {
    return !now.write().equals(saved);
  }

  void change(Consumer<WorldSettings> by) {
    by.accept(now);
    now.use();
    write(draft, now.write());
  }

  void save() {
    saved = now.write();
    write(file, saved);
    try {
      Files.deleteIfExists(draft);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static String read(Path from) {
    try {
      return Files.readString(from);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static void write(Path to, String text) {
    try {
      Files.createDirectories(to.getParent());
      Files.writeString(to, text);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
