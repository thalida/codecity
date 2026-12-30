package io.codecity.core.render;

/** Ground covered in blocks. The max edges are not included. */
public record BlockRect(int minX, int minZ, int maxX, int maxZ) {
  public boolean contains(int x, int z) {
    return x >= minX && x < maxX && z >= minZ && z < maxZ;
  }

  public long area() {
    return (long) (maxX - minX) * (maxZ - minZ);
  }

  public BlockRect grow(int blocks) {
    return new BlockRect(minX - blocks, minZ - blocks, maxX + blocks, maxZ + blocks);
  }

  public BlockRect union(BlockRect o) {
    return new BlockRect(
        Math.min(minX, o.minX), Math.min(minZ, o.minZ),
        Math.max(maxX, o.maxX), Math.max(maxZ, o.maxZ));
  }

  /** How many blocks away a spot is, or 0 if it is covered. */
  public double distance(int x, int z) {
    double dx = Math.max(0, Math.max(minX - x, x - maxX + 1));
    double dz = Math.max(0, Math.max(minZ - z, z - maxZ + 1));
    return Math.sqrt(dx * dx + dz * dz);
  }

  /**
   * What is left of a strip where something wider crosses it, or runs into its end: the longer side.
   *
   * @param along whether the strip runs from west to east
   */
  public BlockRect upTo(BlockRect o, boolean along) {
    if (!overlaps(o)) return this;
    if (along)
      return o.minX - minX > maxX - o.maxX
          ? new BlockRect(minX, minZ, o.minX, maxZ)
          : new BlockRect(Math.min(o.maxX, maxX), minZ, maxX, maxZ);
    return o.minZ - minZ > maxZ - o.maxZ
        ? new BlockRect(minX, minZ, maxX, o.minZ)
        : new BlockRect(minX, Math.min(o.maxZ, maxZ), maxX, maxZ);
  }

  public boolean overlaps(BlockRect o) {
    return minX < o.maxX && maxX > o.minX && minZ < o.maxZ && maxZ > o.minZ;
  }
}
