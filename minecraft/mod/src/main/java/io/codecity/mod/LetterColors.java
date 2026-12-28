package io.codecity.mod;

import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.NameLook;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.ARGB;

/**
 * The moving colors of a city's name.
 *
 * @param time in seconds, as fast as the name's settings make it go
 */
@Environment(EnvType.CLIENT)
record LetterColors(BlockLetters letters, NameLook look, GemLook light, double time) {
  /** How many dots wide the light passing over is, and how long it takes from one end to the other. */
  private static final double GLEAM_WIDE = 5;
  private static final double GLEAM_SECONDS = 6;

  /** The text's color at the top, and more of the gem's colors toward the bottom. */
  int at(int x, int row) {
    double across = (double) x / letters.wide();
    int gem = light.light(time, across);
    double down = (row - 1.0) / (BlockLetters.TALL - 1);
    int plain = blend(look.color(), gem, look.tint() * (0.35 + 0.65 * down));
    double round = letters.wide() + GLEAM_WIDE * 4;
    double at = time / GLEAM_SECONDS % 1 * round - GLEAM_WIDE;
    double off = Math.abs(x + row / 2.0 - at) / GLEAM_WIDE;
    return blend(plain, 0xffffff, look.gleam() * Math.max(0, 1 - off));
  }

  static int blend(int from, int into, double by) {
    return ARGB.srgbLerp((float) Math.clamp(by, 0, 1), from, into);
  }
}
