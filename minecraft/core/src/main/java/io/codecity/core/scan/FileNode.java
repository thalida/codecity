package io.codecity.core.scan;

import java.util.List;

/**
 * A file. A null size, line count or date means "not known", never zero.
 *
 * @param extension how its name ends, in lower case
 * @param workedOn the days someone worked on it from 1970, latest first, or none if nobody knows
 */
public record FileNode(
    String name,
    String path,
    String extension,
    Long size,
    Integer lines,
    boolean binary,
    String created,
    String modified,
    List<Integer> workedOn,
    MediaKind mediaKind,
    Integer mediaWidth,
    Integer mediaHeight)
    implements TreeNode {

  public boolean isMedia() {
    return mediaKind != null;
  }

  /** Binary but not media, which is binary too and shown as a picture instead. */
  public boolean isData() {
    return binary && !isMedia();
  }

  /** Binary and media files report 0 lines by design, so only 0 bytes empties them. */
  public boolean isEmpty() {
    if (size == null) return false;
    if (size == 0) return true;
    return lines != null && lines == 0 && !binary && !isMedia();
  }
}
