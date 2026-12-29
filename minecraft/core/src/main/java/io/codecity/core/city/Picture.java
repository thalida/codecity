package io.codecity.core.city;

import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.MediaKind;
import java.util.Locale;
import java.util.Set;

/** What hangs on the walls of a file's building. */
public enum Picture {
  NONE,
  /** The picture the file is. */
  IMAGE,
  /** A letter in the font the file is. */
  LETTER,
  /** CodeCity's picture of the bytes in it. */
  BYTES;

  // Text, and Minecraft has nothing that can draw one.
  private static final String SVG = ".svg";

  /** The same as the web app's FONT_EXTS. */
  private static final Set<String> FONTS = Set.of(".woff2", ".woff", ".ttf", ".otf");

  static Picture of(FileNode f) {
    if (f.isEmpty()) return NONE;
    if (f.mediaKind() == MediaKind.IMAGE) return SVG.equalsIgnoreCase(f.extension()) ? NONE : IMAGE;
    if (FONTS.contains(f.extension().toLowerCase(Locale.ROOT))) return LETTER;
    return f.binary() || f.isMedia() ? BYTES : NONE;
  }
}
