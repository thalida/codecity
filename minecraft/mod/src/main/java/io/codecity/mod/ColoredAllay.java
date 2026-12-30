package io.codecity.mod;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.state.AllayRenderState;

/** An allay on a card in someone's color. The game's own allays never are one. */
@Environment(EnvType.CLIENT)
public final class ColoredAllay extends AllayRenderState {
  public final int color;

  ColoredAllay(int color) {
    this.color = color;
  }
}
