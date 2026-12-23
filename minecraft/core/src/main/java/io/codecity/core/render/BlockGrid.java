package io.codecity.core.render;

import io.codecity.core.layout.Rect;

/** Turns CodeCity units into blocks. The layout's y is Minecraft's z. */
public final class BlockGrid {
  public static final int UNITS_PER_BLOCK = 4;
  public static final int BLOCKS_PER_FLOOR = 4;

  private BlockGrid() {}

  /** Rounds an edge, never a size, so things that touch still touch. */
  public static int edge(double units) {
    return (int) Math.floor(units / UNITS_PER_BLOCK + 0.5);
  }

  public static BlockRect of(Rect r) {
    return new BlockRect(
        edge(r.x() - r.w() / 2), edge(r.y() - r.d() / 2),
        edge(r.x() + r.w() / 2), edge(r.y() + r.d() / 2));
  }
}
