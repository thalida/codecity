package io.codecity.mod;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * A line of text as dots, from the game's own letters, or those of a resource pack.
 *
 * @param dots by row from the top, then by column, with an empty one all around
 */
@Environment(EnvType.CLIENT)
record BlockLetters(String text, boolean[][] dots) {
  private static final Identifier FONT =
      Identifier.withDefaultNamespace("textures/font/ascii.png");
  /** Letters on the picture each way, and dots in a letter each way. */
  private static final int ACROSS = 16;
  static final int TALL = 8;
  private static final int SPACE = 3;

  static BlockLetters of(String text) throws IOException {
    // The picture has plain letters only, so an accent is left off.
    String plain = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    List<boolean[]> columns = new ArrayList<>();
    try (InputStream in = Minecraft.getInstance().getResourceManager().open(FONT);
        NativeImage picture = NativeImage.read(in)) {
      for (int i = 0; i < plain.length(); i++) {
        columns.add(new boolean[TALL]);
        char c = plain.charAt(i);
        columns.addAll(letter(picture, c > ' ' && c <= '~' ? c : c == ' ' ? c : '?'));
      }
    }
    columns.add(new boolean[TALL]);
    boolean[][] dots = new boolean[TALL + 2][columns.size()];
    for (int x = 0; x < columns.size(); x++)
      for (int y = 0; y < TALL; y++) dots[y + 1][x] = columns.get(x)[y];
    return new BlockLetters(text, dots);
  }

  /** Its columns, up to the last with anything in it. */
  private static List<boolean[]> letter(NativeImage picture, char c) {
    List<boolean[]> columns = new ArrayList<>();
    int cell = picture.getWidth() / ACROSS;
    int wide = c == ' ' ? SPACE : 0;
    for (int x = 0; x < TALL; x++) {
      boolean[] column = new boolean[TALL];
      for (int y = 0; y < TALL; y++) {
        int px = c % ACROSS * cell + (2 * x + 1) * cell / (2 * TALL);
        int py = c / ACROSS * cell + (2 * y + 1) * cell / (2 * TALL);
        column[y] = picture.getPixel(px, py) >>> 24 > 127;
        if (column[y]) wide = x + 1;
      }
      columns.add(column);
    }
    return columns.subList(0, wide);
  }

  int wide() {
    return dots[0].length;
  }

  boolean has(int x, int y) {
    return y >= 0 && y < dots.length && x >= 0 && x < wide() && dots[y][x];
  }

  /** Whether the dark edge covers this dot: it is a letter's, or touches one. */
  boolean edged(int x, int y) {
    for (int dy = -1; dy <= 1; dy++)
      for (int dx = -1; dx <= 1; dx++) if (has(x + dx, y + dy)) return true;
    return false;
  }
}
