package io.codecity.mod;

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
    return FloatingText.height(
        s.name(),
        s.width() * SettingsLoader.streetNameSize(),
        s.width() * SettingsLoader.streetNameRoom());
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
    for (Nearest<CityIcons.Street> n : near)
      FloatingText.draw(
          frame, n.at(), n.what().name(), height(n.what()), fill, outline, n.clear());
  }
}
