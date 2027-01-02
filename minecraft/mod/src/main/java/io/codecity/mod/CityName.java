package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.amount.Fade;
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
  /** From this steep, looking up counts as looking at the very top. */
  private static final double STEEPEST = Math.toRadians(89);

  /** Right under it the name only comes this much nearer, or it would be inside whoever looks. */
  private static final double NEAREST = 0.2;

  /** How far up it is now, and since when. */
  private static double up;
  private static double since;
  private static CityIcons.Gem over;
  private static BlockLetters last = new BlockLetters("", new boolean[1][0]);

  private CityName() {}

  static void draw(LevelSubmitContext frame, CityIcons.Gem gem, GemLook light, double now) {
    NameLook look = SettingsLoader.cityName();
    double shown = look.opacity() * CityTitle.after();
    if (look.size() == 0 || shown == 0 || gem.name().isEmpty()) return;
    BlockLetters letters = letters(gem.name());
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    double aside = Math.hypot(gem.x() - eye.x, gem.z() - eye.z);
    double high = height(gem, look, light, letters, frame.levelState().cameraRenderState.xRot, eye, aside, now);
    double far = Math.hypot(aside, gem.y() + high - eye.y);
    double dot = tall(look, letters, far) / BlockLetters.TALL;
    // Nearer and just as much smaller looks the same, and the game draws nothing far away.
    double reach = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0;
    float nearer = (float) Math.min(1, reach / Math.max(1, far));
    nearer *= (float) beforeBeam(light, dot * BlockLetters.TALL, aside);
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    pose.scale(nearer, nearer, nearer);
    pose.translate(gem.x() - eye.x, gem.y() + high - eye.y, gem.z() - eye.z);
    // As upright as the screen itself, so it never turns over for someone right under it.
    pose.rotate(frame.levelState().cameraRenderState.orientation);
    pose.scale((float) dot, (float) dot, (float) dot);
    pose.translate(-letters.wide() / 2.0, 0, 0);
    double time = now * look.speed();
    // Shader packs make what is this bright glow on its own.
    double shine = Shaders.isOn() ? look.shaded() : 1;
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            pose, RenderTypes.debugQuads(),
            (p, to) -> {
              LetterColors colors = new LetterColors(letters, look, light, time);
              new Drawing(p, to, letters, look, colors, shown, shine).all();
            });
    pose.popPose();
  }

  /** How much nearer it has to be, and as much smaller, for the beam to pass behind its letters. */
  private static double beforeBeam(GemLook light, double tall, double aside) {
    double out = GemRenderer.beamReach(light, aside) + tall;
    return Math.max(NEAREST, 1 - out / Math.max(1, aside));
  }

  private static double tall(NameLook look, BlockLetters letters, double away) {
    return look.tall((double) letters.wide() / BlockLetters.TALL, away, screenWide(), screenHigh());
  }

  /** How many blocks of what is one block away the screen shows from side to side. */
  static double screenWide() {
    var window = Minecraft.getInstance().getWindow();
    return screenHigh() * window.getWidth() / window.getHeight();
  }

  private static double screenHigh() {
    // Not what the game widens it to for running, or a name would shrink and grow with it.
    return 2 * Math.tan(Math.toRadians(Minecraft.getInstance().options.fov().get()) / 2);
  }

  /** Where someone looks along the gem's beam. */
  private static double height(
      CityIcons.Gem gem, NameLook look, GemLook light, BlockLetters letters, float pitch, Vec3 eye,
      double aside, double now) {
    double looks = Math.min(STEEPEST, Math.toRadians(-pitch));
    double looked = eye.y + Math.tan(looks) * aside - gem.y();
    double top = light.top(gem.street());
    // As tall as it was in the last frame, which is as good as now.
    double was = gem.equals(over) ? up : Math.max(top, looked);
    double tall = tall(look, letters, Math.hypot(aside, gem.y() + was - eye.y));
    double wanted = look.at(looked, top, tall);
    if (!gem.equals(over)) up = wanted;
    else up = Fade.near(up, wanted, look.follow(), now - since);
    over = gem;
    since = now;
    return up;
  }

  static BlockLetters letters(String name) {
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
      PoseStack.Pose pose, VertexConsumer to, BlockLetters letters, NameLook look,
      LetterColors colors, double shown, double light) {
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
      int color = colors.at(x, row);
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
      int seen =
          ARGB.color((int) Math.round(255 * shown), LetterColors.blend(0, color, bright * light));
      for (int i = 0; i < corners.length; i += 3)
        to.addVertex(pose, corners[i], corners[i + 1], corners[i + 2]).setColor(seen);
    }
  }
}
