package io.codecity.core.render;

/** Ground covered in blocks. The max edges are not included. */
public record BlockRect(int minX, int minZ, int maxX, int maxZ) {
  public boolean contains(int x, int z) {
    return x >= minX && x < maxX && z >= minZ && z < maxZ;
  }

  public BlockRect grow(int blocks) {
    return new BlockRect(minX - blocks, minZ - blocks, maxX + blocks, maxZ + blocks);
  }

  public BlockRect union(BlockRect o) {
    return new BlockRect(
        Math.min(minX, o.minX), Math.min(minZ, o.minZ),
        Math.max(maxX, o.maxX), Math.max(maxZ, o.maxZ));
  }

  public boolean overlaps(BlockRect o) {
    return minX < o.maxX && maxX > o.minX && minZ < o.maxZ && maxZ > o.minZ;
  }
}
