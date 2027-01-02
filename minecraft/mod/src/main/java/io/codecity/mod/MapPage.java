package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.FileIcons;
import io.codecity.core.city.WearWords;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.CityMap.Kind;
import io.codecity.core.render.MapView;
import io.codecity.core.settings.AgeFade;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.MapColors;
import io.codecity.core.settings.MapLabels;
import io.codecity.core.settings.SettingsLoader;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;

/**
 * Draws a city on a map's page, with buildings that stand up from it.
 *
 * @param fade how a building shows its age
 * @param quiet how much buildings fade into the ground, from 0 to 1
 */
@Environment(EnvType.CLIENT)
record MapPage(
    PoseStack.Pose pose, VertexConsumer to, CityMap city, MapView view, double seconds,
    MapColors colors, double quiet) {
  /** Minecraft's own step between what lies over what on a map. */
  private static final float STEP = -0.01f;
  /** Shader packs squeeze what is in a hand so much that they take those for the same. */
  private static final float SHADED_STEP = 5 * STEP;

  private static final int WHITE = 0xFFFFFFFF;
  /** How many steps light goes out in, around streets and the gem. */
  private static final int RINGS = 3;

  /** How far north a roof leans for how high it is, so the walls facing you show. */
  private static final double LEAN = 0.6;

  /** Smaller than this on the page, a house is only a dab of color. */
  private static final double SMALL = 1.5;

  private static final double ROOM_FOR_DETAIL = MapLabels.ROOM;

  static float step() {
    return Shaders.isOn() ? SHADED_STEP : STEP;
  }

  /** The ground and all that is flat on it, each over the one before. */
  static final List<Consumer<MapPage>> GROUND =
      List.of(
          MapPage::hills, p -> p.things(EnumSet.of(Kind.WATER, Kind.FALLS)), MapPage::edges,
          MapPage::roads, p -> p.things(EnumSet.of(Kind.GATE, Kind.PORTAL, Kind.BENCH)),
          p -> p.trees(false), p -> p.trees(true));

  private void edges() {
    for (CityMap.Street s : city.streets())
      view.of(s.at())
          .ifPresent(on -> edge(on, s, s.along()));
    main().ifPresent(s -> view.of(city.plaza()).ifPresent(b -> edge(b, s, true)));
  }

  private void roads() {
    for (CityMap.Street s : city.streets())
      view.of(s.at()).ifPresent(on -> flat(on, 4 * step(), color(s)));
    view.of(city.plaza()).ifPresent(b -> flat(b, 4.2f * step(), plaza()));
  }

  /** It is part of the street that starts there. */
  private int plaza() {
    return main().map(this::color).orElse(colors.paper());
  }

  private Optional<CityMap.Street> main() {
    return city.streets().stream().filter(CityMap.Street::main).findFirst();
  }

  /** Commits' trees from above: round leaves, and over them the side with light on it. */
  private void trees(boolean lit) {
    for (CityMap.Tree t : city.trees()) tree(t, lit);
  }

  private void things(Set<Kind> kinds) {
    MapColors.Things as = colors.things();
    double small = colors.small(view.blocks());
    for (CityMap.Thing t : city.things()) {
      if (!kinds.contains(t.kind())) continue;
      if (small == 0 && t.kind() == Kind.BENCH) continue;
      view.of(t.at())
          .ifPresent(
              b -> {
                switch (t.kind()) {
                  case WATER -> flat(b, 2.3f * step(), as.water());
                  case FALLS -> flat(b, 2.3f * step(), as.falls());
                  case GATE -> flat(b, 4.3f * step(), colors.gate(colors.road(t.era())));
                  case PORTAL -> flat(b, 4.3f * step(), as.portal());
                  case BENCH -> flat(b, 4.3f * step(), ARGB.color((int) (255 * small), as.bench()));
                }
              });
    }
  }

  /** A street's color for its era, duller the more worn it is, like a building's. */
  private int color(CityMap.Street s) {
    int color = colors.road(s.era());
    return AgeFade.of(ARGB.opaque(color), s.wear());
  }

  /** A street's light on the ground around it. Wear takes some of it, and leaves its color. */
  private void edge(MapView.Box on, CityMap.Street s, boolean along) {
    double reach = Math.min(on.right() - on.left(), on.bottom() - on.top());
    double shines = colors.glow() * WearWords.left(s.wear());
    int light = ARGB.color((int) (255 * shines / RINGS), colors.road(s.era()));
    // A street and the one it leaves run different ways, so where they meet neither light flickers.
    // All of them stay over the water, at 2.3, and under the roads, at 4.
    float low = along ? 2 : 2.2f;
    for (int i = 1; i <= RINGS; i++)
      flat(grow(on, reach * colors.glowReach() * i), (low + 0.4f * i) * step(), light);
  }

  private void tree(CityMap.Tree t, boolean lit) {
    view.of(t.at())
        .ifPresent(
            b -> {
              int leaves = colors.leaves(ARGB.opaque(t.color()), quiet);
              if (!lit) {
                crown(b, 4.4f * step(), ARGB.scaleRGB(leaves, 0.6f));
                return;
              }
              double by = (b.right() - b.left()) * 0.14;
              MapView.Box top = grow(b, -by);
              crown(
                  new MapView.Box(
                      top.left() - by / 2, top.top() - by / 2, top.right() - by / 2,
                      top.bottom() - by / 2),
                  4.6f * step(), leaves);
            });
  }

  private void crown(MapView.Box b, float z, int color) {
    double x = (b.right() - b.left()) * 0.25;
    double y = (b.bottom() - b.top()) * 0.25;
    flat(new MapView.Box(b.left() + x, b.top(), b.right() - x, b.bottom()), z, color);
    flat(new MapView.Box(b.left(), b.top() + y, b.right(), b.bottom() - y), z, color);
  }

  /** The world's own land, in patches that are lighter the higher it is. */
  private void hills() {
    MapGround ground = MapGround.of(city.relief(), colors, view.blocks());
    int cell = ground.cell();
    double half = view.blocks() / 2;
    int west = ground.column(view.x() - half);
    int east = ground.column(view.x() + half);
    int north = ground.row(view.z() - half);
    int south = ground.row(view.z() + half);
    for (int row = north; row <= south; row++) {
      int top = city.relief().north() + row * cell;
      int from = west;
      for (int c = west; c <= east; c++) {
        int color = ground.color(c, row);
        if (c < east && ground.color(c + 1, row) == color) continue;
        int left = city.relief().west();
        if (color != 0)
          view.of(new BlockRect(left + from * cell, top, left + (c + 1) * cell, top + cell))
              .ifPresent(b -> flat(b, 2 * step(), color));
        from = c + 1;
      }
    }
  }

  /** Every house that's on the page, from the north so nearer ones cover farther ones. */
  void houses(double tall) {
    for (CityMap.House h : city.houses())
      view.of(h.at()).ifPresent(b -> house(h, inset(b), rise(h, tall)));
  }

  /** How high a house stands on the page. Tall ones are held back, or they would hide the rest. */
  private double rise(CityMap.House h, double tall) {
    return rise(h, tall, view);
  }

  private static double rise(CityMap.House h, double tall, MapView view) {
    double most = Math.max(1, h.at().maxX() - h.at().minX());
    return h.height() == 0
        ? 0
        : tall * Math.sqrt(h.height() * most) / 2 * view.size() / view.blocks()
            * Math.clamp(most * view.size() / view.blocks() / SMALL - 1, 0, 1);
  }

  private void house(CityMap.House h, MapView.Box b, double high) {
    // Its own width, not what the map's edge leaves of it.
    double wide = (h.at().maxX() - h.at().minX()) * view.size() / view.blocks();
    if (h.height() == 0) {
      flat(b, 5 * step(), colors.earth());
      return;
    }
    int color = own(h);
    if (wide < SMALL) {
      flat(b, 5 * step(), color);
      return;
    }
    float low = 5 * step();
    float z = (float) (low - high);
    double lean = high * LEAN;
    double cast = high * 0.35;
    quad(
        b.right(), b.bottom(), low, b.right() + cast, b.bottom() - cast / 2, low,
        b.right() + cast, b.top() - cast / 2, low, b.right(), b.top(), low, colors.shadow());
    MapView.Box roof =
        new MapView.Box(b.left(), b.top() - lean, b.right(), b.bottom() - lean);
    quad(
        b.left(), b.bottom(), low, b.right(), b.bottom(), low,
        roof.right(), roof.bottom(), z, roof.left(), roof.bottom(), z,
        ARGB.scaleRGB(color, 0.62f));
    quad(
        b.right(), b.bottom(), low, b.right(), b.top(), low,
        roof.right(), roof.top(), z, roof.right(), roof.bottom(), z, ARGB.scaleRGB(color, 0.45f));
    quad(
        b.left(), b.top(), low, b.left(), b.bottom(), low,
        roof.left(), roof.bottom(), z, roof.left(), roof.top(), z, ARGB.scaleRGB(color, 0.75f));
    // Each era has its own edge around the roof.
    flat(roof, z, colors.quiet(ARGB.opaque(h.era()), quiet));
    flat(inset(inset(roof)), z + step(), color);
  }

  /** A building's color for its file's type and age. */
  private int own(CityMap.House h) {
    return colors.quiet(AgeFade.of(ARGB.opaque(h.color()), h.wear()), quiet);
  }

  /** Each file's icon, on its roof or on a dark badge over it. Needs the icons' own picture. */
  void icons(List<MapMarks.Shown<MapView.Icon>> icons, double tall, double badge, float over) {
    for (MapMarks.Shown<MapView.Icon> i : icons) {
      CityMap.House h = i.what().house();
      double x = view.x(h.x());
      double y = view.y(h.z()) - lean(h, tall, view);
      float shown = (float) (i.lit() * view.within(x, y, i.size()));
      if (shown == 0) continue;
      float z = over == 0 ? (float) (8 * step() - rise(h, tall)) : over;
      if (badge > 0)
        picture(FileIcons.BADGE, x, y, i.size(), z, ARGB.white((float) badge * shown), 0);
      int own = ARGB.srgbLerp((float) badge, WHITE, ARGB.opaque(h.color()));
      picture(
          FileIcons.spot(h.icon()), x, y, i.size(), z + step(),
          ARGB.color(Math.round(255 * shown), own), 0);
    }
  }

  /** How far north of its ground a house's roof is. */
  static double lean(CityMap.House h, double tall, MapView view) {
    return rise(h, tall, view) * LEAN;
  }

  /** The gem that marks the start, at the page's edge if the start is off it. */
  void gem(double size, float z) {
    GemLook look = SettingsLoader.gem();
    CityMap.Spot at = city.start();
    double x = Math.clamp(view.x(at.x()), 0, view.size());
    double y = Math.clamp(view.y(at.z()), 0, view.size());
    double bob = Math.sin(seconds * look.bobs()) * size * 0.12;
    double turn = seconds * look.spin();
    double tall = size * 0.75;
    double wide = size * 0.5;
    y -= tall + bob;
    int shine = ARGB.color((int) (255 * colors.glow() / RINGS), look.light(seconds, 0));
    for (int i = RINGS; i > 0; i--) {
      double by = 1 + colors.glowReach() * i;
      kite(x, y, wide * by, tall * by, z, shine, shine);
    }
    double middle = Math.sin(turn) * wide;
    int a = ARGB.opaque(look.light(seconds, 0));
    int b = ARGB.opaque(look.light(seconds, 0.4));
    quad(x - wide, y, z, x + middle, y, z, x, y - tall, z, x, y - tall, z, a);
    quad(x + middle, y, z, x + wide, y, z, x, y - tall, z, x, y - tall, z, b);
    quad(x - wide, y, z, x, y + tall, z, x + middle, y, z, x + middle, y, z,
        ARGB.scaleRGB(a, 0.7f));
    quad(x + middle, y, z, x, y + tall, z, x + wide, y, z, x + wide, y, z,
        ARGB.scaleRGB(b, 0.7f));
  }

  /** A star that points north. */
  void compass(double x, double y, double size, float z) {
    for (int i = 0; i < 4; i++) {
      double turn = Math.PI / 2 * i;
      double long_ = i == 0 ? size : size * 0.7;
      double tipX = x + Math.sin(turn) * long_;
      double tipY = y - Math.cos(turn) * long_;
      double sideX = Math.cos(turn) * size * 0.2;
      double sideY = Math.sin(turn) * size * 0.2;
      int bright = i == 0 ? colors.north() : colors.soft();
      quad(
          x, y, z, tipX, tipY, z, x - sideX, y - sideY, z, x - sideX, y - sideY, z, bright);
      quad(
          x, y, z, x + sideX, y + sideY, z, tipX, tipY, z, tipX, tipY, z,
          ARGB.scaleRGB(bright, 0.55f));
    }
  }

  private void kite(
      double x, double y, double wide, double tall, float z, int left, int right) {
    quad(x, y - tall, z, x - wide, y, z, x, y + tall, z, x, y + tall, z, left);
    quad(x, y - tall, z, x, y + tall, z, x + wide, y, z, x + wide, y, z, right);
  }

  private static MapView.Box inset(MapView.Box b) {
    double by = Math.min(b.right() - b.left(), b.bottom() - b.top()) * 0.06;
    return grow(b, -by);
  }

  private static MapView.Box grow(MapView.Box b, double by) {
    return new MapView.Box(b.left() - by, b.top() - by, b.right() + by, b.bottom() + by);
  }

  /** Part of a picture around a spot, turned clockwise in degrees. */
  void picture(FileIcons.Spot s, double x, double y, double half, float z, int color, double turn) {
    double cos = Math.cos(Math.toRadians(turn)) * half;
    double sin = Math.sin(Math.toRadians(turn)) * half;
    corner(x - cos - sin, y - sin + cos, z, color, s.left(), s.bottom());
    corner(x + cos - sin, y + sin + cos, z, color, s.right(), s.bottom());
    corner(x + cos + sin, y + sin - cos, z, color, s.right(), s.top());
    corner(x - cos + sin, y - sin - cos, z, color, s.left(), s.top());
  }

  void flat(MapView.Box b, float z, int color) {
    quad(
        b.left(), b.bottom(), z, b.right(), b.bottom(), z,
        b.right(), b.top(), z, b.left(), b.top(), z, color);
  }

  private void quad(
      double ax, double ay, float az, double bx, double by, float bz,
      double cx, double cy, float cz, double dx, double dy, float dz, int color) {
    corner(ax, ay, az, color, 0.5f, 0.5f);
    corner(bx, by, bz, color, 0.5f, 0.5f);
    corner(cx, cy, cz, color, 0.5f, 0.5f);
    corner(dx, dy, dz, color, 0.5f, 0.5f);
  }

  private void corner(double x, double y, float z, int color, float u, float v) {
    to.addVertex(pose, (float) x, (float) y, z)
        .setColor(color)
        .setUv(u, v)
        .setLight(LightCoordsUtil.FULL_BRIGHT);
  }
}
