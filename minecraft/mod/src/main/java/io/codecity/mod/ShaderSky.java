package io.codecity.mod;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.targets.WorldRenderTargets;
import net.irisshaders.iris.vertices.ImmediateState;

/**
 * Keeps CodeCity's sky when a shader pack is on. Iris leaves out what other mods draw, so this
 * paints straight onto the picture the pack starts from. Only loaded when Iris is there.
 */
@Environment(EnvType.CLIENT)
final class ShaderSky {
  private static final String NAME = "CodeCity's sky under shaders";

  private ShaderSky() {}

  static void paint() {
    if (!(Iris.getPipelineManager().getPipelineNullable() instanceof IrisRenderingPipeline pack))
      return;
    GpuTextureView picture =
        pack.getWorldTargets()
            .getFramebuffer(WorldRenderTargets.Phase.OPAQUE)
            .getColorViews()
            .getFirst();
    RenderPassLayout layout =
        RenderPassLayout.simple(NAME, picture.texture().getFormat(), 1);
    boolean before = ImmediateState.bypass;
    ImmediateState.bypass = true;
    try (RenderPass pass =
        RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(() -> NAME, layout, picture, Optional.empty())) {
      CitySky.draw(pass);
    } finally {
      ImmediateState.bypass = before;
    }
  }
}
