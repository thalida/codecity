package io.codecity.core.tree;

/**
 * A commit where it stands around its city, in blocks.
 *
 * @param grown from 0, made today, to 1, very long ago
 * @param when in which part of the year it was made, from 0 to 12
 * @param commit its number
 */
public record CityTree(
    int x, int z, double height, double width, double grown, double when, String commit) {

  /** No two commits have the same, so no two trees are alike. */
  public long seed() {
    return seed(commit);
  }

  static long seed(String commit) {
    return commit.chars().asLongStream().reduce(7, (all, c) -> all * 31 + c);
  }
}
