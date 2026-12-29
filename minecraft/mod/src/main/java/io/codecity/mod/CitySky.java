package io.codecity.mod;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.SkyChange;
import io.codecity.core.settings.SkySettings;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/** CodeCity's sky, drawn instead of Minecraft's: twinkling stars and a faint aurora all around. */
@Environment(EnvType.CLIENT)
public final class CitySky {
  private static final RenderPipeline PIPELINE =
      RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
          .withLocation(CodeCityMod.id("pipeline/city_sky"))
          .withBindGroupLayout(BindGroupLayouts.PROJECTION)
          .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
          .withVertexShader(CodeCityMod.id("core/city_sky"))
          .withFragmentShader(CodeCityMod.id("core/city_sky"))
          .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
          .withColorTargetState(ColorTargetState.DEFAULT)
          .build();

  private static Predicate<ClientLevel> where =
      level -> level.dimensionTypeRegistration().is(CityWorlds.TYPE);

  private CitySky() {}

  /** Shows it in more places than cities. */
  public static void alsoOver(Predicate<ClientLevel> there) {
    where = where.or(there);
  }

  public static boolean isOver(ClientLevel level) {
    return where.test(level);
  }

  /** The world's own clock, so everyone in a city sees the same sky. */
  static double seconds() {
    Minecraft mc = Minecraft.getInstance();
    return mc.level == null
        ? 0
        : (mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false))
            / SharedConstants.TICKS_PER_SECOND;
  }

  public static void draw(RenderPass pass) {
    SkySettings sky = SettingsLoader.worldSky();
    SkyChange change = SettingsLoader.skyChange();
    double now = seconds();
    Vector4f colorAndAurora =
        new Vector4f(
            ARGB.redFloat(sky.color()), ARGB.greenFloat(sky.color()), ARGB.blueFloat(sky.color()),
            (float) (sky.aurora() * change.aurora(now)));
    var nebula = sky.nebula();
    // A side of the cube the sky is drawn on is a quarter turn.
    float cells = nebula.pixel() == 0 ? 0 : (float) (90 / nebula.pixel());
    Vector3f stars = new Vector3f((float) sky.stars(), (float) change.stars(now), cells);
    Vector3fc fog = CityAir.color();
    Matrix4f haze =
        new Matrix4f()
            .setColumn(
                0,
                new Vector4f(fog, (float) CityAir.strength()))
            .setColumn(
                1, new Vector4f((float) nebula.steps(), (float) nebula.green(), 0, 0));
    pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
    RenderSystem.bindDefaultUniforms(pass);
    pass.setUniform(
        "DynamicTransforms",
        RenderSystem.getDynamicUniforms()
            .writeTransform(
                RenderSystem.getModelViewMatrixCopy(), colorAndAurora, stars, haze));
    pass.draw(3, 1, 0, 0);
  }
}
