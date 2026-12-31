package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import io.codecity.core.render.CityMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;

/** A city's whole map on a screen, drawn like the one in your hand, but only when it changes. */
@Environment(EnvType.CLIENT)
record CityPicture(
    CityMap city, int x0, int y0, int x1, int y1, ScreenRectangle scissorArea,
    ScreenRectangle bounds)
    implements PictureInPictureRenderState {
  static void start() {
    PictureInPictureRendererRegistry.register(context -> new Renderer());
  }

  static void add(GuiGraphicsExtractor g, CityMap city, int x, int y, int size) {
    ScreenRectangle seen = g.scissorStack.peek();
    g.guiRenderState.addPicturesInPictureState(
        new CityPicture(
            city, x, y, x + size, y + size, seen,
            PictureInPictureRenderState.getBounds(x, y, x + size, y + size, seen)));
  }

  /** How big one of the map's own dots is on the screen. */
  @Override
  public float scale() {
    return (float) (x1 - x0) / MapDrawer.across();
  }

  private static final class Renderer extends PictureInPictureRenderer<CityPicture> {
    private CityMap drawn;

    @Override
    public Class<CityPicture> getRenderStateClass() {
      return CityPicture.class;
    }

    // Only asked while the size is still the same.
    @Override
    protected boolean textureIsReadyToBlit(CityPicture picture) {
      return picture.city == drawn;
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
      return height / 2f;
    }

    @Override
    protected void renderToTexture(CityPicture picture, PoseStack pose, SubmitNodeCollector out) {
      drawn = picture.city;
      double dots = picture.scale() * Minecraft.getInstance().getWindow().getGuiScale();
      // The page reaches past the map by the same on every side, so both have the same middle.
      double middle = MapRenderer.WIDTH / 2.0;
      pose.translate(-middle, -middle, 0);
      Safely.run("The atlas", () -> MapDrawer.whole(picture.city, dots, pose, out));
    }

    @Override
    protected String getTextureLabel() {
      return "city picture";
    }
  }
}
