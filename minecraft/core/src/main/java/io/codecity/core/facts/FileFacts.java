package io.codecity.core.facts;

/**
 * Everything known about a file. What is null is not known, or means nothing for this kind of file.
 *
 * @param path from the top of the repo
 * @param icon the name of CodeCity's for its type
 * @param color one of Minecraft's, for its type
 * @param wide how many pixels across a picture or video is
 * @param created the day someone first worked on it, counted from 1970
 */
public record FileFacts(
    String path, Kind kind, String icon, String color, Long bytes, Integer lines, Integer wide,
    Integer high, Long created, Work work) {
  public String name() {
    return RepoPath.name(path);
  }

  /** Whether nothing is in it, so it has no building. */
  public boolean isEmpty() {
    return kind == Kind.EMPTY;
  }

  /** The folder it is in. */
  public String folder() {
    return RepoPath.above(path);
  }

  /** How high it is for each pixel it is wide. What has no size of its own is a square. */
  public double shape() {
    return wide != null && high != null && wide > 0 && high != 0 ? (double) high / wide : 1;
  }

  /** The same for what hangs on its building, where only a picture has its own shape. */
  public double hung() {
    return kind == Kind.IMAGE ? shape() : 1;
  }

  FileFacts with(Work known) {
    return new FileFacts(path, kind, icon, color, bytes, lines, wide, high, created, known);
  }
}
