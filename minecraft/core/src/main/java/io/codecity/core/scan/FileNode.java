package io.codecity.core.scan;

import java.util.List;

/**
 * A file. A null size, line count, date or edit count means "not known", never zero.
 *
 * @param changes how many commits changed it since it was added
 * @param edits how many weeks it was worked on, with the one it was added
 * @param workedOn the last day of work in each of them from 1970, latest first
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
    Integer changes,
    Integer edits,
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
