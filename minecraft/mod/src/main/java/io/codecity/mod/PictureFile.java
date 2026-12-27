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
 * A repo's picture as something the game can draw, squeezed into a square.
 *
 * @param high how tall it is, for each of its own widths
 * @param pattern whether it's of a file's bytes, and see-through where there is nothing
 */
@Environment(EnvType.CLIENT)
record PictureFile(int[] pixels, double high, boolean pattern) {
  /** A power of two, which the game can halve down to nothing. */
  static final int SIZE = 256;

  private static final int HALVINGS = 5;
  /** So any pair of bytes in the file can still be made out. */
  private static final double FAINTEST = 0.2;

  /** Nobody has to trust a repo not to hold a picture that would fill the memory. */
  private static final long MOST_PIXELS = 1L << 28;

  /** Fails if it's not a kind of picture that Java can read. */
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
        int skip = Math.max(1, Math.min(wide, high) / (2 * SIZE));
        some.setSourceSubsampling(skip, skip, 0, 0);
        return new PictureFile(squeezed(reader.read(0, some)), (double) high / wide, false);
      } catch (RuntimeException e) {
        throw new IOException("A damaged picture", e);
      } finally {
        reader.dispose();
      }
    }
  }

  /**
   * With its faintest marks dim and its strongest ones solid. The bytes of a compressed file
   * are all about as common as each other, which would be a plain sheet.
   */
  PictureFile asPattern() {
    int[] marks = Arrays.stream(pixels).map(ARGB::alpha).filter(a -> a > 0).sorted().toArray();
    if (marks.length == 0) return new PictureFile(pixels, high, true);
    int faint = marks[marks.length / 20];
    int strong = marks[marks.length - 1 - marks.length / 20];
    return new PictureFile(
        Arrays.stream(pixels)
            .map(p -> ARGB.color((int) (255 * mark(ARGB.alpha(p), faint, strong)), p))
            .toArray(),
        high,
        true);
  }

  private static double mark(int alpha, int faint, int strong) {
    if (alpha == 0) return 0;
    if (faint == strong) return 1;
    return Mth.clampedLerp((double) (alpha - faint) / (strong - faint), FAINTEST, 1);
  }

  private static int[] squeezed(BufferedImage image) {
    BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
    Graphics2D g = out.createGraphics();
    // Pixel art stays crisp, and anything larger gets smooth.
    boolean small = image.getWidth() <= SIZE && image.getHeight() <= SIZE;
    g.setRenderingHint(
        RenderingHints.KEY_INTERPOLATION,
        small
            ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
            : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    g.drawImage(image, 0, 0, SIZE, SIZE, null);
    g.dispose();
    return out.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
  }

  /** Makes it again whenever the game reloads what it draws with. */
  TextureProviderMipped2d texture() {
    return new TextureProviderMipped2d(HALVINGS) {
      @Override
      public TextureContents prepareState(ResourceManager resources, Identifier id) {
        NativeImage image = new NativeImage(SIZE, SIZE, false);
        for (int i = 0; i < pixels.length; i++) image.setPixel(i % SIZE, i / SIZE, pixels[i]);
        return new TextureContents(
            image, new TextureMetadataSection(false, true, MipmapStrategy.MEAN, 0));
      }
    };
  }
}
