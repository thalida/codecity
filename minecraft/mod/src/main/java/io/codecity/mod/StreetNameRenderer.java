package io.codecity.mod;

import io.codecity.core.city.FileIcons;
import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Floats the name of the street ahead over every entrance, always facing whoever looks. */
@Environment(EnvType.CLIENT)
public final class StreetNameRenderer {
  private static Supplier<List<CityIcons.Street>> more = List::of;

  private StreetNameRenderer() {}

  static void start() {
    LevelRenderEvents.COLLECT_SUBMITS.register(
        at -> Safely.run("Street names", () -> draw(at)));
  }

  /** Shows names in more places than cities. */
  public static void alsoShow(Supplier<List<CityIcons.Street>> there) {
    more = there;
  }

  /**
   * A name as someone sees it from where they are.
   *
   * @param height in blocks. A long one is smaller, so it stays over its own street
   */
  private record Shown(String name, double height, Vec3 middle) {
    private static Shown of(CityIcons.Street s, Vec3 eye) {
      String name = s.seenFrom(eye);
      double height =
          FloatingLabel.height(
              name,
              s.width() * SettingsLoader.streetNameSize(),
              s.width() * SettingsLoader.streetNameRoom());
      double up = SettingsLoader.streetNameHeight() + height / 2;
      return new Shown(name, height, new Vec3(s.x(), s.y() + up, s.z()));
    }

    /** Room for the name whichever way it faces. */
    private AABB space(Font font) {
      double wide = height * font.width(name) / font.lineHeight;
      return AABB.ofSize(middle, wide, height, wide);
    }
  }

  /** Where its name floats. */
  static AABB sign(CityIcons.Street s, Vec3 eye) {
    return Shown.of(s, eye).space(Minecraft.getInstance().font);
  }

  private static void draw(LevelSubmitContext frame) {
    int most = SettingsLoader.mostStreetNames();
    if (most == 0) return;
    var camera = frame.levelState().cameraRenderState;
    List<Shown> all =
        Stream.concat(IconRenderer.streets().stream(), more.get().stream())
            .map(s -> Shown.of(s, camera.pos))
            .toList();
    if (all.isEmpty()) return;
    Font font = Minecraft.getInstance().font;
    var near =
        Nearest.of(
            all, Shown::middle, s -> camera.cullFrustum.isVisible(s.space(font)), camera.pos, most);
    int fill = SettingsLoader.streetNameColor();
    int outline = SettingsLoader.streetNameOutline();
    double symbol = SettingsLoader.streetSymbol();
    for (Nearest<Shown> n : near) {
      double size = n.what().height();
      new FloatingLabel(
              FileIcons.FOLDER, ARGB.opaque(fill), size * symbol, n.what().name, size, fill, outline)
          .draw(frame, n.at(), n.clear());
    }
  }
}
