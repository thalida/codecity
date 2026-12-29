package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.render.Trees;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.core.tree.Skin;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/** A line around a tree's whole shape, which the game draws itself, as around a glowing mob. */
@Environment(EnvType.CLIENT)
final class TreeOutline {
  private static final RenderType GLOWING =
      RenderTypes.outline(Identifier.withDefaultNamespace("textures/misc/white.png"));

  /** The last tree, as someone mostly looks at the same one for a while. */
  private static CityTree of;
  private static TreeLook as;
  private static CompletableFuture<float[]> skin;

  private TreeOutline() {}

  static void draw(LevelSubmitContext frame, CityForest.Standing t, int color) {
    TreeLook look = SettingsLoader.trees();
    if (!t.tree().equals(of) || !look.equals(as)) {
      of = t.tree();
      as = look;
      skin =
          CompletableFuture.supplyAsync(
              () -> Skin.of(Trees.shape(t.tree(), look)), Util.backgroundExecutor());
    }
    float[] sides = skin.isCompletedExceptionally() ? null : skin.getNow(null);
    if (sides == null) return;
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    float x = (float) (t.tree().x() - eye.x);
    float y = (float) (t.foot() + 1 - eye.y);
    float z = (float) (t.tree().z() - eye.z);
    int solid = ARGB.opaque(color);
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(), GLOWING, (p, to) -> all(p, to, sides, x, y, z, solid));
  }

  private static void all(
      PoseStack.Pose p, VertexConsumer to, float[] sides, float x, float y, float z, int color) {
    for (int i = 0; i < sides.length; i += 3)
      to.addVertex(p, x + sides[i], y + sides[i + 1], z + sides[i + 2])
          .setColor(color)
          .setUv(0, 0);
  }
}
