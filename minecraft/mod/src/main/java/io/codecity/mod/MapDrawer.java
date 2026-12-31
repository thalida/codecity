package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.codecity.core.city.FileIcons;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.Explored;
import io.codecity.core.render.MapView;
import io.codecity.core.settings.MapLabels;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.phys.Vec3;

/** Draws a city's map in place of its small picture: a page that fills in where you have been. */
@Environment(EnvType.CLIENT)
public final class MapDrawer {
  private static final Identifier WHITE = CodeCityMod.id("textures/white.png");
  static final Identifier PAGE =
      Identifier.withDefaultNamespace("textures/map/map_background.png");
  private static final FormattedCharSequence YOU =
      Component.literal("\ue000")
          .withStyle(s -> s.withFont(new FontDescription.Resource(CodeCityMod.id("map"))))
          .getVisualOrderText();
  private static final float YOU_SIZE = 8;

  /** The game's page reaches this far past a map that is held, but not past one in a frame. */
  private static final int PAST = 7;
  /** What the page keeps free around the city, for its border and name. */
  private static final double MARGIN = 7;
  private static final double SIZE = MapRenderer.WIDTH - 2 * MARGIN;

  private static final String PART = "The map";
  private static final double TITLE = 5;
  private static final double COMPASS = 7;
  private static final double GEM = 6;
  /** Over every roof, for a map in a frame, where nothing may show through walls. */
  private static final float OVER_ALL = -24;

  /** Where a face and what is worn over it are on a player's skin. */
  private static final FileIcons.Spot FACE = new FileIcons.Spot(.125f, .125f, .25f, .25f);
  private static final FileIcons.Spot HAT = new FileIcons.Spot(.625f, .125f, .75f, .25f);
  private static final double HAT_SIZE = 1.12;
  /** How high a friend's name is written. */
  private static final double NAME = 5;
  /** The game draws text that is fainter than this as if it were solid. */
  private static final double LEAST_LIT = 0.05;

  private static final int[][] AROUND = {
    {-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}, {1, 1}
  };

  /** What is drawn over what. In a frame it's how far off the page something is that decides. */
  private static final int NAMES = 3;
  private static final int SIGNS = 5;
  private static final int FACES = 6;
  private static final int FRIENDS = 7;
  private static final int YOURS = 9;

  private static final double RISES_IN = 0.9;
  private static final double ZOOMS_IN = 0.45;

  private static final Map<MapId, CityMapSent> CITIES = new HashMap<>();
  private static final Map<ResourceKey<Level>, Explored> EXPLORED = new HashMap<>();
  private static final Map<Long, Double> FOUND = new HashMap<>();
  private static boolean whole;
  private static double turned = Double.NEGATIVE_INFINITY;

  private MapDrawer() {}

  static void start() {
    ClientPlayNetworking.registerGlobalReceiver(
        CityMapSent.TYPE, (map, context) -> CITIES.put(map.id(), map));
    ClientPlayNetworking.registerGlobalReceiver(
        ExploredSent.TYPE,
        (sent, context) -> {
          EXPLORED.computeIfAbsent(sent.world(), w -> new Explored()).add(sent.squares());
          if (!sent.now()) return;
          FOUND.values().removeIf(at -> now() - at > RISES_IN);
          sent.squares().forEach(s -> FOUND.put(s, now()));
        });
    // Another world's cities have the same numbers.
    ClientPlayConnectionEvents.DISCONNECT.register(
        (connection, mc) -> {
          CITIES.clear();
          MapGround.forget();
          EXPLORED.clear();
          FOUND.clear();
        });
    UseItemCallback.EVENT.register(
        (player, level, hand) -> {
          ItemStack map = player.getItemInHand(hand);
          if (!level.isClientSide()
              || !CityWorlds.isCity(level.dimension())
              || !CityMaps.id(level.dimension()).equals(map.get(DataComponents.MAP_ID)))
            return InteractionResult.PASS;
          Minecraft.getInstance()
              .gui
              .setScreen(new MapScreen(map.getHoverName()));
          return InteractionResult.SUCCESS;
        });
  }

  /** Shows the whole city on the map someone holds, or only what is around them again. */
  static void unfold(boolean all) {
    whole = all;
    turned = now();
    LocalPlayer player = Minecraft.getInstance().player;
    if (player != null) player.playSound(SoundEvents.BOOK_PAGE_TURN, 1, 1);
  }

  /** How far a map that is held up is lowered, from 0 for not at all to 1. */
  public static float lowered(float usual) {
    return (float) (usual * (1 - unfolded()));
  }

  private static double now() {
    return Util.getMillis() / 1000.0;
  }

  /** Draws the map, if it's of a city this game knows. Those in frames always show all of it. */
  public static boolean draw(
      MapId id, PoseStack pose, SubmitNodeCollector out, boolean inFrame) {
    if (!CityMaps.isOne(id) || Minecraft.getInstance().player == null) return false;
    CityMapSent city = CITIES.get(id);
    boolean[] drawn = {false};
    Safely.run(
        PART,
        () -> {
          pose.pushPose();
          try {
            // Until the city is known it's an empty page of the same kind.
            if (city == null) page(pose, out, inFrame);
            else draw(city, pose, out, inFrame);
            drawn[0] = true;
          } finally {
            pose.popPose();
          }
        });
    return drawn[0];
  }

  private static void draw(
      CityMapSent sent, PoseStack pose, SubmitNodeCollector out, boolean inFrame) {
    Minecraft mc = Minecraft.getInstance();
    CityMap city = sent.map();
    boolean here = mc.player.level().dimension() == sent.world();
    Vec3 you = mc.player.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
    MapView all = MapView.whole(city, SIZE);
    MapView view = inFrame || !here ? all : held(all, you);
    Explored explored =
        SettingsLoader.mapReveal() == 0
            ? Explored.EVERYTHING
            : EXPLORED.getOrDefault(sent.world(), new Explored());
    double now = now();
    MapLabels labels = SettingsLoader.mapLabels(inFrame || !here ? 1 : above(you));
    // While it unfolds or folds up, the marks are those of the whole city.
    boolean still = here && !inFrame && unfolded() == 0;
    MapMarks.Zoom zoom =
        still ? MapMarks.zoom(view, all, above(you)) : new MapMarks.Zoom(all.blocks(), 1);
    MapMarks marks =
        inFrame ? MapMarks.onWall(city, zoom, SIZE) : MapMarks.held(city, zoom, SIZE, now);
    ToDoubleFunction<CityMap.House> up =
        h -> explored.has(h.x(), h.z()) ? risen(h, now) : 0;

    page(pose, out, inFrame);
    pose.translate(MARGIN, MARGIN, 0);
    Consumer<Drawing> add = city(city, view, explored, up, now, labels, marks, pose, out, inFrame);
    if (here && !inFrame && SettingsLoader.mapShowsFriends()) friends(add, pose, out, view);
    if (here && !inFrame) you(pose, out, view, you, mc.player.getYRot());
    title(city, explored, pose, out);
  }

  /**
   * Draws all of a city on a page of its own, for a picture of it.
   *
   * @param dots how many of the picture's dots one of the map's is across
   */
  static void whole(CityMap city, double dots, PoseStack pose, SubmitNodeCollector out) {
    MapView all = MapView.whole(city, SIZE);
    MapMarks marks =
        MapMarks.picked(city, new MapMarks.Zoom(all.blocks(), 1), SIZE)
            .legible(Minecraft.getInstance().font.lineHeight / dots);
    page(pose, out, false);
    pose.translate(MARGIN, MARGIN, 0);
    city(
        city, all, Explored.EVERYTHING, h -> 1, 0, SettingsLoader.mapLabels(1), marks, pose, out,
        true);
  }

  /** How many of a map's dots its page is across. */
  static int across() {
    return MapRenderer.WIDTH + 2 * PAST;
  }

  /** The city itself with its marks. @return adds more to the same map */
  private static Consumer<Drawing> city(
      CityMap city, MapView view, Explored explored, ToDoubleFunction<CityMap.House> up,
      double now, MapLabels labels, MapMarks marks, PoseStack pose, SubmitNodeCollector out,
      boolean inFrame) {
    double tall = SettingsLoader.mapTallness();
    Consumer<Drawing> add =
        d ->
            out.order(d.order)
                .submitCustomGeometry(
                    pose, d.type,
                    // The game calls this later, past the reach of what called this.
                    (at, to) ->
                        Safely.run(
                            PART,
                            () ->
                                d.what.accept(
                                    new MapPage(at, to, city, view, explored, up, now,
                                        SettingsLoader.mapColors(), SettingsLoader.mapAging(),
                                        labels.quiet()))));
    add.accept(
        new Drawing(
            0, RenderTypes.text(WHITE),
            p -> {
              p.ground();
              p.houses(tall);
              p.border(6 * MapPage.STEP);
            }));
    if (!marks.icons().isEmpty()) {
      // Badges can be wider than their roofs, and a taller one next to them would cut into them.
      boolean lifted = labels.over() > 0;
      RenderType over =
          lifted && !inFrame
              ? RenderTypes.textSeeThrough(IconRenderer.SHEET)
              : RenderTypes.text(IconRenderer.SHEET);
      float z = !lifted ? 0 : inFrame ? OVER_ALL : 7 * MapPage.STEP;
      add.accept(new Drawing(1, over, p -> p.icons(marks.icons(), tall, labels.badge(), z)));
    }

    // In your hand these show through roofs. On a wall they would show through walls too.
    float over = inFrame ? OVER_ALL + 2 * MapPage.STEP : 7 * MapPage.STEP;
    RenderType onTop = inFrame ? RenderTypes.text(WHITE) : RenderTypes.textSeeThrough(WHITE);
    marks.names().forEach(n -> name(n, view, pose, out, inFrame, over + MapPage.STEP));
    add.accept(
        new Drawing(
            SIGNS, onTop,
            p -> {
              p.gem(GEM, over + MapPage.STEP);
              p.compass(SIZE - COMPASS - 1, SIZE - COMPASS - 1, COMPASS, over);
            }));
    return add;
  }

  private record Drawing(int order, RenderType type, Consumer<MapPage> what) {}

  /** Around you, wider the higher you are, or all of it, gliding from one to the other. */
  private static MapView held(MapView all, Vec3 you) {
    double across = SettingsLoader.mapDistance();
    double up = up(you);
    MapView near =
        new MapView(you.x, you.z, across, SIZE)
            .out(across + up * SettingsLoader.mapHeightZoom(), all);
    return near.towards(all, unfolded());
  }

  private static double up(Vec3 you) {
    return Math.max(0, you.y - CityBuildings.STREET);
  }

  /** From 0, where the map shows what is around you, to 1, where it shows the whole city. */
  private static double unfolded() {
    double done = smooth(Math.clamp((now() - turned) / ZOOMS_IN, 0, 1));
    return whole ? done : 1 - done;
  }

  /** How much the map is for finding your way from above, from 0 to 1. */
  private static double above(Vec3 you) {
    double high = smooth(Math.min(1, up(you) / SettingsLoader.mapFarHeight()));
    return Math.max(high, unfolded());
  }

  private static double smooth(double x) {
    return x * x * (3 - 2 * x);
  }

  /** Buildings you have just come near spring up, a little too far at first. */
  private static double risen(CityMap.House h, double now) {
    Double found = FOUND.get(Explored.square(h.x(), h.z()));
    double t = found == null ? 1 : Math.clamp((now - found) / RISES_IN, 0.01, 1);
    double left = t - 1;
    return t == 1 ? 1 : 1 + 2.7 * left * left * left + 1.7 * left * left;
  }

  /** Counting a big city's files takes too long to do for every picture. */
  private record Share(CityMap city, Explored explored, int size, double share) {}

  private static Share share = new Share(null, null, 0, 0);

  private static double share(CityMap city, Explored explored) {
    if (share.city != city || share.explored != explored || share.size != explored.size())
      share = new Share(city, explored, explored.size(), explored.share(city));
    return share.share;
  }

  /** The game's own page, as bright as the rest of the map. */
  private static void page(PoseStack pose, SubmitNodeCollector out, boolean inFrame) {
    int whole = MapRenderer.WIDTH;
    float edge = inFrame ? (float) PAST / (whole + 2 * PAST) : 0;
    double half = whole / 2.0 + (inFrame ? 0 : PAST);
    int tint = SettingsLoader.mapColors().tint();
    FileIcons.Spot part = new FileIcons.Spot(edge, edge, 1 - edge, 1 - edge);
    out.submitCustomGeometry(
        pose, RenderTypes.text(PAGE),
        (at, to) ->
            new MapPage(at, to, null, null, null, null, 0, null, null, 0)
                .picture(
                    part, whole / 2.0, whole / 2.0, half, MapPage.STEP, tint, 0));
  }

  private static double scaled(double height) {
    return height / Minecraft.getInstance().font.lineHeight;
  }

  /** Letters past the edge are left out one by one, as the street runs on there too. */
  private static void name(
      MapMarks.Shown<MapView.Name> shown, MapView view, PoseStack pose, SubmitNodeCollector out,
      boolean inFrame, float z) {
    MapView.Name n = shown.what();
    double x = view.x(n.x());
    double y = view.y(n.z());
    double beside = n.turned() ? x : y;
    double lit =
        shown.lit() * Math.clamp(Math.min(beside, SIZE - beside) / shown.size() * 2, 0, 1);
    if (lit < LEAST_LIT) return;
    double size = scaled(shown.size());
    double middle = n.turned() ? SIZE - y : x;
    double half = width(n.text()) * size / 2;
    int from = 0;
    int to = n.text().length();
    while (from < to && middle - half + width(n.text().substring(0, from)) * size < 0) from++;
    while (from < to && middle - half + width(n.text().substring(0, to)) * size > SIZE) to--;
    if (from == to) return;
    String left = n.text().substring(from, to);
    double along =
        (width(n.text().substring(0, from)) + width(left) / 2.0) * size - half;
    pose.pushPose();
    pose.translate((float) x, (float) y, z);
    if (n.turned()) pose.rotateDegrees(Axis.ZP, -90);
    pose.translate((float) along, 0, 0);
    var as = inFrame ? Font.DisplayMode.POLYGON_OFFSET : Font.DisplayMode.SEE_THROUGH;
    write(pose, out, NAMES, left, size, as, lit);
    pose.popPose();
  }

  private static int width(String text) {
    return Minecraft.getInstance().font.width(text);
  }

  /** Everyone else's face and name, at the page's edge if they are off it. */
  private static void friends(
      Consumer<Drawing> add, PoseStack pose, SubmitNodeCollector out, MapView view) {
    double half = SettingsLoader.mapFriendSize() / 2;
    for (FriendsSent.Friend f : Friends.here()) {
      double x = Math.clamp(view.x(f.x()), 0, SIZE);
      double y = Math.clamp(view.y(f.z()), 0, SIZE);
      PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(f.id());
      if (info != null)
        add.accept(
            new Drawing(
                FACES, RenderTypes.textSeeThrough(info.getSkin().body().texturePath()),
                p -> {
                  p.picture(FACE, x, y, half, 9 * MapPage.STEP, 0xFFFFFFFF, 0);
                  p.picture(HAT, x, y, half * HAT_SIZE, 10 * MapPage.STEP, 0xFFFFFFFF, 0);
                }));
      pose.pushPose();
      pose.translate((float) x, (float) (y + half + NAME / 2), 9 * MapPage.STEP);
      write(pose, out, FRIENDS, f.name(), scaled(NAME), Font.DisplayMode.SEE_THROUGH, 1);
      pose.popPose();
    }
  }

  /** The game's own arrow, as a letter. */
  private static void you(
      PoseStack pose, SubmitNodeCollector out, MapView view, Vec3 you, float way) {
    float size = (float) SettingsLoader.mapMarkerSize() / YOU_SIZE;
    pose.pushPose();
    pose.translate(
        (float) Math.clamp(view.x(you.x), 0, SIZE), (float) Math.clamp(view.y(you.z), 0, SIZE),
        9 * MapPage.STEP);
    pose.rotateDegrees(Axis.ZP, way + 180);
    pose.scale(size, size, -1);
    int color = ARGB.opaque(SettingsLoader.mapMarkerColor());
    letters(pose, out, YOURS, YOU, -YOU_SIZE / 2, -YOU_SIZE / 2, color);
    pose.popPose();
  }

  /** The city's name and how much of it you have found, under the city. */
  private static void title(
      CityMap city, Explored explored, PoseStack pose, SubmitNodeCollector out) {
    Font font = Minecraft.getInstance().font;
    long found = (long) (share(city, explored) * 100);
    String text = city.name() + (found == 100 ? "" : "  " + found + "% explored");
    double size = Math.min(TITLE / font.lineHeight, SIZE / font.width(text));
    pose.pushPose();
    pose.translate(SIZE / 2, SIZE + MARGIN / 2 + 0.6, 6 * MapPage.STEP);
    write(pose, out, NAMES, text, size, Font.DisplayMode.POLYGON_OFFSET, 1);
    pose.popPose();
  }

  private static void write(
      PoseStack pose, SubmitNodeCollector out, int order, String text, double size,
      Font.DisplayMode as, double lit) {
    Font font = Minecraft.getInstance().font;
    var line = Component.literal(text).getVisualOrderText();
    pose.scale((float) size, (float) size, -1);
    float x = -font.width(line) / 2f;
    float y = -font.lineHeight / 2f;
    int ink = ARGB.color((int) (255 * lit), SettingsLoader.mapColors().ink());
    int paper = ARGB.color((int) (255 * lit), SettingsLoader.mapColors().page());
    if (as != Font.DisplayMode.SEE_THROUGH) {
      out.order(order)
          .submitText(pose, x, y, line, false, as, LightCoordsUtil.FULL_BRIGHT, ink, 0, paper);
      return;
    }
    // The game's own outlined text never shows through, so roofs would cut into it.
    for (int[] to : AROUND) letters(pose, out, order, line, x + to[0], y + to[1], paper);
    letters(pose, out, order + 1, line, x, y, ink);
  }

  /**
   * Letters that show through what is in front of them. The game sorts its own by how near they are
   * and draws them after everything else, whatever order they are given.
   */
  private static void letters(
      PoseStack pose, SubmitNodeCollector out, int order, FormattedCharSequence line, float x,
      float y, int color) {
    Map<RenderType, List<TextRenderable>> sheets = new LinkedHashMap<>();
    Minecraft.getInstance()
        .font
        .prepareText(line, x, y, color, false, false, 0)
        .visit(
            new Font.GlyphVisitor() {
              @Override
              public void acceptRenderable(TextRenderable letter) {
                RenderType sheet = letter.renderType(Font.DisplayMode.SEE_THROUGH);
                sheets.computeIfAbsent(sheet, k -> new ArrayList<>()).add(letter);
              }
            });
    sheets.forEach(
        (sheet, all) ->
            out.order(order)
                .submitCustomGeometry(
                    pose, sheet,
                    (at, to) ->
                        Safely.run(
                            PART,
                            () ->
                                all.forEach(
                                    l ->
                                        l.render(
                                            at.pose(), to, LightCoordsUtil.FULL_BRIGHT, false)))));
  }
}
