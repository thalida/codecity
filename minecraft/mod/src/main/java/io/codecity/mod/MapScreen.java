package io.codecity.mod;

import com.mojang.blaze3d.platform.InputConstants;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.MapView;
import io.codecity.core.settings.SettingsLoader;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The map of the city you are in, as big as the screen. A key opens it, whatever is in your hands,
 * and it can be zoomed and dragged.
 */
@Environment(EnvType.CLIENT)
final class MapScreen extends Screen {
  private static final String KEY = "key.codecity.map";
  private static final int AWAY = 8;
  /** How wide the letter with the arrow and a drawn face are. */
  private static final int ARROW = 8;
  private static final int FACE = 8;
  /** How much closer one notch of the mouse wheel is. */
  private static final double NOTCH = 1.25;
  private static KeyMapping key;

  /** Null for as long as all of the city is shown. */
  private MapView view;
  private int size;
  private int left;
  private int top;

  private MapScreen() {
    super(Component.translatable(KEY));
  }

  static void start() {
    var ours = KeyMapping.Category.register(CodeCityMod.id("codecity"));
    key = KeyMappingHelper.registerKeyMapping(new KeyMapping(KEY, InputConstants.KEY_M, ours));
    ClientTickEvents.END_CLIENT_TICK.register(
        mc -> {
          boolean pressed = false;
          while (key.consumeClick()) pressed = true;
          if (!pressed || mc.level == null || mc.gui.screen() != null) return;
          if (!CityWorlds.isCity(mc.level.dimension())) return;
          rustle(mc);
          mc.gui.setScreen(new MapScreen());
        });
  }

  @Override
  protected void init() {
    size = Math.min(width, height) - 2 * AWAY;
    left = (width - size) / 2;
    top = (height - size) / 2;
  }

  /** How big one of the map's dots is. */
  private float dot() {
    return (float) size / MapDrawer.across();
  }

  private static MapView all(CityMap city) {
    return MapView.whole(city, MapDrawer.SIZE);
  }

  private MapView view(CityMap city) {
    return view == null ? all(city) : view;
  }

  private CityMap city() {
    return minecraft.level == null || !CityWorlds.isCity(minecraft.level.dimension())
        ? null
        : MapDrawer.city(minecraft.level.dimension());
  }

  @Override
  public boolean mouseScrolled(double x, double y, double sideways, double up) {
    CityMap city = city();
    if (city == null) return false;
    double atX = Math.clamp((x - left) / dot() - MapDrawer.EDGE, 0, MapDrawer.SIZE);
    double atY = Math.clamp((y - top) / dot() - MapDrawer.EDGE, 0, MapDrawer.SIZE);
    double least = SettingsLoader.mapClosest();
    view = view(city).closer(Math.pow(NOTCH, up), atX, atY, least, all(city));
    return true;
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent click, double right, double down) {
    CityMap city = city();
    if (city == null || click.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
    view = view(city).slid(right / dot(), down / dot(), all(city));
    return true;
  }

  private static void rustle(Minecraft mc) {
    if (mc.player != null) mc.player.playSound(SoundEvents.BOOK_PAGE_TURN, 1, 1);
  }

  @Override
  public void onClose() {
    rustle(minecraft);
    super.onClose();
  }

  @Override
  public boolean keyPressed(KeyEvent pressed) {
    if (!key.matches(pressed)) return super.keyPressed(pressed);
    onClose();
    return true;
  }

  @Override
  public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
    if (!key.matchesMouse(click)) return super.mouseClicked(click, twice);
    onClose();
    return true;
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor g) {
    super.extractRenderState(g);
    if (minecraft.level == null || minecraft.player == null) return;
    var world = minecraft.level.dimension();
    // They may be taken back to the lobby while they look.
    if (!CityWorlds.isCity(world)) return;
    CityMap city = MapDrawer.city(world);
    if (city == null) {
      CityPicture.add(g, null, left, top, size);
      return;
    }
    MapView now = view(city);
    CityPicture.add(g, city, now, MapDrawer.explored(world), true, left, top, size);
    g.pose().pushMatrix();
    g.pose().translate(left, top).scale(dot());
    if (SettingsLoader.mapShowsFriends())
      for (FriendsSent.Friend f : Friends.here()) friend(g, now, f);
    you(g, now);
    g.pose().popMatrix();
  }

  private void you(GuiGraphicsExtractor g, MapView view) {
    float now = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
    Vec3 at = minecraft.player.getPosition(now);
    float size = (float) SettingsLoader.mapMarkerSize() / ARROW;
    g.pose().pushMatrix();
    g.pose().translate(MapDrawer.spot(view, at.x, at.z));
    g.pose().rotate((minecraft.player.getViewYRot(now) + 180) * Mth.DEG_TO_RAD).scale(size);
    int color = ARGB.opaque(SettingsLoader.mapMarkerColor());
    g.text(font, MapDrawer.YOU, -ARROW / 2, -ARROW / 2, color, false);
    g.pose().popMatrix();
  }

  private void friend(GuiGraphicsExtractor g, MapView view, FriendsSent.Friend friend) {
    float size = (float) SettingsLoader.mapFriendSize();
    g.pose().pushMatrix();
    g.pose().translate(MapDrawer.spot(view, friend.x(), friend.z()));
    PlayerInfo info = minecraft.player.connection.getPlayerInfo(friend.id());
    if (info != null) {
      g.pose().pushMatrix();
      g.pose().scale(size / FACE);
      PlayerFaceExtractor.extractRenderState(g, info.getSkin(), -FACE / 2, -FACE / 2, FACE);
      g.pose().popMatrix();
    }
    g.pose().translate(0, size / 2 + 1).scale((float) MapDrawer.NAME / font.lineHeight);
    g.centeredText(font, friend.name(), 0, 0, -1);
    g.pose().popMatrix();
  }
}
