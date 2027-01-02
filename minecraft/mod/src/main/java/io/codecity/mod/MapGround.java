package io.codecity.mod;

import io.codecity.core.render.Relief;
import io.codecity.core.render.Rises;
import io.codecity.core.settings.MapColors;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.material.MapColor;

/** The land on a night map: one color, with big patches a bit lighter where it is high. */
@Environment(EnvType.CLIENT)
final class MapGround {
  private static final int FINEST = 4;
  /** What a square looks at around it, in squares, so small bumps don't show. */
  private static final int[] AROUND = {-2, 0, 2};
  private static final int MOST_KEPT = 8;

  private record Key(Relief relief, MapColors colors, int cell) {}

  private static final Map<Key, MapGround> KEPT = new HashMap<>();

  private final Relief relief;
  private final MapColors colors;
  private final int cell;
  private final int across;
  private final Rises rises;
  /** Worked out when first seen. */
  private final int[] painted;

  private MapGround(Key key) {
    relief = key.relief;
    colors = key.colors;
    cell = key.cell;
    across = Math.ceilDiv(relief.across() * relief.step(), cell);
    rises = relief.rises();
    painted = new int[across * across];
  }

  /** @param shown how many blocks of it are on the map */
  static MapGround of(Relief relief, MapColors colors, double shown) {
    int cell = FINEST;
    while (shown / cell > colors.detail()) cell *= 2;
    Key key = new Key(relief, colors, cell);
    if (KEPT.size() >= MOST_KEPT && !KEPT.containsKey(key)) KEPT.clear();
    return KEPT.computeIfAbsent(key, MapGround::new);
  }

  static void forget() {
    KEPT.clear();
  }

  /** How many blocks across a square is. */
  int cell() {
    return cell;
  }

  int column(double x) {
    return Math.clamp((int) Math.floor((x - relief.west()) / cell), 0, across - 1);
  }

  int row(double z) {
    return Math.clamp((int) Math.floor((z - relief.north()) / cell), 0, across - 1);
  }

  int color(int column, int row) {
    int at = row * across + column;
    if (painted[at] == 0) painted[at] = paint(column, row);
    return painted[at];
  }

  private int paint(int column, int row) {
    if (!relief.has(relief.west() + (column + 0.5) * cell, relief.north() + (row + 0.5) * cell))
      return 0;
    double high = 0;
    for (int right : AROUND)
      for (int down : AROUND)
        high +=
            relief.at(
                relief.west() + (column + right + 0.5) * cell,
                relief.north() + (row + down + 0.5) * cell);
    high /= AROUND.length * AROUND.length;
    // Three calm tones: the upper half of hills, the lower half of dips, and all between.
    MapColor.Brightness light =
        rises.hill(high).step(2) > 0
            ? MapColor.Brightness.HIGH
            : rises.dip(high).step(2) > 0 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL;
    double full = (double) light.modifier / MapColor.Brightness.NORMAL.modifier;
    float bright = (float) (1 + (full - 1) * colors.hills());
    return ARGB.scaleRGB(ARGB.opaque(colors.grass()), bright);
  }
}
