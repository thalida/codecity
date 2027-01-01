package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;

/**
 * Flat things over each other, such as letters over their outline. The game only tells its own
 * apart by a trick that shader packs drop, so these have real room between them.
 */
@Environment(EnvType.CLIENT)
final class Layers {
  /** How much nearer each layer is than the one under it, as a share of how far away it is. */
  static final float APART = 0.002f;

  private Layers() {}

  /** Nearer to the eye and as much smaller, which looks the same from any side and distance. */
  static void raise(PoseStack pose) {
    pose.last().pose().scaleLocal(1 - APART);
  }

  /** Letters over a line around them. What is drawn with this pose afterwards is as near as they are. */
  static void outlined(
      PoseStack pose, SubmitNodeCollector out, FormattedCharSequence line, float x, float y,
      int color, int outline) {
    Font font = Minecraft.getInstance().font;
    letters(pose, out, 0, font.prepare8xTextOutline(line, x, y, outline), Font.DisplayMode.NORMAL);
    raise(pose);
    letters(
        pose, out, 1, font.prepareText(line, x, y, color, false, false, 0),
        Font.DisplayMode.NORMAL);
  }

  /** Letters as they are, in the order given. The game would sort its own by how near they are. */
  static void letters(
      PoseStack pose, SubmitNodeCollector out, int order, Font.PreparedText line,
      Font.DisplayMode as) {
    Map<RenderType, List<TextRenderable>> sheets = new LinkedHashMap<>();
    line.visit(
        new Font.GlyphVisitor() {
          @Override
          public void acceptRenderable(TextRenderable letter) {
            sheets.computeIfAbsent(letter.renderType(as), k -> new ArrayList<>()).add(letter);
          }
        });
    sheets.forEach(
        (sheet, all) ->
            out.order(order)
                .submitCustomGeometry(
                    pose, sheet,
                    (at, to) ->
                        Safely.run(
                            "Letters",
                            () ->
                                all.forEach(
                                    l ->
                                        l.render(
                                            at.pose(), to, LightCoordsUtil.FULL_BRIGHT, false)))));
  }
}
