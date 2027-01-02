package io.codecity.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/** What the mod adds to each player's own game. */
@Environment(EnvType.CLIENT)
public final class CodeCityModClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    IconRenderer.start();
    StreetNameRenderer.start();
    PlaceName.start();
    GroundNameRenderer.start();
    GemRenderer.start();
    CityTitle.start();
    ArrivalShimmer.start();
    AtlasScreen.start();
    Journey.start();
    CityPicture.start();
    Friends.start();
    Allays.start();
    Hover.start();
    GrassColor.start();
    MapDrawer.start();
    MapScreen.start();
    Looking.start();
    FileCard.start();
    Landmarks.start();
    CityLife.start();
    PictureRenderer.start();
    Mist.start();
  }
}
