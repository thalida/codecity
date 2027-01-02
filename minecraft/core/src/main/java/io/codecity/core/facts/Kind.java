package io.codecity.core.facts;

import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.MediaKind;
import java.util.Set;

/** What a file is made of, which decides how its height is found and what hangs on its walls. */
public enum Kind {
  TEXT,
  /** Nothing in it, so there is no building. */
  EMPTY,
  /** A picture, which shows itself. */
  IMAGE,
  VIDEO,
  /** A letter in it hangs on its building. */
  FONT,
  /** Any other binary file, which shows CodeCity's picture of its bytes, as a video does. */
  DATA;

  /** The same as the web app's FONT_EXTS. */
  private static final Set<String> FONTS = Set.of(".woff2", ".woff", ".ttf", ".otf");

  /** Whether it is as high for its width as what is in it. */
  boolean hasShape() {
    return this == IMAGE || this == VIDEO;
  }

  static Kind of(FileNode f) {
    if (f.isEmpty()) return EMPTY;
    if (f.mediaKind() == MediaKind.IMAGE) return IMAGE;
    if (FONTS.contains(f.extension())) return FONT;
    if (f.isMedia()) return VIDEO;
    return f.binary() ? DATA : TEXT;
  }
}
