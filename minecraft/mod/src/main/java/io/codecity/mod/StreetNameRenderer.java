package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Floats each street's name where it meets its parent street, always facing whoever looks. */
@Environment(EnvType.CLIENT)
public final class StreetNameRenderer {
  private static Supplier<List<CityIcons.Street>> more = List::of;

  private StreetNameRenderer() {}

  static void start() {
    LevelRenderEvents.COLLECT_SUBMITS.register(StreetNameRenderer::draw);
  }

  /** Shows names in more places than cities. */
  public static void alsoShow(Supplier<List<CityIcons.Street>> there) {
    more = there;
  }

  /** How tall a name is, in blocks. A long one is smaller, so it stays over its own street. */
  public static double height(CityIcons.Street s) {
    Font font = Minecraft.getInstance().font;
    double fits = (double) s.width() * font.lineHeight / font.width(s.name());
    return Math.min(s.width() * SettingsLoader.streetNameSize(), fits);
  }

  private static Vec3 middle(CityIcons.Street s) {
    return new Vec3(s.x(), s.y() + SettingsLoader.streetNameHeight() + height(s) / 2, s.z());
  }

  /** Room for the name whichever way it faces. */
  private static AABB space(CityIcons.Street s, Font font) {
    double wide = height(s) * font.width(s.name()) / font.lineHeight;
    return AABB.ofSize(middle(s), wide, height(s), wide);
  }

  private static void draw(LevelSubmitContext frame) {
    int most = SettingsLoader.mostStreetNames();
    if (most == 0) return;
    List<CityIcons.Street> all = new ArrayList<>(IconRenderer.streets());
    all.addAll(more.get());
    if (all.isEmpty()) return;
    Font font = Minecraft.getInstance().font;
    var camera = frame.levelState().cameraRenderState;
    var near =
        Nearest.of(
            all,
            StreetNameRenderer::middle,
            s -> camera.cullFrustum.isVisible(space(s, font)),
            camera.pos,
            most);
    int fill = SettingsLoader.streetNameColor();
    int outline = SettingsLoader.streetNameOutline();
    PoseStack pose = frame.poseStack();
    for (Nearest<CityIcons.Street> n : near) {
      FormattedCharSequence text = Component.literal(n.what().name()).getVisualOrderText();
      float size = (float) height(n.what()) / font.lineHeight;
      int clear = (int) Math.round(255 * n.clear());
      pose.pushPose();
      pose.translate(n.at().x, n.at().y, n.at().z);
      pose.rotate(camera.orientation);
      pose.scale(size, -size, size);
      frame
          .submitNodeCollector()
          .submitText(
              pose, -font.width(text) / 2f, -font.lineHeight / 2f, text, false,
              Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT,
              ARGB.color(clear, fill), 0, ARGB.color(clear, outline));
      pose.popPose();
    }
  }
}
