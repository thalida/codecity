package io.codecity.mod;

import com.mojang.blaze3d.platform.InputConstants;
import io.codecity.core.pack.Badge;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.Explored;
import io.codecity.core.render.MapView;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.AirNames;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The map of the city you are in, as big as the screen. A key opens it, whatever is in your hands,
 * it can be zoomed and dragged, and a click on something in it goes there.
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
  /** How big the game draws items, and the least room there has to be for the key. */
  private static final int ITEM = 16;
  private static final int LEAST_KEY = 140;
  private static KeyMapping key;

  /** How far a press can move and still be a click, and how far beside something it can be. */
  private static final double STILL = 3;
  private static final double BESIDE = 4;
  private static final int WHITE = 0xFFFFFFFF;

  /** What part of each repo's city was shown last, so it's still there when the map opens again. */
  private static final Map<String, MapView> LAST = new HashMap<>();

  /**
   * Something on the map to go to.
   *
   * @param name of the file or folder
   * @param what else it is, or null
   * @param on what it takes up on the map
   */
  private record Place(String name, String what, BlockRect at, MapView.Box on) {}

  /** What the mouse is on, which has a line around it, or null. */
  private Place on;

  /** How far the mouse has moved since it was pressed on the map, or less than 0 if it wasn't. */
  private double moved = -1;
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
    // The city may have changed since, so what was shown last still has to be a part of it.
    MapView all = all(city);
    return LAST.getOrDefault(city.name(), all).slid(0, 0, all);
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
    MapView all = all(city);
    MapView now = view(city).closer(Math.pow(NOTCH, up), atX, atY, least, all);
    if (now.equals(all)) LAST.remove(city.name());
    else LAST.put(city.name(), now);
    return true;
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent click, double right, double down) {
    CityMap city = city();
    if (city == null || click.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
    if (moved < 0) return false;
    moved += Math.hypot(right, down);
    if (moved > STILL)
      LAST.put(city.name(), view(city).slid(right / dot(), down / dot(), all(city)));
    return true;
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent click) {
    if (!click.isLeftMouse()) return super.mouseReleased(click);
    boolean still = moved >= 0 && moved <= STILL;
    moved = -1;
    CityMap city = city();
    // Not looked up anew, so it always goes to what has the line around it.
    Place to = still && city != null ? on : null;
    if (to == null || !SettingsLoader.mapTravels()) return true;
    if (!ClientPlayNetworking.canSend(MapTravel.Go.TYPE)) return true;
    MapView now = view(city);
    int x = Mth.floor(now.blockX(across(click.x(), left)));
    int z = Mth.floor(now.blockZ(across(click.y(), top)));
    // A click can be a little beside it, or on a roof that is drawn over other ground.
    ClientPlayNetworking.send(
        new MapTravel.Go(
            Math.clamp(x, to.at.minX(), to.at.maxX() - 1),
            Math.clamp(z, to.at.minZ(), to.at.maxZ() - 1)));
    onClose();
    return true;
  }

  /** Whether the mouse is on a building. */
  boolean onFile() {
    CityMap city = city();
    return on != null && city != null && city.houses().stream().anyMatch(h -> h.at().equals(on.at));
  }

  /** The name of what the mouse is on, or null. */
  String pointed() {
    return on == null ? null : on.name;
  }

  /** Where on the city's own part of the map a spot on the screen is, in the map's dots. */
  private double across(double at, int from) {
    return (at - from) / dot() - MapDrawer.EDGE;
  }

  /** What is at a spot on the screen, or null. */
  private Place under(CityMap city, double x, double y) {
    double atX = across(x, left);
    double atY = across(y, top);
    if (Math.min(atX, atY) < 0 || Math.max(atX, atY) > MapDrawer.SIZE) return null;
    CityIcons icons = IconRenderer.here();
    if (icons == null) return null;
    MapView view = view(city);
    Explored explored = MapDrawer.explored(icons.world());
    for (Mark m : marks(view, icons, explored)) {
      if (Math.max(Math.abs(m.x - atX), Math.abs(m.y - atY)) > m.half) continue;
      MapView.Box on = new MapView.Box(m.x - m.half, m.y - m.half, m.x + m.half, m.y + m.half);
      BlockRect at = m.find.at();
      return new Place(file(icons, at), m.find.kind().says, at, on);
    }
    double tall = SettingsLoader.mapTallness();
    Place best = null;
    double least = BESIDE / dot();
    for (CityMap.House h : city.houses()) {
      if (!explored.has(h.x(), h.z())) continue;
      MapView.Box on = box(view, h.at(), MapPage.lean(h, tall, view));
      double away = away(on, atX, atY);
      // Those farther south are drawn over the roofs of those behind them.
      boolean over = best != null && away == least && h.at().maxZ() > best.at.maxZ();
      if (away >= least && !over) continue;
      best = new Place("", null, h.at(), on);
      least = away;
    }
    if (best != null) best = new Place(file(icons, best.at), finds(icons, best.at), best.at, best.on);
    if (least > 0) {
      MapView.Box on = box(view, city.plaza(), 0);
      if (away(on, atX, atY) == 0)
        return new Place(city.name(), "Where you arrive", city.plaza(), on);
    }
    for (CityIcons.Street s : icons.streets()) {
      MapView.Box on = box(view, s.road(), 0);
      double away = away(on, atX, atY);
      if (away >= least) continue;
      best = new Place(s.name(), s.kind(), s.road(), on);
      least = away;
    }
    return best;
  }

  private static String file(CityIcons icons, BlockRect at) {
    return icons.icons().stream()
        .filter(i -> i.base().equals(at))
        .findFirst()
        .map(CityIcons.Icon::file)
        .orElse("");
  }

  /** What there is to find in a building, or null. */
  private static String finds(CityIcons icons, BlockRect at) {
    String all =
        icons.finds().stream()
            .filter(f -> f.at().equals(at))
            .map(f -> f.kind().says)
            .collect(Collectors.joining(", "));
    return all.isEmpty() ? null : all;
  }

  /** @param lean how far north its roof is drawn */
  private static MapView.Box box(MapView view, BlockRect r, double lean) {
    return new MapView.Box(
        view.x(r.minX()), view.y(r.minZ()) - lean, view.x(r.maxX()), view.y(r.maxZ()));
  }

  private static double away(MapView.Box b, double x, double y) {
    return Math.hypot(
        x - Math.clamp(x, b.left(), b.right()), y - Math.clamp(y, b.top(), b.bottom()));
  }

  /** One of the marks of what there is to find, in the map's dots. */
  private record Mark(CityIcons.Find find, double x, double y, double half) {}

  /** Those that would cover each other are next to each other. */
  private static List<Mark> marks(MapView view, CityIcons icons, Explored explored) {
    if (!SettingsLoader.mapShowsPlaces()) return List.of();
    double size = SettingsLoader.mapPlaceSize();
    List<Mark> out = new ArrayList<>();
    for (CityIcons.Find f : icons.finds()) {
      double blockX = (f.at().minX() + f.at().maxX()) / 2.0;
      double blockZ = (f.at().minZ() + f.at().maxZ()) / 2.0;
      double x = view.x(blockX);
      double y = view.y(blockZ);
      if (Math.min(x, y) < 0 || Math.max(x, y) > MapDrawer.SIZE) continue;
      if (!explored.has(blockX, blockZ)) continue;
      for (Mark m : out)
        if (Math.max(Math.abs(m.x - x), Math.abs(m.y - y)) < size) x = m.x + size;
      out.add(new Mark(f, x, y, size / 2));
    }
    return out;
  }

  private static void mark(GuiGraphicsExtractor g, Mark m) {
    float size = (float) (2 * m.half / (ITEM + 4));
    g.pose().pushMatrix();
    g.pose().translate((float) (MapDrawer.EDGE + m.x), (float) (MapDrawer.EDGE + m.y)).scale(size);
    ItemStack item = AirNames.item(SettingsLoader.mapPlace(m.find.kind().name())).getDefaultInstance();
    int edge = ITEM / 2 + 2;
    g.fill(-edge, -edge, edge, edge, ARGB.opaque(SettingsLoader.mapMarkerColor()));
    g.fill(1 - edge, 1 - edge, edge - 1, edge - 1, Card.INSIDE);
    g.fakeItem(item, -ITEM / 2, -ITEM / 2);
    g.pose().popMatrix();
  }

  /** A line around what the mouse is on, and what it is. */
  private void point(GuiGraphicsExtractor g, Place p, int x, int y) {
    int from = left + Math.round((float) (MapDrawer.EDGE + Math.max(0, p.on.left())) * dot());
    int over = top + Math.round((float) (MapDrawer.EDGE + Math.max(0, p.on.top())) * dot());
    double most = MapDrawer.SIZE;
    int to = left + Math.round((float) (MapDrawer.EDGE + Math.min(most, p.on.right())) * dot());
    int under = top + Math.round((float) (MapDrawer.EDGE + Math.min(most, p.on.bottom())) * dot());
    g.outline(from - 1, over - 1, to - from + 2, under - over + 2, WHITE);
    List<Component> says = new ArrayList<>(List.of(Component.literal(p.name)));
    if (p.what != null) says.add(gray(p.what));
    if (SettingsLoader.mapTravels()) says.add(gray("Click to go there"));
    g.setComponentTooltipForNextFrame(font, says, x, y);
  }

  private static Component gray(String says) {
    return Component.literal(says).withStyle(ChatFormatting.GRAY);
  }

  /** What the icons and colors mean, beside the map where there is room. */
  private void key(GuiGraphicsExtractor g) {
    CityIcons icons = IconRenderer.here();
    int room = left - 2 * AWAY;
    if (icons == null || room < LEAST_KEY || !SettingsLoader.mapShowsKey()) return;
    List<Card.Row> places = new ArrayList<>(List.of(Card.Row.heading("Places")));
    if (SettingsLoader.mapShowsPlaces())
      for (CityIcons.Find f : icons.finds())
        places.add(
            Card.Row.main(
                Card.Mark.item(SettingsLoader.mapPlace(f.kind().name())), f.kind().says, ""));
    if (places.size() == 1) places.clear();
    List<Card.Row> styles = new ArrayList<>(List.of(Card.Row.heading("Styles by edit weeks")));
    List<Integer> from = icons.eras().eras().from();
    for (Badge b : icons.eras().badges()) {
      int color = b.color().isEmpty() ? SettingsLoader.fileCardBar() : Integer.decode(b.color());
      String weeks = " \u00b7 " + from.get(b.at()) + "+";
      styles.add(Card.Row.main(Card.Mark.ring(color), b.era(), weeks));
    }
    List<Card.Row> colors =
        List.of(
            Card.Row.heading("Colors"),
            Card.Row.main(null, "Building", " \u00b7 file type"),
            Card.Row.main(null, "Duller", " \u00b7 older edits"),
            Card.Row.main(null, "Tree", " \u00b7 a commit"));
    Card.Side all = new Card.Side(null, List.of(places, styles, colors));
    Card.draw(g, List.of(all), left + size + AWAY, top, room, 0);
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
    boolean onMap =
        click.x() >= left && click.x() < left + size && click.y() >= top && click.y() < top + size;
    if (click.isLeftMouse() && onMap) {
      moved = 0;
      return true;
    }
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
    CityIcons icons = IconRenderer.here();
    if (icons != null) marks(now, icons, MapDrawer.explored(world)).forEach(m -> mark(g, m));
    if (SettingsLoader.mapShowsFriends())
      for (FriendsSent.Friend f : Friends.here()) friend(g, now, f);
    you(g, now);
    g.pose().popMatrix();
    key(g);
    on = moved > STILL ? null : under(city, g.mouseX(), g.mouseY());
    if (on != null) point(g, on, g.mouseX(), g.mouseY());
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
