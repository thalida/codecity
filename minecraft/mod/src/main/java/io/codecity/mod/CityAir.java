package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import java.util.function.UnaryOperator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * A city's fog and light as the game's own settings of a place. The fog closes in on streets that
 * were left alone, and what no lamp lights is dimmed so the lamps stand out.
 */
@Environment(EnvType.CLIENT)
public final class CityAir {
  /** How far you see in the thickest fog on a street, in blocks. */
  private static final double NEAREST = 24;

  private CityAir() {}

  public static void addTo(EnvironmentAttributeSystem.Builder layers, ClientLevel level) {
    add(layers, level, EnvironmentAttributes.FOG_COLOR, was -> color());
    // The game mixes this into the fog too.
    add(layers, level, EnvironmentAttributes.SKY_COLOR, was -> color());
    add(layers, level, EnvironmentAttributes.FOG_START_DISTANCE, was -> 0f);
    add(layers, level, EnvironmentAttributes.FOG_END_DISTANCE, was -> end());
    add(layers, level, EnvironmentAttributes.AMBIENT_LIGHT_COLOR,
        was -> new Vector3f(was).mul(brightness()));
    add(layers, level, EnvironmentAttributes.SKY_LIGHT_FACTOR, was -> was * brightness());
  }

  private static <T> void add(
      EnvironmentAttributeSystem.Builder layers, ClientLevel level, EnvironmentAttribute<T> what,
      UnaryOperator<T> city) {
    layers.addTimeBasedLayer(
        what, (was, tick) -> CitySky.isOver(level) ? city.apply(was) : was);
  }

  private static Vector3fc color() {
    double pale = SettingsLoader.streetFogPaleness() * Math.min(1, 2 * CityLife.fog());
    int city = ARGB.opaque(SettingsLoader.worldFog().color());
    return ARGB.vector3fFromRGB24(ARGB.srgbLerp((float) pale, city, 0xFFFFFFFF));
  }

  /** The city's strength is how much fog there is as far as you can see. */
  private static float end() {
    double sight = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0;
    double each = SettingsLoader.worldFog().strength() / sight + CityLife.fog() / NEAREST;
    return each == 0 ? Float.MAX_VALUE : (float) (1 / each);
  }

  private static float brightness() {
    return (float) SettingsLoader.nightBrightness();
  }
}
