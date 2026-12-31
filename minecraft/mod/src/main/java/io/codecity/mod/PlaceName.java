package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Floats a name over the way out: the atlas in the lobby, the portal back in a city. */
@Environment(EnvType.CLIENT)
final class PlaceName {
  private PlaceName() {}

  static void start() {
    LevelRenderEvents.COLLECT_SUBMITS.register(
        at -> Safely.run("Place name", () -> draw(at)));
    ClientTickEvents.END_LEVEL_TICK.register(
        level -> Safely.run("Atlas letters", () -> letters(level)));
  }

  /** The game only sends them from bookshelves right by the table, and these stand farther. */
  private static void letters(ClientLevel level) {
    CityIcons city = IconRenderer.here();
    if (city == null || !CityWorlds.isLobby(level)) return;
    CityIcons.Sign atlas = city.sign();
    RandomSource random = level.getRandom();
    double due = SettingsLoader.atlasLetters() / level.tickRateManager().tickrate();
    for (int i = Mth.floor(due + random.nextDouble()); i > 0; i--) {
      double way = random.nextDouble() * Mth.TWO_PI;
      double far = atlas.wide() * (1 + random.nextDouble()) / 2;
      // They end where they're put, and begin as far off as their speed says.
      level.addParticle(
          ParticleTypes.ENCHANT, atlas.x(), atlas.y() + 1, atlas.z(), Math.cos(way) * far,
          random.nextDouble() - 1, Math.sin(way) * far);
    }
  }

  private static void draw(LevelSubmitContext frame) {
    CityIcons city = IconRenderer.here();
    if (city == null || SettingsLoader.mostStreetNames() == 0) return;
    CityIcons.Sign sign = city.sign();
    double asked = sign.wide() * SettingsLoader.streetNameSize();
    double height =
        FloatingLabel.height(sign.name(), asked, sign.wide() * SettingsLoader.streetNameRoom());
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    Vec3 at = new Vec3(sign.x(), sign.y() + height, sign.z()).subtract(eye);
    double most =
        SettingsLoader.streetNameScreen() * CityName.screenWide() * at.length()
            / FloatingLabel.wide(sign.name(), 0);
    boolean atlas = CityWorlds.isLobby(Minecraft.getInstance().level);
    new FloatingLabel(
            "", 0, 0, sign.name(), Math.min(height, most),
            atlas ? SettingsLoader.atlasNameColor() : SettingsLoader.streetNameColor(),
            atlas ? SettingsLoader.atlasNameEdge() : SettingsLoader.streetNameOutline())
        .draw(frame, at.toVector3f(), SettingsLoader.streetNameFade().clear(at.length(), 0));
  }
}
