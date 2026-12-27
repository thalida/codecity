package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.MapView;
import io.codecity.core.settings.SettingsLoader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.saveddata.maps.MapId;

/** Draws a city's map in place of its small picture: sharp, with street names, and following you. */
@Environment(EnvType.CLIENT)
public final class MapDrawer {
  private static final Identifier WHITE = CodeCityMod.id("textures/white.png");
  private static final int SIZE = MapRenderer.WIDTH;

  /** Minecraft's own step between what lies over what on a map. */
  private static final float STEP = -0.01f;

  private static final int ARROW = 0xFFFFFFFF;
  private static final int ARROW_EDGE = 0xFF000000;

  private static final Map<MapId, CityMapSent> CITIES = new HashMap<>();
  private static boolean whole;

  private MapDrawer() {}

  static void start() {
    ClientPlayNetworking.registerGlobalReceiver(
        CityMapSent.TYPE, (map, context) -> CITIES.put(map.id(), map));
    // Another world's cities have the same numbers.
    ClientPlayConnectionEvents.DISCONNECT.register((connection, mc) -> CITIES.clear());
    UseItemCallback.EVENT.register(
        (player, level, hand) -> {
          MapId id = player.getItemInHand(hand).get(DataComponents.MAP_ID);
          if (!level.isClientSide() || id == null) return InteractionResult.PASS;
          CityMapSent city = CITIES.get(id);
          if (city == null || city.world() != level.dimension()) return InteractionResult.PASS;
          whole = !whole;
          return InteractionResult.SUCCESS;
        });
  }

  /** Draws the map, if it's of a city this game knows. Those in frames always show all of it. */
  public static boolean draw(
      MapId id, PoseStack pose, SubmitNodeCollector out, boolean inFrame) {
    CityMapSent city = id == null ? null : CITIES.get(id);
    Minecraft mc = Minecraft.getInstance();
    if (city == null || mc.player == null) return false;
    boolean here = mc.player.level().dimension() == city.world();
    var you = mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
    MapView view =
        whole || inFrame || !here
            ? MapView.whole(city.map(), SIZE)
            : new MapView(you.x, you.z, SettingsLoader.mapDistance(), SIZE);

    List<CityMap.Area> areas = city.map().areas();
    // The plains go on past the city's own ground.
    int plains = ARGB.opaque(areas.getFirst().color());
    out.submitCustomGeometry(
        pose,
        RenderTypes.text(WHITE),
        (at, to) -> {
          box(to, at, new MapView.Box(0, 0, SIZE, SIZE), STEP, plains);
          for (int i = 0; i < areas.size(); i++) {
            CityMap.Area a = areas.get(i);
            // The land is first and under all the rest, which don't overlap in different colors.
            float z = (i == 0 ? 2 : 3) * STEP;
            view.of(a.at()).ifPresent(b -> box(to, at, b, z, ARGB.opaque(a.color())));
          }
          if (!here || inFrame) return;
          double x = Math.clamp(view.x(you.x), 0, SIZE);
          double y = Math.clamp(view.y(you.z), 0, SIZE);
          double size = SettingsLoader.mapMarkerSize();
          arrow(to, at, x, y, mc.player.getYRot(), size * 1.4, 5 * STEP, ARROW_EDGE);
          arrow(to, at, x, y, mc.player.getYRot(), size, 6 * STEP, ARROW);
        });
    names(city.map(), view, pose, out);
    return true;
  }

  private static void names(
      CityMap map, MapView view, PoseStack pose, SubmitNodeCollector out) {
    double height = SettingsLoader.mapNameSize();
    if (height == 0) return;
    Font font = Minecraft.getInstance().font;
    float size = (float) height / font.lineHeight;
    int fill = ARGB.opaque(SettingsLoader.streetNameColor());
    int outline = ARGB.opaque(SettingsLoader.streetNameOutline());
    for (MapView.Name n : view.names(map.streets(), height, s -> font.width(s) * size)) {
      FormattedCharSequence text = Component.literal(n.text()).getVisualOrderText();
      pose.pushPose();
      pose.translate((float) n.x(), (float) n.y(), 4 * STEP);
      if (n.turned()) pose.rotateDegrees(Axis.ZP, -90);
      pose.scale(size, size, -1);
      out.order(1)
          .submitText(
              pose, -font.width(text) / 2f, -font.lineHeight / 2f, text, false,
              Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, fill, 0, outline);
      pose.popPose();
    }
  }

  private static void box(
      VertexConsumer to, PoseStack.Pose at, MapView.Box b, float z, int color) {
    corner(to, at, b.left(), b.bottom(), z, color);
    corner(to, at, b.right(), b.bottom(), z, color);
    corner(to, at, b.right(), b.top(), z, color);
    corner(to, at, b.left(), b.top(), z, color);
  }

  /** Points the way you face: south, which is down, at 0, and turning clockwise from there. */
  private static void arrow(
      VertexConsumer to, PoseStack.Pose at, double x, double y, float yaw, double size, float z,
      int color) {
    double turn = Math.toRadians(yaw);
    double ahead = size / 2;
    double upX = -Math.sin(turn) * ahead;
    double upY = Math.cos(turn) * ahead;
    corner(to, at, x + upX, y + upY, z, color);
    corner(to, at, x - upX + upY * 0.7, y - upY - upX * 0.7, z, color);
    corner(to, at, x - upX * 0.5, y - upY * 0.5, z, color);
    corner(to, at, x - upX - upY * 0.7, y - upY + upX * 0.7, z, color);
  }

  private static void corner(
      VertexConsumer to, PoseStack.Pose at, double x, double y, float z, int color) {
    to.addVertex(at, (float) x, (float) y, z)
        .setColor(color)
        .setUv(0.5f, 0.5f)
        .setLight(LightCoordsUtil.FULL_BRIGHT);
  }
}
