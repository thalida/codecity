package io.codecity.mod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import io.codecity.core.settings.SettingsLoader;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.nautilus.NautilusModel;
import net.minecraft.client.model.animal.nautilus.NautilusSaddleModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.NautilusRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;

/** Draws what people ride: the game's nautilus with a coat of its own, crystals and a glow. */
@Environment(EnvType.CLIENT)
final class RideRenderer extends MobRenderer<Ride, NautilusRenderState, NautilusModel> {
  private static final Identifier COAT = picture("ride");
  private static final Identifier GLOW = picture("ride_glow");
  private static final Identifier CLOTH = picture("ride_cloth");
  private static final Identifier SADDLE = picture("ride_saddle");
  private static final Identifier RUNES = picture("ride_saddle_glow");
  private static final ModelLayerLocation CRYSTALS =
      new ModelLayerLocation(CodeCityMod.id("ride_crystals"), "main");
  private static final int PICTURE = 128;
  private static final int LIT = 0xF000F0;
  private static final float SHADOW = 0.7f;

  private RideRenderer(EntityRendererProvider.Context context) {
    super(context, new NautilusModel(context.bakeLayer(ModelLayers.NAUTILUS)), SHADOW);
    addLayer(new Extras(this, context));
  }

  static void start() {
    ModelLayerRegistry.registerModelLayer(CRYSTALS, RideRenderer::crystals);
    EntityRendererProvider<Ride> draws = RideRenderer::new;
    Registry.register(
        BuiltInClientRegistries.ENTITY_RENDERER, EntityType.getKey(Ride.TYPE), draws);
    KeyMapping calls =
        KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                "key.codecity.ride", InputConstants.KEY_V, KeyMapping.Category.MISC));
    ClientTickEvents.END_CLIENT_TICK.register(
        mc -> {
          boolean called = false;
          while (calls.consumeClick()) called = true;
          if (called && mc.level != null && CityWorlds.isCity(mc.level.dimension()))
            ClientPlayNetworking.send(new RideCall());
        });
  }

  private static Identifier picture(String name) {
    return CodeCityMod.id("textures/entity/" + name + ".png");
  }

  @Override
  public Identifier getTextureLocation(NautilusRenderState ride) {
    return COAT;
  }

  @Override
  public NautilusRenderState createRenderState() {
    return new NautilusRenderState();
  }

  /** Only what grows on the shell, on the game's own model so that it moves along with it. */
  private static LayerDefinition crystals() {
    MeshDefinition mesh = NautilusModel.createBodyMesh();
    PartDefinition root = mesh.getRoot().getChild("root");
    CubeListBuilder none = CubeListBuilder.create();
    PartDefinition shell = root.addOrReplaceChild("shell", none, PartPose.offset(0, -13, 5));
    PartDefinition body = root.addOrReplaceChild("body", none, PartPose.offset(0, -8.5f, 12.3f));
    for (String part : new String[] {"upper_mouth", "inner_mouth", "lower_mouth"})
      body.addOrReplaceChild(part, none, PartPose.ZERO);
    for (int side : new int[] {-1, 1}) {
      // Behind the saddle, and small ones in front, so they never hide the way ahead.
      crystal(shell, side, 0, 4.5f, 7.5f, 2, 6);
      crystal(shell, side, 1, 2, 8, 1.5f, 4);
      crystal(shell, side, 2, 6, 5.5f, 1.5f, 3);
      crystal(shell, side, 3, 5.5f, -6, 1.5f, 2.5f);
    }
    return LayerDefinition.create(mesh, PICTURE, PICTURE);
  }

  private static void crystal(
      PartDefinition shell, int side, int n, float out, float along, float wide, float high) {
    shell.addOrReplaceChild(
        "crystal" + side + n,
        CubeListBuilder.create()
            .texOffs(80 + 10 * n, 96)
            .addBox(-wide / 2, -high, -wide / 2, wide, high + 1, wide),
        PartPose.offsetAndRotation(
            side * out, -10, along, along > 0 ? -0.5f : 0.3f, n * 0.5f, side * (0.15f + 0.1f * n)));
  }

  private static final class Extras extends RenderLayer<NautilusRenderState, NautilusModel> {
    private final NautilusSaddleModel saddle;
    private final NautilusModel crystals;

    Extras(RideRenderer ride, EntityRendererProvider.Context context) {
      super(ride);
      saddle = new NautilusSaddleModel(context.bakeLayer(ModelLayers.NAUTILUS_SADDLE));
      crystals = new NautilusModel(context.bakeLayer(CRYSTALS));
    }

    @Override
    public void submit(
        PoseStack pose, SubmitNodeCollector all, int light, NautilusRenderState ride,
        float yaw, float pitch) {
      if (ride.isInvisible) return;
      int dye = ARGB.opaque(SettingsLoader.rideColor());
      renderColoredCutoutModel(crystals, COAT, pose, all, light, ride, -1, 1);
      renderColoredCutoutModel(saddle, CLOTH, pose, all, light, ride, dye, 1);
      renderColoredCutoutModel(saddle, SADDLE, pose, all, light, ride, -1, 2);
      glow(getParentModel(), GLOW, pose, all, ride);
      glow(crystals, GLOW, pose, all, ride);
      glow(saddle, RUNES, pose, all, ride);
    }

    private static void glow(
        EntityModel<NautilusRenderState> model, Identifier picture, PoseStack pose,
        SubmitNodeCollector all, NautilusRenderState ride) {
      all.order(3)
          .submitModel(
              model, ride, pose, RenderTypes.eyes(picture), LIT, OverlayTexture.NO_OVERLAY,
              ride.outlineColor);
    }
  }
}
