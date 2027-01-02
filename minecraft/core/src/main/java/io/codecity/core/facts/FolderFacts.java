package io.codecity.core.facts;

/**
 * Everything known about a folder. One without files looks like the folder it is in.
 *
 * @param path from the top of the repo, which is itself {@link RepoPath#TOP}
 * @param name the repo's own for the top one
 * @param depth how many folders down from the top one's 0
 * @param inside how many files are in it at any depth, which is how big it is
 * @param folders how many folders in it have any files
 * @param beside how many files are right in it, and so beside its street
 */
public record FolderFacts(
    String path, String name, int depth, int inside, int folders, int beside,
    Work work) {
  /** Whether it is the repo itself. */
  public boolean isRepo() {
    return depth == 0;
  }

  /** The folder it is in. */
  public String folder() {
    return RepoPath.above(path);
  }
}
