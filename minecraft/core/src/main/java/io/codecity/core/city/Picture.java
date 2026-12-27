package io.codecity.core.city;

import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.MediaKind;

/** What hangs on the walls of a file's building. */
public enum Picture {
  NONE,
  /** The picture the file is. */
  IMAGE,
  /** CodeCity's picture of the bytes in it. */
  BYTES;

  // Text, and Minecraft has nothing that can draw one.
  private static final String SVG = ".svg";

  static Picture of(FileNode f) {
    if (f.isEmpty()) return NONE;
    if (f.mediaKind() == MediaKind.IMAGE) return SVG.equalsIgnoreCase(f.extension()) ? NONE : IMAGE;
    return f.binary() || f.isMedia() ? BYTES : NONE;
  }
}
