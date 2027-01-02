package io.codecity.mod;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProviderMipped2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * A repo's picture, before it is painted in blocks.
 *
 * @param as how it's painted
 */
@Environment(EnvType.CLIENT)
record PictureFile(BufferedImage image, As as) {
  /** Only a picture has colors of its own. The others are marks on the color of their file. */
  enum As {
    PICTURE,
    LETTER,
    PATTERN
  }

  /** Larger pictures are read with rows and columns left out, down to about this. */
  private static final int ENOUGH = 1024;

  /** So any pair of bytes in the file can still be made out. */
  private static final double FAINTEST = 0.2;

  /** Nobody has to trust a repo not to hold a picture that would fill the memory. */
  private static final long MOST_PIXELS = 1L << 28;

  /** Whether it's a kind of picture that Java can read. */
  static boolean isKnown(byte[] file) throws IOException {
    try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(file))) {
      return ImageIO.getImageReaders(in).hasNext();
    }
  }

  /** Fails if it isn't one that Java can read. */
  static PictureFile read(byte[] file) throws IOException {
    try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(file))) {
      Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
      if (!readers.hasNext()) throw new IOException("Not a picture Java knows");
      ImageReader reader = readers.next();
      try {
        reader.setInput(in, true, true);
        int wide = reader.getWidth(0);
        int high = reader.getHeight(0);
        if ((long) wide * high > MOST_PIXELS) throw new IOException("Too many pixels");
        ImageReadParam some = reader.getDefaultReadParam();
        int skip = Math.max(1, Math.min(wide, high) / ENOUGH);
        some.setSourceSubsampling(skip, skip, 0, 0);
        return new PictureFile(reader.read(0, some), As.PICTURE);
      } catch (RuntimeException e) {
        throw new IOException("A damaged picture", e);
      } finally {
        reader.dispose();
      }
    }
  }

  boolean marks() {
    return as != As.PICTURE;
  }

  PictureFile asLetter() {
    return new PictureFile(image, As.LETTER);
  }

  /**
   * With its faintest marks dim and its strongest ones solid. The bytes of a compressed file
   * are all about as common as each other, which would be a plain sheet.
   */
  PictureFile asPattern() {
    int wide = image.getWidth();
    int high = image.getHeight();
    int[] pixels = image.getRGB(0, 0, wide, high, null, 0, wide);
    int[] marks = Arrays.stream(pixels).map(ARGB::alpha).filter(a -> a > 0).sorted().toArray();
    if (marks.length == 0) return new PictureFile(image, As.PATTERN);
    int faint = marks[marks.length / 20];
    int strong = marks[marks.length - 1 - marks.length / 20];
    BufferedImage out = new BufferedImage(wide, high, BufferedImage.TYPE_INT_ARGB);
    for (int i = 0; i < pixels.length; i++)
      out.setRGB(
          i % wide, i / wide,
          ARGB.color((int) (255 * mark(ARGB.alpha(pixels[i]), faint, strong)), 0xFFFFFF));
    return new PictureFile(out, As.PATTERN);
  }

  private static double mark(int alpha, int faint, int strong) {
    if (alpha == 0) return 0;
    if (faint == strong) return 1;
    return Mth.clampedLerp((double) (alpha - faint) / (strong - faint), FAINTEST, 1);
  }

  /**
   * Painted like the game's own paintings: a few large pixels on every block.
   *
   * @param wide how many blocks across it is
   * @param pixels how many each block has along a side, a power of two
   * @param behind the color under it
   * @param marks the color of a pattern
   */
  TextureProviderMipped2d texture(int wide, int high, int pixels, int behind, int marks) {
    int w = wide * pixels;
    int[] painted = painted(w, high * pixels, behind, marks);
    // The game halves it for the distance, down to one pixel for each block.
    return new TextureProviderMipped2d(Integer.numberOfTrailingZeros(pixels)) {
      @Override
      public TextureContents prepareState(ResourceManager resources, Identifier id) {
        NativeImage out = new NativeImage(w, painted.length / w, false);
        for (int i = 0; i < painted.length; i++) out.setPixel(i % w, i / w, painted[i]);
        return new TextureContents(
            out, new TextureMetadataSection(false, true, MipmapStrategy.MEAN, 0));
      }
    };
  }

  private int[] painted(int w, int h, int behind, int marks) {
    BufferedImage small = image;
    // By halves, since one big step would leave most of it out.
    while (as != As.PATTERN && small.getWidth() >= 2 * w && small.getHeight() >= 2 * h)
      small = scaled(small, small.getWidth() / 2, small.getHeight() / 2, true);
    // Small pixel art stays sharp, and so does a pattern.
    boolean smooth = as == As.LETTER || as == As.PICTURE && small.getWidth() > w;
    small = scaled(small, w, h, smooth);
    int[] out = small.getRGB(0, 0, w, h, null, 0, w);
    for (int i = 0; i < out.length; i++) {
      int over = marks() ? ARGB.color(ARGB.alpha(out[i]), marks) : out[i];
      out[i] = ARGB.alphaBlend(ARGB.opaque(behind), over);
    }
    return out;
  }

  private static BufferedImage scaled(BufferedImage from, int w, int h, boolean smooth) {
    BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = out.createGraphics();
    g.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION,
        smooth
            ? RenderingHints.VALUE_INTERPOLATION_BILINEAR
            : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    g.drawImage(from, 0, 0, w, h, null);
    g.dispose();
    return out;
  }
}
