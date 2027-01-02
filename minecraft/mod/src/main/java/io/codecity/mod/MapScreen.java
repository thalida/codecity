package io.codecity.mod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import io.codecity.core.facts.CommitFacts;
import io.codecity.core.facts.Landmark;
import io.codecity.core.facts.Says;
import io.codecity.core.pack.Badge;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.MapView;
import io.codecity.core.scan.Commit;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

/**
 * The map of the city you are in, as big as the screen. A key opens it, whatever is in your hands,
 * the wheel zooms it, it goes along with the mouse while a button is down, and a click goes there.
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
  /** How wide a pin is drawn, and the least room there has to be for the key. */
  private static final int PIN = Card.Mark.PIN;
  private static final int LEAST_KEY = 140;
  /** The cursor while the map is dragged, and how wide it is. */
  private static final Identifier MOVE = CodeCityMod.id("map/move");
  private static final int HAND = 15;
  private static KeyMapping key;

  /** How far a press can move and how long it can take to still be a click, in milliseconds. */
  private static final double STILL = 1;
  private static final long QUICK = 300;
  /** For how long after it the mouse has to stay about there, as a drag can start late. */
  private static final long SETTLES = 120;
  private static final double SLIPS = 4;
  /** How far beside something a click can be. */
  private static final double BESIDE = 4;
  private static final int WHITE = 0xFFFFFFFF;
  private static final String BETWEEN = " \u00b7 ";
  /** How wide the name of something can be. */
  private static final int LONGEST = 200;

  /** The game draws a place in several goes, and this many ticks without any mean it's done. */
  private static final int DONE = 4;
  /** Nobody waits longer than this for it, in milliseconds. */
  private static final long PATIENCE = 5000;

  /**
   * Something on the map to go to.
   *
   * @param kind of thing it is
   * @param name of the file or folder
   * @param says what else there is to know about it, line by line
   * @param finds which of the marked places it is
   * @param to the block that stands for it, or null if any it takes up does
   * @param on what it takes up on the map, which can be more than one piece
   */
  private record Place(
      String kind, String name, List<String> says, List<Landmark> finds, BlockRect at,
      MapTravel.Go to, List<MapView.Box> on) {}

  /** What the mouse is on, which has a line around it, or null. */
  private Place on;

  /** Where and when the mouse was pressed on the map, what was in view then and what it was on. */
  private record Press(double x, double y, long when, MapView view, Place on) {}

  /** What it shows, or null until it opens, which is always around the player. */
  private MapView shown;
  private Press press;

  /** A click that only counts once the mouse has stayed where it was for a moment. */
  private record Click(double x, double y, long when, MapTravel.Go to) {}

  private Click click;
  /** Whether the mouse has moved so far since then that it can't be a click any more. */
  private boolean drags;
  /** Since when they are on their way to what they clicked, in milliseconds, or less than 0. */
  private long leaving = -1;
  /** Whether they are there, and for how many ticks everything around them has been drawn. */
  private boolean there;
  private int drawn;
  private int size;
  private int left;
  private int top;

  private MapScreen() {
    super(Component.translatable(KEY));
  }

  static void start() {
    ClientPlayNetworking.registerGlobalReceiver(
        MapTravel.There.TYPE,
        (arrived, context) -> {
          if (context.client().gui.screen() instanceof MapScreen open) open.there = true;
        });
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

  /** Closes on arrival, once there is something to see. */
  @Override
  public void tick() {
    if (leaving < 0) return;
    drawn = there && isDrawn() ? drawn + 1 : 0;
    boolean ready = there && SettingsLoader.mapReady() == 0;
    if (ready || drawn >= DONE || Util.getMillis() - leaving > PATIENCE) onClose();
  }

  /** Whether the game has drawn everything it can see near the player. */
  private boolean isDrawn() {
    if (minecraft.level == null || minecraft.player == null) return true;
    double near = SettingsLoader.mapReady();
    ChunkPos at = minecraft.player.chunkPosition();
    int around = Math.min(Mth.ceil(near / 16), minecraft.options.getEffectiveRenderDistance() - 1);
    for (int x = -around; x <= around; x++)
      for (int z = -around; z <= around; z++)
        if (x * x + z * z <= around * around
            && !minecraft.level.getChunkSource().hasChunk(at.x() + x, at.z() + z)) return false;
    var sections = minecraft.levelRenderer.visibleSections();
    if (sections.isEmpty()) return false;
    for (var s : sections)
      if (s.getSectionMesh() == CompiledSectionMesh.UNCOMPILED
          && s.getRenderOrigin().closerToCenterThan(minecraft.player.position(), near))
        return false;
    return true;
  }

  /** How big one of the map's dots is. */
  private float dot() {
    return (float) size / MapDrawer.across();
  }

  private static MapView all(CityMap city) {
    return MapView.whole(city, MapDrawer.SIZE);
  }

  MapView view(CityMap city) {
    if (shown == null)
      shown =
          new MapView(
                  minecraft.player.getX(), minecraft.player.getZ(), SettingsLoader.mapOpens(),
                  MapDrawer.SIZE)
              .slid(0, 0, all(city));
    return shown;
  }

  private CityMap city() {
    return minecraft.level == null || !CityWorlds.isCity(minecraft.level.dimension())
        ? null
        : MapDrawer.city(minecraft.level.dimension());
  }

  @Override
  public boolean mouseScrolled(double x, double y, double sideways, double up) {
    CityMap city = city();
    if (leaving >= 0 || city == null) return false;
    double atX = Math.clamp((x - left) / dot() - MapDrawer.EDGE, 0, MapDrawer.SIZE);
    double atY = Math.clamp((y - top) / dot() - MapDrawer.EDGE, 0, MapDrawer.SIZE);
    double least = SettingsLoader.mapClosest();
    MapView all = all(city);
    MapView now = view(city).closer(Math.pow(NOTCH, up), atX, atY, least, all);
    shown = now;
    // Whoever drags goes on from there.
    if (press != null) press(city, x, y);
    return true;
  }

  private void press(CityMap city, double x, double y) {
    press = new Press(x, y, Util.getMillis(), view(city), on);
  }

  /** Keeps the spot that was pressed under the mouse, all the way from where it was pressed. */
  private void drag(CityMap city, double x, double y) {
    double right = x - press.x;
    double down = y - press.y;
    drags |= Math.hypot(right, down) > STILL;
    shown = press.view.slid(right / dot(), down / dot(), all(city));
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent up) {
    if (!up.isLeftMouse()) return super.mouseReleased(up);
    CityMap city = city();
    Press was = press;
    if (was == null || city == null || leaving >= 0) return true;
    // The game may not have told of the last of the way yet.
    drag(city, up.x(), up.y());
    press = null;
    if (drags || Util.getMillis() - was.when > QUICK) return true;
    shown = was.view;
    // Not looked up anew, so it always goes to what has the line around it.
    Place to = was.on;
    if (to == null || !SettingsLoader.mapTravels()) return true;
    if (!ClientPlayNetworking.canSend(MapTravel.Go.TYPE)) return true;
    MapView now = view(city);
    int x = Mth.floor(now.blockX(across(up.x(), left)));
    int z = Mth.floor(now.blockZ(across(up.y(), top)));
    // A click can be a little beside it, or on a roof that is drawn over other ground.
    MapTravel.Go there =
        to.to != null
            ? to.to
            : new MapTravel.Go(
                Math.clamp(x, to.at.minX(), to.at.maxX() - 1),
                Math.clamp(z, to.at.minZ(), to.at.maxZ() - 1));
    click = new Click(up.x(), up.y(), Util.getMillis(), there);
    return true;
  }

  /** Goes where someone clicked, unless the mouse turned out to be on its way somewhere. */
  private void settle() {
    LiveMouse.Spot now = LiveMouse.now(minecraft);
    if (Math.hypot(now.x() - click.x, now.y() - click.y) > SLIPS) click = null;
    if (click == null || Util.getMillis() - click.when < SETTLES) return;
    ClientPlayNetworking.send(click.to);
    click = null;
    leaving = Util.getMillis();
  }

  /** Whether the mouse is on a building. */
  boolean onFile() {
    CityMap city = city();
    return on != null && city != null && city.houses().stream().anyMatch(h -> h.at().equals(on.at));
  }

  /** Whether the mouse is on a tree. */
  boolean onTree() {
    return on != null && on.to != null;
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
    // The last one is drawn over the others.
    for (Mark m : marks(view, all(city), icons, dot()).reversed()) {
      MapView.Box on =
          new MapView.Box(
              m.x - m.wide / 2, m.y - m.wide * Card.Mark.PIN_HIGH, m.x + m.wide / 2, m.y);
      if (away(on, atX, atY) > 0) continue;
      BlockRect at = m.find.at();
      for (CityIcons.Street s : icons.streets())
        if (s.road().equals(at)) return street(icons, s, at, List.of(on));
      if (m.find.kind() == Landmark.PORTAL)
        return new Place(
            "Portal", icons.sign().name(), List.of(), List.of(), at, null, List.of(on));
      return Allays.trees().stream()
          .filter(t -> CityMap.Tree.crown(t.tree()).equals(at))
          .findFirst()
          .map(t -> tree(icons, t, on))
          .orElseGet(() -> file(icons, at, on));
    }
    double tall = SettingsLoader.mapTallness();
    Place best = null;
    double least = BESIDE / dot();
    CityMap.House house = null;
    for (CityMap.House h : city.houses()) {
      double away = away(roof(view, h, tall), atX, atY);
      // Those farther south are drawn over the roofs of those behind them.
      boolean over = house != null && away == least && h.at().maxZ() > house.at().maxZ();
      if (away >= least && !over) continue;
      house = h;
      least = away;
    }
    if (house != null) best = file(icons, house.at(), roof(view, house, tall));
    CityForest.Standing tree = null;
    for (CityForest.Standing s : Allays.trees()) {
      double away = away(box(view, CityMap.Tree.crown(s.tree()), 0), atX, atY);
      if (away >= least) continue;
      tree = s;
      least = away;
    }
    if (tree != null) best = tree(icons, tree, box(view, CityMap.Tree.crown(tree.tree()), 0));
    for (CityIcons.Street s : icons.streets()) {
      List<MapView.Box> on = s.grounds().parts().stream().map(r -> box(view, r, 0)).toList();
      MapView.Box nearest =
          on.stream().min(Comparator.comparingDouble(b -> away(b, atX, atY))).orElseThrow();
      double away = away(nearest, atX, atY);
      if (away >= least) continue;
      best = street(icons, s, s.grounds().parts().get(on.indexOf(nearest)), on);
      least = away;
    }
    return best;
  }

  private static MapView.Box roof(MapView view, CityMap.House h, double tall) {
    return box(view, h.at(), MapPage.lean(h, tall, view));
  }

  private static Place file(CityIcons icons, BlockRect at, MapView.Box on) {
    CityIcons.Icon of =
        icons.icons().stream().filter(i -> i.base().equals(at)).findFirst().orElse(null);
    if (of == null) return new Place("File", "", List.of(), List.of(), at, null, List.of(on));
    List<String> says = new ArrayList<>(List.of(Says.place(of.facts().folder())));
    String left = Says.untouched(of.facts().work(), icons.today(), "");
    if (left != null)
      says.add(left.substring(0, 1).toUpperCase(Locale.ENGLISH) + left.substring(1));
    return new Place("File", of.facts().name(), says, icons.findsAt(at), at, null, List.of(on));
  }

  /** @param at the part of it that the mouse is on */
  private static Place street(
      CityIcons icons, CityIcons.Street s, BlockRect at, List<MapView.Box> on) {
    List<String> says = s.isMain() ? List.of() : List.of(Says.place(s.facts().folder()));
    return new Place(s.kind(), s.name(), says, icons.findsAt(s.road()), at, null, on);
  }

  private Place tree(CityIcons icons, CityForest.Standing of, MapView.Box on) {
    CommitFacts commit = of.commit();
    BlockRect at = CityMap.Tree.crown(of.tree());
    String name = font.plainSubstrByWidth(commit.subject(), LONGEST);
    if (!name.equals(commit.subject())) name = name.strip() + "...";
    return new Place(
        "Commit", name, FileCard.made(commit, LONGEST), icons.findsAt(at), at,
        new MapTravel.Go(of.tree().x(), of.tree().z()), List.of(on));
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

  /** A pin of what there is to find, with its point at a spot on the map, in the map's dots. */
  private record Mark(CityIcons.Find find, double x, double y, double wide) {}

  /** How big marks are, next to how big they are on the closest map. */
  private static double share(MapView view, MapView all) {
    double near = view.near(all.blocks(), SettingsLoader.mapClosest());
    return Mth.lerp(near, SettingsLoader.mapFarMarks(), 1);
  }

  /** Each with its point where it belongs, however close they are. Those farther south are on top. */
  private static List<Mark> marks(MapView view, MapView all, CityIcons icons, float dot) {
    if (!SettingsLoader.mapShowsPlaces()) return List.of();
    double square = PIN / (dot * Minecraft.getInstance().getWindow().getGuiScale());
    // Every square of a pin is a whole number of the screen's pixels, which keeps it sharp.
    double size =
        square * Math.max(1, Math.round(SettingsLoader.mapPlaceSize() * share(view, all) / square));
    List<Mark> out = new ArrayList<>();
    for (CityIcons.Find f : icons.finds()) {
      // What is more than one of them has one pin, and says all it is.
      if (out.stream().anyMatch(m -> m.find.at().equals(f.at()))) continue;
      double x = view.x((f.at().minX() + f.at().maxX()) / 2.0);
      double y = view.y((f.at().minZ() + f.at().maxZ()) / 2.0);
      if (Math.min(x, y) >= 0 && Math.max(x, y) <= MapDrawer.SIZE)
        out.add(new Mark(f, x, y, size));
    }
    out.sort(Comparator.comparingDouble(Mark::y));
    return out;
  }

  private static void mark(GuiGraphicsExtractor g, Mark m) {
    g.pose().pushMatrix();
    g.pose().translate(
        (float) (MapDrawer.EDGE + m.x - m.wide / 2),
        (float) (MapDrawer.EDGE + m.y - m.wide * Card.Mark.PIN_HIGH));
    g.pose().scale((float) m.wide / PIN);
    Card.Mark.pin(g, m.find.kind());
    g.pose().popMatrix();
  }

  /** A line around what the mouse is on, without one between the pieces of it. */
  private void line(GuiGraphicsExtractor g, Place p) {
    List<ScreenRectangle> all =
        p.on.stream().map(this::onScreen).filter(r -> r.width() > 0 && r.height() > 0).toList();
    for (ScreenRectangle r : all) {
      int right = r.right();
      int bottom = r.bottom();
      for (int y : new int[] {r.top() - 1, bottom})
        for (int x = r.left() - 1, to; x <= right; x = to + 1) {
          to = x;
          while (to <= right && isFree(all, to, y)) to++;
          if (to > x) g.fill(x, y, to, y + 1, WHITE);
        }
      for (int x : new int[] {r.left() - 1, right})
        for (int y = r.top(), to; y < bottom; y = to + 1) {
          to = y;
          while (to < bottom && isFree(all, x, to)) to++;
          if (to > y) g.fill(x, y, x + 1, to, WHITE);
        }
    }
  }

  private static boolean isFree(List<ScreenRectangle> all, int x, int y) {
    return all.stream().noneMatch(r -> r.containsPoint(x, y));
  }

  /** The bit of a box on the map that is in view. */
  private ScreenRectangle onScreen(MapView.Box b) {
    double most = MapDrawer.SIZE;
    int from = Math.round((float) (MapDrawer.EDGE + Math.clamp(b.left(), 0, most)) * dot());
    int over = Math.round((float) (MapDrawer.EDGE + Math.clamp(b.top(), 0, most)) * dot());
    int to = Math.round((float) (MapDrawer.EDGE + Math.clamp(b.right(), 0, most)) * dot());
    int under = Math.round((float) (MapDrawer.EDGE + Math.clamp(b.bottom(), 0, most)) * dot());
    return new ScreenRectangle(left + from, top + over, to - from, under - over);
  }

  /** That line, and what it is. */
  private void point(GuiGraphicsExtractor g, Place p, int x, int y) {
    line(g, p);
    if (SettingsLoader.mapTravels()) g.requestCursor(CursorTypes.POINTING_HAND);
    List<Component> about = new ArrayList<>();
    about.add(detail(p.kind));
    about.add(Component.literal(p.name).withStyle(ChatFormatting.BOLD));
    p.says.forEach(s -> about.add(detail(s)));
    MapTip.draw(
        g, font,
        List.of(
            about, p.finds.stream().map(f -> colored(f.says(), f.color())).toList()),
        x, y);
  }

  private static Component detail(String says) {
    return colored(says, SettingsLoader.mapDetailColor());
  }

  private static Component colored(String says, int color) {
    return Component.literal(says).withStyle(s -> s.withColor(ARGB.transparent(color)));
  }

  /** What the icons and the lines around buildings mean, beside the map where there is room. */
  private void key(GuiGraphicsExtractor g) {
    CityIcons icons = IconRenderer.here();
    int room = left - 2 * AWAY;
    if (icons == null || room < LEAST_KEY || !SettingsLoader.mapShowsKey()) return;
    List<Card.Row> places = new ArrayList<>(List.of(Card.Row.heading("Places")));
    if (SettingsLoader.mapShowsPlaces())
      for (CityIcons.Find f : icons.finds())
        places.add(
            Card.Row.main(
                Card.Mark.pin(f.kind()), f.kind().says(), ""));
    if (places.size() == 1) places.clear();
    List<Card.Row> styles = new ArrayList<>(List.of(Card.Row.heading("Styles by edit weeks")));
    List<Integer> from = icons.eras().eras().from();
    for (Badge b : icons.eras().badges()) {
      int color = b.color().isEmpty() ? SettingsLoader.fileCardBar() : Integer.decode(b.color());
      String weeks = BETWEEN + from.get(b.at()) + "+";
      styles.add(Card.Row.main(Card.Mark.ring(color), b.era(), weeks));
    }
    Card.Row title = Card.Row.title("Legend");
    Card.Side all = new Card.Side(null, List.of(List.of(title), places, styles));
    Card.draw(g, List.of(all), left + size + AWAY, top, room, size, 0);
  }

  private static void rustle(Minecraft mc) {
    if (mc.player != null) mc.player.playSound(SoundEvents.BOOK_PAGE_TURN, 1, 1);
  }

  @Override
  public void removed() {
    LiveMouse.hide(false);
    super.removed();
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
    CityMap city = city();
    if (click.isLeftMouse() && onMap && city != null) {
      drags = false;
      this.click = null;
      press(city, click.x(), click.y());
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
    LiveMouse.Spot hand = null;
    if (press != null && leaving < 0) {
      hand = LiveMouse.now(minecraft);
      drag(city, hand.x(), hand.y());
    }
    if (click != null) settle();
    // Drawn with the map it can't get ahead of it, as the computer's own always does. Already when
    // it is pressed, as changing one for the other on the way would look like a late start.
    boolean held = hand != null;
    LiveMouse.hide(held);
    MapView now = view(city);
    MapView all = all(city);
    // Where they are going is drawn bit by bit behind the map, which would flicker.
    if (leaving >= 0) g.fill(0, 0, width, height, Card.INSIDE);
    CityPicture.add(g, city, now, true, left, top, size);
    g.pose().pushMatrix();
    g.pose().translate(left, top).scale(dot());
    CityIcons icons = IconRenderer.here();
    if (icons != null) marks(now, all, icons, dot()).forEach(m -> mark(g, m));
    if (SettingsLoader.mapShowsFriends())
      for (FriendsSent.Friend f : Friends.here()) friend(g, now, f);
    you(g, now, share(now, all));
    g.pose().popMatrix();
    key(g);
    if (leaving >= 0) {
      MapTip.draw(
          g, font, List.of(List.of(detail("On the way..."))), g.mouseX(), g.mouseY());
      return;
    }
    if (held) {
      if (drags) on = null;
      if (on != null) line(g, on);
      g.pose().pushMatrix();
      g.pose().translate((float) hand.x() - HAND / 2f, (float) hand.y() - HAND / 2f);
      g.blitSprite(GuiPipeline.TEXTURED, MOVE, 0, 0, HAND, HAND);
      g.pose().popMatrix();
      return;
    }
    on = under(city, g.mouseX(), g.mouseY());
    if (on != null) point(g, on, g.mouseX(), g.mouseY());
  }

  private void you(GuiGraphicsExtractor g, MapView view, double share) {
    float now = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
    Vec3 at = minecraft.player.getPosition(now);
    float size = (float) (SettingsLoader.mapMarkerSize() * share) / ARROW;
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
