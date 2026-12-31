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

/** CodeCity's sky, drawn instead of Minecraft's: a river of stars from side to side. */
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
    return level != null && where.test(level);
  }

  /** The world's own clock, so everyone in a city sees the same sky. */
  static double seconds() {
    Minecraft mc = Minecraft.getInstance();
    return mc.level == null
        ? 0
        : (mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false))
            / SharedConstants.TICKS_PER_SECOND;
  }

  /** A color and a number that go to the shader as one. */
  private static Vector4f with(int color, double more) {
    return new Vector4f(
        ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color), (float) more);
  }

  public static void draw(RenderPass pass) {
    SkySettings sky = SettingsLoader.worldSky();
    SkyChange change = SettingsLoader.skyChange();
    double now = seconds();
    Vector4f colorAndAurora =
        with(sky.color(), sky.aurora() * change.aurora(now));
    Vector3f stars =
        new Vector3f((float) sky.stars(), (float) (change.stars(now) * sky.bright()), (float) sky.crowd());
    Vector3fc fog = CityAir.color();
    Matrix4f rest =
        new Matrix4f(
            new Vector4f(fog, (float) CityAir.strength()), with(sky.edge(), sky.dust()),
            with(sky.middle(), sky.big()), with(sky.heart(), sky.horizon()));
    pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
    RenderSystem.bindDefaultUniforms(pass);
    pass.setUniform(
        "DynamicTransforms",
        RenderSystem.getDynamicUniforms()
            .writeTransform(
                RenderSystem.getModelViewMatrixCopy(), colorAndAurora, stars, rest));
    pass.draw(3, 1, 0, 0);
  }
}
