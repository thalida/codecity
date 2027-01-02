package io.codecity.core.render;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Ground covered in blocks. The max edges are not included. */
public record BlockRect(int minX, int minZ, int maxX, int maxZ) {
  public boolean contains(int x, int z) {
    return x >= minX && x < maxX && z >= minZ && z < maxZ;
  }

  /** The same ground as so many single blocks, in far fewer pieces that don't overlap. */
  public static List<BlockRect> joined(Collection<BlockRect> blocks) {
    List<BlockRect> rows = new ArrayList<>();
    for (BlockRect b :
        blocks.stream()
            .distinct()
            .sorted(Comparator.comparingInt(BlockRect::minZ).thenComparingInt(BlockRect::minX))
            .toList()) {
      BlockRect last = rows.isEmpty() ? null : rows.getLast();
      if (last != null && last.minZ == b.minZ && last.maxX == b.minX)
        rows.set(rows.size() - 1, last.union(b));
      else rows.add(b);
    }
    // Rows that are as wide as the one north of them go together with it.
    Map<BlockRect, BlockRect> open = new HashMap<>();
    List<BlockRect> out = new ArrayList<>();
    for (BlockRect row : rows) {
      BlockRect over =
          open.remove(new BlockRect(row.minX, row.minZ - 1, row.maxX, row.minZ));
      if (over != null) out.remove(over);
      BlockRect all = over == null ? row : over.union(row);
      out.add(all);
      open.put(row, all);
    }
    return out;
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

  /** How many blocks it is to the closest of these, or endless without any. */
  public static double away(Collection<BlockRect> all, int x, int z) {
    double near = Double.POSITIVE_INFINITY;
    for (BlockRect r : all) near = Math.min(near, r.distance(x, z));
    return near;
  }

  /** What takes the two numbers of a chunk. */
  public interface Chunks {
    void at(int chunkX, int chunkZ);
  }

  /** Every chunk that some of it lies in, from west to east. */
  public void chunks(Chunks use) {
    for (int cx = minX >> 4; cx <= (maxX - 1) >> 4; cx++)
      for (int cz = minZ >> 4; cz <= (maxZ - 1) >> 4; cz++) use.at(cx, cz);
  }

  /**
   * What is left of a strip that something crosses, or that runs into it: the longer side.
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
