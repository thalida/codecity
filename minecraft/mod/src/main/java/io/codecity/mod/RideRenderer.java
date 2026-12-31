package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.ghast.HappyGhastHarnessModel;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** What only a city's own ghasts have: another coat, crystals on the harness, and what glows. */
public final class RideRenderer {
  private static final Identifier COAT = picture("ride");
  private static final Identifier SPARKLES = picture("ride_glow");
  private static final Identifier HARNESS = picture("equipment/happy_ghast_body/ride_trim");
  private static final Identifier RUNES = picture("ride_harness_glow");
  private static final ModelLayerLocation CRYSTALS =
      new ModelLayerLocation(CodeCityMod.id("ride_crystals"), "main");
  // As in the game's own harness: its picture, how much bigger than drawn it is, and its top.
  private static final int PICTURE = 64;
  private static final float SCALE = 4;
  private static final float TOP = 8;
  /** The middle of the harness in blocks, and how far over it the runes are to not flicker. */
  private static final float MIDDLE = -0.5f;
  private static final float OVER = 1.02f;

  private RideRenderer() {}

  static void start() {
    ModelLayerRegistry.registerModelLayer(CRYSTALS, RideRenderer::crystals);
    LivingEntityRenderLayerRegistrationCallback.EVENT.register(
        (type, renderer, layers, context) -> {
          if (renderer instanceof HappyGhastRenderer ghasts)
            layers.register(new Glow(ghasts, context));
        });
  }

  /** The coat of a city's own ghast, or null for any other. */
  public static Identifier coat(HappyGhastRenderState ghast) {
    return CityRides.isHarness(ghast.bodyItem) ? COAT : null;
  }

  private static Identifier picture(String name) {
    return CodeCityMod.id("textures/entity/" + name + ".png");
  }

  /** A few on each corner of the saddle, between where people sit. */
  private static LayerDefinition crystals() {
    MeshDefinition mesh = new MeshDefinition();
    PartDefinition root = mesh.getRoot();
    for (int x : new int[] {-1, 1})
      for (int z : new int[] {-1, 1}) {
        // Taller behind, so they never hide the way ahead.
        float high = z > 0 ? 2.6f : 1.4f;
        crystal(root, x, z, 0, 6.6f, 6.6f, 1.2f, high);
        crystal(root, x, z, 1, 5.3f, 6.9f, 0.8f, high * 0.6f);
        crystal(root, x, z, 2, 6.9f, 5.3f, 0.8f, high * 0.7f);
      }
    return LayerDefinition.create(mesh, PICTURE, PICTURE).apply(MeshTransformer.scaling(SCALE));
  }

  private static void crystal(
      PartDefinition root, int x, int z, int n, float out, float along, float wide, float high) {
    root.addOrReplaceChild(
        "crystal" + x + z + n,
        CubeListBuilder.create()
            .texOffs(32 + 4 * n, 32)
            .addBox(-wide / 2, -high, -wide / 2, wide, high + 1, wide),
        PartPose.offsetAndRotation(
            x * out, TOP, z * along, -z * 0.2f * (1 + n), n * 0.6f, x * 0.2f * (1 + n)));
  }

  private static final class Crystals extends EntityModel<HappyGhastRenderState> {
    Crystals(ModelPart root) {
      super(root);
    }
  }

  private static final class Glow extends RenderLayer<HappyGhastRenderState, HappyGhastModel> {
    private final HappyGhastHarnessModel harness;
    private final Crystals crystals;

    Glow(
        RenderLayerParent<HappyGhastRenderState, HappyGhastModel> ghasts,
        EntityRendererProvider.Context context) {
      super(ghasts);
      harness = new HappyGhastHarnessModel(context.bakeLayer(ModelLayers.HAPPY_GHAST_HARNESS));
      crystals = new Crystals(context.bakeLayer(CRYSTALS));
    }

    @Override
    public void submit(
        PoseStack pose, SubmitNodeCollector all, int light, HappyGhastRenderState ghast,
        float yaw, float pitch) {
      if (ghast.isInvisible || !CityRides.isHarness(ghast.bodyItem)) return;
      int outline = ghast.outlineColor;
      renderColoredCutoutModel(crystals, HARNESS, pose, all, light, ghast, -1, 1);
      glow(getParentModel(), SPARKLES, pose, all, ghast, outline);
      glow(crystals, RUNES, pose, all, ghast, outline);
      pose.pushPose();
      pose.translate(0, MIDDLE, 0);
      pose.scale(OVER, OVER, OVER);
      pose.translate(0, -MIDDLE, 0);
      glow(harness, RUNES, pose, all, ghast, outline);
      pose.popPose();
    }

    private static void glow(
        EntityModel<HappyGhastRenderState> model, Identifier picture, PoseStack pose,
        SubmitNodeCollector all, HappyGhastRenderState ghast, int outline) {
      all.order(2)
          .submitModel(
              model, ghast, pose, RenderTypes.eyes(picture), 0xF000F0, OverlayTexture.NO_OVERLAY,
              outline);
    }
  }
}
