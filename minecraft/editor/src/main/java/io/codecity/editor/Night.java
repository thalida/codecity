package io.codecity.editor;

import io.codecity.mod.CitySky;
import io.codecity.mod.CityWorlds;
import java.util.function.BooleanSupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.Level;

/** Lights the editor's world the way a city is, while it's asked for. */
public final class Night {
  private static BooleanSupplier wanted = () -> false;

  private Night() {}

  static void showWhen(BooleanSupplier asked) {
    wanted = asked;
    CitySky.alsoOver(level -> asked.getAsBoolean());
  }

  /** Reads a city's own light, so the two can't end up different. */
  public static void addTo(EnvironmentAttributeSystem.Builder light, Level level) {
    var types = level.registryAccess().lookupOrThrow(Registries.DIMENSION_TYPE);
    EnvironmentAttributeMap city = types.getOrThrow(CityWorlds.TYPE).value().attributes();
    for (EnvironmentAttribute<?> part : city.keySet()) add(light, city, part);
  }

  private static <T> void add(
      EnvironmentAttributeSystem.Builder light, EnvironmentAttributeMap city,
      EnvironmentAttribute<T> part) {
    light.addTimeBasedLayer(
        part, (day, tick) -> wanted.getAsBoolean() ? city.applyModifier(part, day) : day);
  }
}
