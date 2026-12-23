package io.codecity.core.style;

import io.codecity.core.render.BlockRect;
import io.codecity.core.render.BlockSink;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A finished building's blocks, in the city's coordinates, from y 1 up to its height. */
public final class BuildingModel {
  private final BlockRect area;
  private final int height;
  private final int sizeX;
  private final int sizeZ;
  private final short[] blocks;
  // Index 0 is air.
  private final List<String> names = new ArrayList<>(List.of(""));
  private final Map<String, Short> index = new HashMap<>();

  BuildingModel(BlockRect area, int height) {
    this.area = area;
    this.height = height;
    this.sizeX = area.maxX() - area.minX();
    this.sizeZ = area.maxZ() - area.minZ();
    this.blocks = new short[sizeX * sizeZ * height];
  }

  /** The ground the building and its trim can cover. */
  public BlockRect area() {
    return area;
  }

  boolean inside(int x, int y, int z) {
    return area.contains(x, z) && y >= 1 && y <= height;
  }

  private int at(int x, int y, int z) {
    return ((y - 1) * sizeZ + z - area.minZ()) * sizeX + x - area.minX();
  }

  /** The block here, or null for air. */
  public String get(int x, int y, int z) {
    if (!inside(x, y, z)) return null;
    short i = blocks[at(x, y, z)];
    return i == 0 ? null : names.get(i);
  }

  /** Null clears the spot. Anything outside the building's space is dropped. */
  void set(int x, int y, int z, String block) {
    if (!inside(x, y, z)) return;
    blocks[at(x, y, z)] =
        block == null
            ? 0
            : index.computeIfAbsent(
                block,
                b -> {
                  names.add(b);
                  return (short) (names.size() - 1);
                });
  }

  /** Every block this building uses. */
  public List<String> palette() {
    return names.subList(1, names.size());
  }

  public void render(BlockRect chunk, BlockSink out) {
    int maxX = Math.min(area.maxX(), chunk.maxX());
    int maxZ = Math.min(area.maxZ(), chunk.maxZ());
    for (int y = 1; y <= height; y++) {
      for (int z = Math.max(area.minZ(), chunk.minZ()); z < maxZ; z++) {
        for (int x = Math.max(area.minX(), chunk.minX()); x < maxX; x++) {
          short i = blocks[at(x, y, z)];
          if (i != 0) out.set(x, y, z, names.get(i));
        }
      }
    }
  }
}
