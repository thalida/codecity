package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.FileIcons;
import io.codecity.core.render.Shortened;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Vector3f;

/**
 * A name in the air with an icon in front of it, all in one line, facing whoever looks.
 *
 * @param icon its name on the sheet
 * @param iconSize how wide it is in blocks, or 0 for none
 * @param size how tall the name is, in blocks
 */
@Environment(EnvType.CLIENT)
record FloatingLabel(
    String icon, int iconColor, double iconSize, String name, double size, int fill, int outline) {
  /** Room between the two, as a share of the name's height. */
  private static final double GAP = 0.4;
  /** How far it is drawn in front of where it is, so a lamp or an awning there doesn't cut it. */
  private static final double PULL = 2;
  /** The nearest it is drawn, as a share of how far away it is. */
  private static final double NEAREST = 0.3;

  /** How tall a name is, in blocks: as asked, or less if it wouldn't fit the room. */
  static double height(String name, double asked, double room) {
    Font font = Minecraft.getInstance().font;
    return Math.min(asked, room * font.lineHeight / Math.max(1, font.width(name)));
  }

  /** How many times as wide as it is tall a name is, with an icon this much taller in front. */
  static double wide(String name, double symbol) {
    Font font = Minecraft.getInstance().font;
    return (double) font.width(name) / font.lineHeight + (symbol == 0 ? 0 : symbol + GAP);
  }

  /** A name without its middle, if it would be longer than the room next to an icon. */
  static String shortened(String name, double iconSize, double size, double room) {
    Font font = Minecraft.getInstance().font;
    double free = room - iconSize - (iconSize == 0 ? 0 : GAP * size);
    return Shortened.of(name, free / size * font.lineHeight, font::width);
  }

  /** How long all of it is, in blocks. */
  double length() {
    return wide(name, iconSize / size) * size;
  }

  /**
   * @param at its middle, from the player's eye
   * @param clear from 0, faded away, to 1
   */
  void draw(LevelSubmitContext frame, Vector3f at, double clear) {
    draw(frame, at, clear, 0);
  }

  /** @param front how much it is in front of all that's near it, like balconies, from 0 to 1 */
  void draw(LevelSubmitContext frame, Vector3f at, double clear, double front) {
    // Nearer and just as much smaller looks the same.
    double usual = Math.max(NEAREST, 1 - PULL / Math.max(PULL, at.length()));
    double nearer = usual + (NEAREST - usual) * front;
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    pose.translate(at.x * nearer, at.y * nearer, at.z * nearer);
    pose.rotate(frame.levelState().cameraRenderState.orientation);
    pose.scale((float) nearer, (float) nearer, (float) nearer);
    write(frame, clear);
    pose.popPose();
  }

  /** Writes it around where the frame's pose is, upright in its x and y. */
  void write(LevelSubmitContext frame, double clear) {
    Font font = Minecraft.getInstance().font;
    FormattedCharSequence text = Component.literal(name).getVisualOrderText();
    float unit = (float) (size / font.lineHeight);
    float mark = (float) (iconSize / size * font.lineHeight);
    float gap = iconSize == 0 ? 0 : (float) (GAP * font.lineHeight);
    float left = -(mark + gap + font.width(text)) / 2;
    int shown = (int) Math.round(255 * clear);
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    pose.scale(unit, -unit, unit);
    var out = frame.submitNodeCollector();
    out.submitText(
        pose, left + mark + gap, -font.lineHeight / 2f, text, false,
        Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, ARGB.color(shown, fill), 0,
        ARGB.color(shown, outline));
    if (iconSize > 0)
      out.submitCustomGeometry(
          pose, RenderTypes.text(IconRenderer.SHEET),
          (p, to) -> mark(to, p, left, mark, ARGB.color(shown, iconColor)));
    pose.popPose();
  }

  private void mark(VertexConsumer to, PoseStack.Pose pose, float left, float wide, int color) {
    FileIcons.Spot s = FileIcons.spot(icon);
    float half = wide / 2;
    corner(to, pose, left, -half, color, s.left(), s.top());
    corner(to, pose, left, half, color, s.left(), s.bottom());
    corner(to, pose, left + wide, half, color, s.right(), s.bottom());
    corner(to, pose, left + wide, -half, color, s.right(), s.top());
  }

  private static void corner(
      VertexConsumer to, PoseStack.Pose pose, float x, float y, int color, float u, float v) {
    to.addVertex(pose, x, y, 0).setColor(color).setUv(u, v).setLight(LightCoordsUtil.FULL_BRIGHT);
  }
}
