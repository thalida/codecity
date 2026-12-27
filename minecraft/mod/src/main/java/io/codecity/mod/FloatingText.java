package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Vector3f;

/** Writes a name in the air, facing whoever looks. */
@Environment(EnvType.CLIENT)
final class FloatingText {
  private FloatingText() {}

  /** How tall a name is, in blocks: as asked, or less if it wouldn't fit the room. */
  static double height(String name, double asked, double room) {
    Font font = Minecraft.getInstance().font;
    return Math.min(asked, room * font.lineHeight / Math.max(1, font.width(name)));
  }

  /**
   * @param at the middle of the name, from the player's eye
   * @param clear from 0, faded away, to 1
   */
  static void draw(
      LevelSubmitContext frame, Vector3f at, String name, double height, int fill, int outline,
      double clear) {
    Font font = Minecraft.getInstance().font;
    FormattedCharSequence text = Component.literal(name).getVisualOrderText();
    float size = (float) height / font.lineHeight;
    int shown = (int) Math.round(255 * clear);
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    pose.translate(at.x, at.y, at.z);
    pose.rotate(frame.levelState().cameraRenderState.orientation);
    pose.scale(size, -size, size);
    frame
        .submitNodeCollector()
        .submitText(
            pose, -font.width(text) / 2f, -font.lineHeight / 2f, text, false,
            Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT,
            ARGB.color(shown, fill), 0, ARGB.color(shown, outline));
    pose.popPose();
  }
}
