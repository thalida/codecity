package io.codecity.mod;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.SkyChange;
import io.codecity.core.settings.SkyLook;
import io.codecity.core.settings.SkySettings;
import java.util.Optional;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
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
          .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
          .withVertexShader(CodeCityMod.id("core/city_sky"))
          .withFragmentShader(CodeCityMod.id("core/city_sky"))
          .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
          .withColorTargetState(ColorTargetState.DEFAULT)
          .build();

  /** Paints what never moves, once: see city_river.fsh. */
  private static final RenderPipeline RIVER_PIPELINE =
      RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
          .withLocation(CodeCityMod.id("pipeline/city_river"))
          .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
          .withVertexShader("core/screentriangle")
          .withFragmentShader(CodeCityMod.id("core/city_river"))
          .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
          .withColorTargetState(ColorTargetState.DEFAULT)
          .build();

  /** Fine enough that the thinnest threads stay sharp on a big screen. */
  private static final int SIDE = 1024;

  private static final GpuFormat FORMAT = GpuFormat.RGBA16_FLOAT;
  private static final RenderPassLayout PAINTING =
      RenderPassLayout.simple("CodeCity's sky", FORMAT, 1);

  private static final boolean SHADERS = FabricLoader.getInstance().isModLoaded("iris");

  private static GpuTextureView river;
  private static Matrix4f painted;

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

  /** What the river looks like, in the three columns after the fog's. */
  private static Matrix4f look(SkySettings sky, Vector4f fog) {
    return new Matrix4f(
        fog, with(sky.edge(), sky.dust()), with(sky.middle(), sky.big()),
        with(sky.heart(), sky.horizon()));
  }

  /** Paints the river again if its look changed. Not while something else is being drawn. */
  public static void prepare() {
    Matrix4f look = look(SettingsLoader.worldSky(), new Vector4f());
    if (look.equals(painted)) return;
    if (river == null) {
      GpuDevice device = RenderSystem.getDevice();
      river =
          device.createTextureView(
              device.createTexture(
                  "CodeCity's sky",
                  GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT,
                  FORMAT, SIDE * 3, SIDE * 2, 1, 1));
    }
    var transforms =
        RenderSystem.getDynamicUniforms()
            .writeTransform(new Matrix4f(), new Vector4f(), new Vector3f(SIDE, 0, 0), look);
    try (RenderPass pass =
        RenderSystem.getDevice()
            .createCommandEncoder()
            .createRenderPass(() -> "CodeCity's sky", PAINTING, river, Optional.empty())) {
      pass.setPipeline(RenderSystem.getCompiledPipeline(RIVER_PIPELINE, pass.activeSubpass()));
      RenderSystem.bindDefaultUniforms(pass);
      pass.setUniform("DynamicTransforms", transforms);
      pass.draw(3, 1, 0, 0);
    }
    painted = look;
  }

  /** For shader packs, which would leave it out. Has to come before the city itself. */
  public static void underShaders() {
    if (SHADERS) Safely.run("The sky under shaders", () -> ShaderSky.paint());
  }

  public static void draw(RenderPass pass) {
    SkySettings sky = SettingsLoader.worldSky();
    SkyChange change = SettingsLoader.skyChange();
    SkyLook look = CityDay.look();
    double now = seconds();
    Vector4f colorAndAurora =
        with(sky.color(), sky.aurora() * change.aurora(now) * look.river());
    Vector3f stars =
        new Vector3f(
            (float) sky.stars(), (float) (change.stars(now) * sky.bright() * look.stars()),
            (float) sky.crowd());
    Vector3fc fog = CityAir.color();
    Matrix4f rest =
        new Matrix4f(
            new Vector4f(fog, (float) CityAir.strength()), with(look.low(), CityDay.angle()),
            with(look.top(), sky.big()),
            with(ARGB.scaleRGB(look.sun(), (float) look.glow()), look.clouds()));
    pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
    RenderSystem.bindDefaultUniforms(pass);
    pass.setUniform(
        "DynamicTransforms",
        RenderSystem.getDynamicUniforms()
            .writeTransform(
                RenderSystem.getModelViewMatrixCopy(), colorAndAurora, stars, rest));
    pass.setUniform(
        "Sampler0", river, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    pass.draw(3, 1, 0, 0);
  }
}
