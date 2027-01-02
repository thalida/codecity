package io.codecity.core.facts;

/** Where files and folders are in their repo, as text from its top. */
public final class RepoPath {
  /** The repo itself, the folder everything is in. */
  public static final String TOP = ".";

  private RepoPath() {}

  /** What it is called in its folder. */
  public static String name(String path) {
    return path.substring(path.lastIndexOf('/') + 1);
  }

  /** The folder it is in. The repo is in itself. */
  public static String above(String path) {
    int slash = path.lastIndexOf('/');
    return slash >= 0 ? path.substring(0, slash) : TOP;
  }
}
