package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.NameLook;
import io.codecity.core.settings.SettingsLoader;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

/** The city's name over its gem, in solid letters like those of the game's own title. */
@Environment(EnvType.CLIENT)
final class CityName {
  /** How bright the game itself draws a block's sides, bottom and top. */
  private static final double SIDE = 0.6;
  private static final double BOTTOM = 0.5;
  private static final double TOP = 1;
  /** Dots the light passing over is wide, and how much of its round it is out of sight. */
  private static final double GLEAM_WIDE = 5;
  private static final double GLEAM_SECONDS = 6;

  private static BlockLetters last = new BlockLetters("", new boolean[1][0]);

  private CityName() {}

  static void draw(LevelSubmitContext frame, CityIcons.Gem gem, GemLook light, double now) {
    NameLook look = SettingsLoader.cityName();
    if (look.size() == 0 || look.opacity() == 0 || gem.name().isEmpty()) return;
    BlockLetters letters = letters(gem.name());
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    double far = Math.hypot(gem.x() - eye.x, gem.z() - eye.z);
    double dot =
        look.size() / BlockLetters.TALL
            * Math.min(1, look.widest() * BlockLetters.TALL / letters.wide())
            * Math.max(1, far / look.far());
    // Nearer and just as much smaller looks the same, and the game draws nothing far away.
    double reach = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0;
    float nearer = (float) Math.min(1, reach / Math.max(1, far));
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    pose.scale(nearer, nearer, nearer);
    pose.translate(gem.x() - eye.x, gem.y() + look.up() - eye.y, gem.z() - eye.z);
    // Turned but never tilted, so it stands in the air like something built there.
    pose.rotateDegrees(
        Axis.YP, (float) Math.toDegrees(Math.atan2(eye.x - gem.x(), eye.z - gem.z())));
    pose.scale((float) dot, (float) dot, (float) dot);
    pose.translate(-letters.wide() / 2.0, 0, 0);
    double time = now * look.speed();
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            pose, RenderTypes.debugQuads(),
            (p, to) -> new Drawing(p, to, letters, look, light, time).all());
    pose.popPose();
  }

  private static BlockLetters letters(String name) {
    if (last.text().equals(name)) return last;
    try {
      last = BlockLetters.of(name);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return last;
  }

  /** One frame of it. Each dot is a block, with only its sides that can be seen. */
  private record Drawing(
      PoseStack.Pose pose, VertexConsumer to, BlockLetters letters, NameLook look, GemLook light,
      double time) {
    void all() {
      int tall = letters.dots().length;
      for (int row = 0; row < tall; row++)
        for (int x = 0; x < letters.wide(); x++) {
          int y = tall - 1 - row;
          if (letters.has(x, row)) letter(x, y, row);
          if (letters.edged(x, row)) edge(x, y, row);
        }
    }

    private void letter(int x, int y, int row) {
      int color = color(x, row);
      float deep = (float) look.deep();
      front(x, y, deep, color);
      sides(
          x, y, 0, deep, color, letters.has(x - 1, row), letters.has(x + 1, row),
          letters.has(x, row - 1), letters.has(x, row + 1));
    }

    private void edge(int x, int y, int row) {
      if (!letters.has(x, row)) front(x, y, 0, look.edge());
      sides(
          x, y, -1, 0, look.edge(), letters.edged(x - 1, row), letters.edged(x + 1, row),
          letters.edged(x, row - 1), letters.edged(x, row + 1));
    }

    /** The text's color at the top, and more of the gem's colors toward the bottom. */
    private int color(int x, int row) {
      double across = (double) x / letters.wide();
      int gem = light.light(time, across);
      double down = (row - 1.0) / (BlockLetters.TALL - 1);
      int plain = blend(look.color(), gem, look.tint() * (0.35 + 0.65 * down));
      double round = letters.wide() + GLEAM_WIDE * 4;
      double at = time / GLEAM_SECONDS % 1 * round - GLEAM_WIDE;
      double off = Math.abs(x + row / 2.0 - at) / GLEAM_WIDE;
      return blend(plain, 0xffffff, look.gleam() * Math.max(0, 1 - off));
    }

    private static int blend(int from, int into, double by) {
      return ARGB.srgbLerp((float) Math.clamp(by, 0, 1), from, into);
    }

    private void front(float x, float y, float z, int color) {
      side(color, 1, x, y, z, x + 1, y, z, x + 1, y + 1, z, x, y + 1, z);
    }

    private void sides(
        float x, float y, float back, float front, int color, boolean left, boolean right,
        boolean above, boolean below) {
      if (back == front) return;
      if (!left) side(color, SIDE, x, y, back, x, y, front, x, y + 1, front, x, y + 1, back);
      if (!right)
        side(
            color, SIDE, x + 1, y, front, x + 1, y, back, x + 1, y + 1, back, x + 1, y + 1, front);
      if (!above)
        side(color, TOP, x, y + 1, front, x + 1, y + 1, front, x + 1, y + 1, back, x, y + 1, back);
      if (!below) side(color, BOTTOM, x, y, back, x + 1, y, back, x + 1, y, front, x, y, front);
    }

    private void side(int color, double bright, float... corners) {
      int shown =
          ARGB.color(
              (int) Math.round(255 * look.opacity()), blend(0, color, bright));
      for (int i = 0; i < corners.length; i += 3)
        to.addVertex(pose, corners[i], corners[i + 1], corners[i + 2]).setColor(shown);
    }
  }
}
