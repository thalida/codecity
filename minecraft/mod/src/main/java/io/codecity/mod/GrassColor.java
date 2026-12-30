package io.codecity.mod;

import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;

/** Colors the grass of a city, drifting from one color to another across the land. */
@Environment(EnvType.CLIENT)
public final class GrassColor {
  private static final int KIND = 7;
  private static final double ACROSS = 90;

  /** The world and colors the grass was last drawn for. */
  private static ClientLevel level;
  private static List<Integer> colors = List.of();

  private GrassColor() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(mc -> Safely.run("The grass", () -> check(mc)));
  }

  private static void check(Minecraft mc) {
    List<Integer> now =
        mc.level != null && CitySky.isOver(mc.level) ? all() : List.of();
    boolean changed = level == mc.level && !now.equals(colors);
    level = mc.level;
    colors = now;
    if (!changed || level == null) return;
    level.clearTintCaches();
    mc.levelExtractor.allChanged();
  }

  /** What the land is colored with now, its leaves too. */
  private static List<Integer> all() {
    List<Integer> out = new ArrayList<>(SettingsLoader.wildGrass());
    out.add(SettingsLoader.wildLeaves());
    return List.copyOf(out);
  }

  /** Whether the grass in view has a city's colors. */
  static boolean isShown() {
    return !colors.isEmpty();
  }

  public static int at(BlockPos at) {
    return at(at.getX(), at.getZ());
  }

  static int at(double x, double z) {
    List<Integer> two = SettingsLoader.wildGrass();
    double wave = Drifts.wave(KIND, ACROSS, x, z);
    return ARGB.srgbLerp((float) (wave + 1) / 2, two.getFirst(), two.getLast());
  }
}
