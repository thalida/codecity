package io.codecity.core.store;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Files that are only ever seen whole, even if the game stops while one is being written. */
final class SafeFiles {
  interface Writer {
    void write(OutputStream out) throws IOException;
  }

  private SafeFiles() {}

  static void write(Path file, Writer writer) throws IOException {
    Files.createDirectories(file.getParent());
    Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
    try (FileOutputStream out = new FileOutputStream(temporary.toFile())) {
      writer.write(out);
      // On the disk before the move, or a power cut could leave an empty file.
      out.getFD().sync();
    }
    Files.move(
        temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
  }

  /** Moves an unreadable file out of the way, so it can still be rescued by hand. */
  static void setAside(Path file) throws IOException {
    Files.move(
        file,
        file.resolveSibling(file.getFileName() + ".broken"),
        StandardCopyOption.REPLACE_EXISTING);
  }
}
