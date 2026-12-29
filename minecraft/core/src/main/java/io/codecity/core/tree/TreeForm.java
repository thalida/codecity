package io.codecity.core.tree;

/**
 * How a kind of tree grows, whatever its size.
 *
 * @param lean how far the top drifts sideways, for each block of height
 * @param twist how far the trunk and branches wind on their way, for each block of length
 * @param bare how much of the height has no branches, from 0 to 1
 * @param trunk how wide the trunk is at the ground, for each block of height
 * @param limbsPerBlock how many big branches it has for each block of height
 * @param rise how steeply big branches climb, in degrees
 * @param clump how wide each bunch of leaves is, for each block of the crown's width
 * @param ragged how uneven the bunches are, from 0 to 1
 * @param roots how far the roots reach over the ground, in trunk widths
 */
public record TreeForm(
    double lean,
    double twist,
    double bare,
    double trunk,
    double limbsPerBlock,
    double rise,
    double clump,
    double ragged,
    double roots) {

  /** Partway between a young tree and an old one. */
  public static TreeForm between(TreeForm young, TreeForm old, double t) {
    return new TreeForm(
        mix(young.lean, old.lean, t),
        mix(young.twist, old.twist, t),
        mix(young.bare, old.bare, t),
        mix(young.trunk, old.trunk, t),
        mix(young.limbsPerBlock, old.limbsPerBlock, t),
        mix(young.rise, old.rise, t),
        mix(young.clump, old.clump, t),
        mix(young.ragged, old.ragged, t),
        mix(young.roots, old.roots, t));
  }

  private static double mix(double a, double b, double t) {
    return a + (b - a) * t;
  }
}
