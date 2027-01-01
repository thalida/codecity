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
 * @param widest where its crown is widest, from 0, at its foot, to 1, at its top
 * @param round how its crown narrows from there to the top: 1 is straight, 2 a ball, more is boxy
 * @param flat how high each bunch is, for each block of its width
 * @param drape how far leaves hang down under it, for each block of height
 * @param strands how many of the leaves at its underside do that, from 0 to 1
 * @param roots how far the roots reach over the ground, in trunk widths
 * @param layers how many skirts of branches stand on each other, as on an evergreen, for each block
 *     of height, where 0 is a crown of round bunches
 * @param snow how much of its top has snow on it, from 0 to 1
 * @param stems how many trunks it has
 * @param split where they part, from 0, at the ground, to 1, where the lowest branches are
 * @param dead how much of its crown, from below, only has short branches without leaves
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
    double widest,
    double round,
    double flat,
    double drape,
    double strands,
    double roots,
    double layers,
    double snow,
    int stems,
    double split,
    double dead) {

  /** Partway between a young tree and an old one. One in layers has them from the start. */
  public static TreeForm between(TreeForm young, TreeForm old, double t) {
    if (old.layers > 0) return old;
    return new TreeForm(
        mix(young.lean, old.lean, t),
        mix(young.twist, old.twist, t),
        mix(young.bare, old.bare, t),
        mix(young.trunk, old.trunk, t),
        mix(young.limbsPerBlock, old.limbsPerBlock, t),
        mix(young.rise, old.rise, t),
        mix(young.clump, old.clump, t),
        mix(young.ragged, old.ragged, t),
        mix(young.widest, old.widest, t),
        mix(young.round, old.round, t),
        mix(young.flat, old.flat, t),
        mix(young.drape, old.drape, t),
        mix(young.strands, old.strands, t),
        mix(young.roots, old.roots, t),
        mix(young.layers, old.layers, t),
        mix(young.snow, old.snow, t),
        old.stems, old.split, old.dead);
  }

  public TreeForm withSnow(double much) {
    return new TreeForm(
        lean, twist, bare, trunk, limbsPerBlock, rise, clump, ragged, widest, round, flat, drape,
        strands, roots, layers, much, stems, split, dead);
  }

  private static double mix(double a, double b, double t) {
    return a + (b - a) * t;
  }
}
