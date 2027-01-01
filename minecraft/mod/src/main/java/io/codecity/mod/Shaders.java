package io.codecity.mod;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;

/** Whether a shader pack draws the world, which most people don't have. */
@Environment(EnvType.CLIENT)
final class Shaders {
  static final boolean CAN_BE = FabricLoader.getInstance().isModLoaded("iris");

  private Shaders() {}

  static boolean isOn() {
    return CAN_BE && Safely.make("Shaders", Iris::isOn, false);
  }

  /** On its own, so nothing of Iris is looked for in a game without it. */
  private static final class Iris {
    private static boolean isOn() {
      return IrisApi.getInstance().isShaderPackInUse();
    }
  }
}
