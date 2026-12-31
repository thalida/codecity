package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.Explored;
import io.codecity.core.render.MapView;
import io.codecity.core.settings.SettingsLoader;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.util.ARGB;

/** A city's map on a screen, drawn like the one in your hand, but only when it changes. */
@Environment(EnvType.CLIENT)
record CityPicture(
    CityMap city, MapView view, Explored explored, int found, boolean titled, int x0, int y0, int x1, int y1, ScreenRectangle scissorArea,
    ScreenRectangle bounds)
    implements PictureInPictureRenderState {
  static void start() {
    PictureInPictureRendererRegistry.register(context -> new Renderer());
  }

  /** All of a city, or an empty page while it is null. */
  static void add(GuiGraphicsExtractor g, CityMap city, int x, int y, int size) {
    MapView all = city == null ? null : MapView.whole(city, MapDrawer.SIZE);
    add(g, city, all, Explored.EVERYTHING, false, x, y, size);
  }

  /** The part of it that is in view, or an empty page while the city is null. */
  static void add(
      GuiGraphicsExtractor g, CityMap city, MapView view, Explored explored, boolean titled, int x,
      int y, int size) {
    if (city == null) {
      int tint = ARGB.opaque(SettingsLoader.mapColors().tint());
      g.blit(GuiPipeline.TEXTURED, MapDrawer.PAGE, x, y, 0, 0, size, size, size, size, tint);
      return;
    }
    ScreenRectangle seen = g.scissorStack.peek();
    g.guiRenderState.addPicturesInPictureState(
        new CityPicture(
            city, view, explored, explored.size(), titled, x, y, x + size, y + size, seen,
            PictureInPictureRenderState.getBounds(x, y, x + size, y + size, seen)));
  }

  /** How big one of the map's own dots is on the screen. */
  @Override
  public float scale() {
    return (float) (x1 - x0) / MapDrawer.across();
  }

  private static final class Renderer extends PictureInPictureRenderer<CityPicture> {
    private CityPicture drawn;

    @Override
    public Class<CityPicture> getRenderStateClass() {
      return CityPicture.class;
    }

    // Only asked while the size is still the same.
    @Override
    protected boolean textureIsReadyToBlit(CityPicture picture) {
      return drawn != null
          && picture.city == drawn.city
          && picture.view.equals(drawn.view)
          && picture.explored == drawn.explored
          && picture.found == drawn.found
          && picture.titled == drawn.titled;
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
      return height / 2f;
    }

    @Override
    protected void renderToTexture(CityPicture picture, PoseStack pose, SubmitNodeCollector out) {
      drawn = picture;
      double dots = picture.scale() * Minecraft.getInstance().getWindow().getGuiScale();
      // The page reaches past the map by the same on every side, so both have the same middle.
      double middle = MapRenderer.WIDTH / 2.0;
      pose.translate(-middle, -middle, 0);
      Safely.run(
          "A city's picture",
          () ->
              MapDrawer.picture(
                  picture.city, picture.view, picture.explored, picture.titled, dots, pose, out));
    }

    @Override
    protected String getTextureLabel() {
      return "city picture";
    }
  }
}
