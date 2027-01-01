package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.SkyLook;
import java.util.function.BooleanSupplier;
import java.util.function.UnaryOperator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * A city's fog, light, particles and music as the game's own settings of a place. The fog closes in
 * on streets that were left alone, and what no lamp lights is dimmed so the lamps stand out.
 */
@Environment(EnvType.CLIENT)
public final class CityAir {
  private static BooleanSupplier clear = () -> false;

  private CityAir() {}

  /** Leaves the fog out while something is looked at from too far away to see through it. */
  public static void clearWhen(BooleanSupplier asked) {
    clear = asked;
  }

  public static void addTo(EnvironmentAttributeSystem.Builder layers, ClientLevel level) {
    add(layers, level, EnvironmentAttributes.FOG_COLOR, was -> color());
    // The game mixes this into the fog too.
    add(layers, level, EnvironmentAttributes.SKY_COLOR, was -> color());
    add(layers, level, EnvironmentAttributes.FOG_START_DISTANCE, was -> above());
    add(layers, level, EnvironmentAttributes.FOG_END_DISTANCE, was -> end());
    add(layers, level, EnvironmentAttributes.AMBIENT_LIGHT_COLOR,
        was -> new Vector3f(was).mul(brightness()));
    add(layers, level, EnvironmentAttributes.BLOCK_LIGHT_TINT, CityLife::light);
    // Shader packs light the city from wherever the game says these are.
    add(layers, level, EnvironmentAttributes.SUN_ANGLE, was -> CityDay.sunAngle());
    add(layers, level, EnvironmentAttributes.MOON_ANGLE, was -> CityDay.sunAngle() + 180);
    add(layers, level, EnvironmentAttributes.MOON_PHASE, was -> CityDay.phase());
    // The night's own, as the game has dimmed what it hands over while it rains.
    var night =
        level.registryAccess().lookupOrThrow(Registries.DIMENSION_TYPE)
            .getOrThrow(CityWorlds.TYPE).value().attributes();
    float dark = night.applyModifier(EnvironmentAttributes.SKY_LIGHT_FACTOR, 1f);
    Vector3fc color =
        night.applyModifier(EnvironmentAttributes.SKY_LIGHT_COLOR, new Vector3f(1));
    add(layers, level, EnvironmentAttributes.SKY_LIGHT_FACTOR,
        was -> Mth.lerp((float) CityDay.look().bright(), dark * brightness(), 1));
    add(layers, level, EnvironmentAttributes.SKY_LIGHT_COLOR,
        was -> {
          SkyLook look = CityDay.look();
          Vector3f day = ARGB.vector3fFromRGB24(look.light());
          return new Vector3f(color).lerp(day, (float) look.lit());
        });
    layers.addPositionalLayer(
        EnvironmentAttributes.AMBIENT_PARTICLES,
        (was, at, biomes) -> CitySky.isOver(level) ? CityLife.particles(at) : was);
    layers.addPositionalLayer(
        EnvironmentAttributes.BACKGROUND_MUSIC,
        (was, at, biomes) -> CitySky.isOver(level) ? CityLife.music(at).orElse(was) : was);
    layers.addPositionalLayer(
        EnvironmentAttributes.MUSIC_VOLUME,
        (was, at, biomes) -> CitySky.isOver(level) ? (float) (was * CityLife.loudness(at)) : was);
  }

  private static <T> void add(
      EnvironmentAttributeSystem.Builder layers, ClientLevel level, EnvironmentAttribute<T> what,
      UnaryOperator<T> city) {
    layers.addTimeBasedLayer(
        what, (was, tick) -> CitySky.isOver(level) ? city.apply(was) : was);
  }

  /** Of the fog, and of the sky down where the city ends. */
  static Vector3fc color() {
    double pale = SettingsLoader.streetFogPaleness() * Math.min(1, 2 * CityLife.fog());
    int city = ARGB.opaque(SettingsLoader.worldFog().color());
    Vector3f night = ARGB.vector3fFromRGB24(ARGB.srgbLerp((float) pale, city, 0xFFFFFFFF));
    // Blended like the sky itself, so no stripe shows where the two meet.
    Vector3f day = ARGB.vector3fFromRGB24(CityDay.look().low());
    return night.mul(1 - day.x, 1 - day.y, 1 - day.z).add(day);
  }

  /** How much fog there is as far as you can see: from 1 on, all of it is fog there. */
  static double strength() {
    if (clear.getAsBoolean()) return 0;
    return SettingsLoader.worldFog().strength() * SettingsLoader.skyChange().fog(CitySky.seconds())
        + CityLife.fog() * sight() / SettingsLoader.streetFogSight();
  }

  private static float end() {
    double strength = strength();
    return strength == 0 ? Float.MAX_VALUE : (float) (above() + sight() / strength);
  }

  /** How far the eye is over or under the streets. Fog lies on the ground, so this much is clear. */
  private static float above() {
    return above(Minecraft.getInstance().gameRenderer.mainCamera());
  }

  private static float above(Camera camera) {
    return (float) Math.abs(camera.position().y - CityBuildings.STREET);
  }

  /** Keeps a city in sight for someone who is farther up than chunks are shown. */
  public static void seenFromAbove(FogData fog, Camera camera, ClientLevel level) {
    if (!CitySky.isOver(level)) return;
    float more = Math.max(0, above(camera) - fog.renderDistanceStart);
    fog.renderDistanceStart += more;
    fog.renderDistanceEnd += more;
  }

  private static double sight() {
    return Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0;
  }

  private static float brightness() {
    return (float) SettingsLoader.nightBrightness();
  }
}
