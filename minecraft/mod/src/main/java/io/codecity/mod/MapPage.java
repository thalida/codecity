package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.FileIcons;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.Explored;
import io.codecity.core.render.MapView;
import io.codecity.core.settings.AgeFade;
import io.codecity.core.settings.MapColors;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import java.util.function.DoublePredicate;
import java.util.function.ToDoubleFunction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;

/**
 * Draws a city on a map's page. What you have not been near is a faint sketch; the rest is painted,
 * and its buildings stand up from the page.
 *
 * @param up how far a house has risen, from 0 where nobody has been to 1
 * @param fade how a building shows its age
 * @param quiet how much buildings fade into the ground, from 0 to 1
 */
@Environment(EnvType.CLIENT)
record MapPage(
    PoseStack.Pose pose, VertexConsumer to, CityMap city, MapView view, Explored explored,
    ToDoubleFunction<CityMap.House> up, double seconds, MapColors colors,
    AgeFade fade, double quiet) {
  /** Minecraft's own step between what lies over what on a map. */
  static final float STEP = -0.01f;

  private static final int WHITE = 0xFFFFFFFF;
  private static final double LINE = 0.35;

  /** How far north a roof leans for how high it is, so the walls facing you show. */
  private static final double LEAN = 0.6;

  /** Smaller than this on the page, a house is only a dab of color. */
  private static final double SMALL = 1.5;

  static final double ROOM_FOR_DETAIL = 4;
  /** How far apart windows are, in blocks of the city. */
  private static final double WINDOW = 6;
  private static final int MOST_WINDOWS = 6;

  /** About how often a light goes on or off somewhere in a building. */
  private static final double EVENING = 20;

  /** The page of a night map. */
  void night(MapView.Box page) {
    flat(page, STEP, colors.ink());
    flat(grow(page, -LINE), 1.2f * STEP, colors.page());
  }

  void ground() {
    if (colors.night()) hills();
    else land();
    double widest =
        city.streets().stream().mapToDouble(s -> across(s.at())).max().orElse(1);
    for (CityMap.Street s : city.streets()) road(s, colors.road(across(s.at()) / widest));
    if (colors.night()) for (CityMap.Tree t : city.trees()) tree(t);
    view.of(city.plaza())
        .ifPresent(
            b -> {
              edge(b, grow(b, LINE), colors.ink());
              flat(b, 4.2f * STEP, colors.paper());
            });
  }

  private static int across(BlockRect r) {
    return Math.min(r.maxX() - r.minX(), r.maxZ() - r.minZ());
  }

  /** What is around a street: a line of ink, or its light on the ground at night. */
  private void edge(MapView.Box on, MapView.Box line, int ink) {
    if (!colors.night()) {
      flat(line, 3 * STEP, ink);
      return;
    }
    double reach = Math.min(on.right() - on.left(), on.bottom() - on.top());
    int light = ARGB.color((int) (255 * colors.glow() * 0.3), colors.paper());
    for (int i = 1; i <= 3; i++) flat(grow(on, reach * 0.35 * i), (2.6f + 0.1f * i) * STEP, light);
  }

  /** A commit's tree from above: round leaves, lit from one side. */
  private void tree(CityMap.Tree t) {
    if (!explored.has((t.at().minX() + t.at().maxX()) / 2.0, (t.at().minZ() + t.at().maxZ()) / 2.0))
      return;
    view.of(t.at())
        .ifPresent(
            b -> {
              int leaves = colors.quiet(ARGB.opaque(t.color()), 0.3 + 0.5 * quiet);
              crown(b, 4.4f * STEP, ARGB.scaleRGB(leaves, 0.6f));
              double by = (b.right() - b.left()) * 0.14;
              MapView.Box lit = grow(b, -by);
              crown(
                  new MapView.Box(
                      lit.left() - by / 2, lit.top() - by / 2, lit.right() - by / 2,
                      lit.bottom() - by / 2),
                  4.6f * STEP, leaves);
            });
  }

  private void crown(MapView.Box b, float z, int color) {
    double x = (b.right() - b.left()) * 0.25;
    double y = (b.bottom() - b.top()) * 0.25;
    flat(new MapView.Box(b.left() + x, b.top(), b.right() - x, b.bottom()), z, color);
    flat(new MapView.Box(b.left(), b.top() + y, b.right(), b.bottom() - y), z, color);
  }

  /** Washes grass over every square someone has been near, a row at a time. */
  private void land() {
    double half = view.blocks() / 2;
    int side = Explored.SQUARE;
    BlockRect all = city.land();
    int west = square(Math.max(all.minX(), view.x() - half));
    int east = square(Math.min(all.maxX(), view.x() + half) - 1);
    int north = square(Math.max(all.minZ(), view.z() - half));
    int south = square(Math.min(all.maxZ(), view.z() + half) - 1);
    double near = detail(side * view.size() / view.blocks());
    int mown = ARGB.srgbLerp((float) near, colors.grass(), colors.mown());
    for (int row = north; row <= south; row++) {
      double z = (row + 0.5) * side;
      int top = row * side;
      for (int c = west + (west + row & 1); near > 0 && c <= east; c += 2)
        if (explored.has((c + 0.5) * side, z))
          view.of(new BlockRect(c * side, top, c * side + side, top + side))
              .ifPresent(b -> flat(b, 2.5f * STEP, mown));
      runs(
          west, east, c -> explored.has((c + 0.5) * side, z),
          (from, till, seen) -> {
            if (seen)
              view.of(new BlockRect(from * side, top, till * side, top + side))
                  .ifPresent(b -> flat(b, 2 * STEP, colors.grass()));
          });
    }
  }

  /** The world's own land, each spot as light as its slope makes it on any Minecraft map. */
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
        int color = land(ground, c, row);
        if (c < east && land(ground, c + 1, row) == color) continue;
        int left = city.relief().west();
        if (color != 0)
          view.of(new BlockRect(left + from * cell, top, left + (c + 1) * cell, top + cell))
              .ifPresent(b -> flat(b, 2 * STEP, color));
        from = c + 1;
      }
    }
  }

  /** @return 0 where nobody has been near */
  private int land(MapGround ground, int column, int row) {
    double x = city.relief().west() + (column + 0.5) * ground.cell();
    double z = city.relief().north() + (row + 0.5) * ground.cell();
    return explored.has(x, z) ? ground.color(column, row) : 0;
  }

  private static int square(double at) {
    return (int) Math.floor(at / Explored.SQUARE);
  }

  private interface Run {
    void draw(int from, int till, boolean seen);
  }

  /** Joins neighbors that are alike, so there is less to draw. */
  private static void runs(int first, int last, DoublePredicate seen, Run run) {
    int from = first;
    for (int at = first; at <= last; at++) {
      boolean now = seen.test(at);
      if (at < last && seen.test(at + 1) == now) continue;
      run.draw(from, at + 1, now);
      from = at + 1;
    }
  }

  private void road(CityMap.Street s, int color) {
    BlockRect r = s.at();
    if (view.of(r).isEmpty()) return;
    int side = Explored.SQUARE;
    double middle = s.along() ? (r.minZ() + r.maxZ()) / 2.0 : (r.minX() + r.maxX()) / 2.0;
    int start = s.along() ? r.minX() : r.minZ();
    int end = s.along() ? r.maxX() : r.maxZ();
    runs(
        square(start), square(end - 1),
        c -> {
          double at = (c + 0.5) * side;
          return s.along() ? explored.has(at, middle) : explored.has(middle, at);
        },
        (from, till, seen) -> {
          int a = Math.max(start, from * side);
          int b = Math.min(end, till * side);
          BlockRect part =
              s.along()
                  ? new BlockRect(a, r.minZ(), b, r.maxZ())
                  : new BlockRect(r.minX(), a, r.maxX(), b);
          view.of(part)
              .ifPresent(
                  on -> {
                    MapView.Box wide =
                        s.along()
                            ? new MapView.Box(
                                on.left(), on.top() - LINE, on.right(), on.bottom() + LINE)
                            : new MapView.Box(
                                on.left() - LINE, on.top(), on.right() + LINE, on.bottom());
                    if (seen) edge(on, wide, colors.ink());
                    else flat(wide, 3 * STEP, colors.sketch());
                    flat(on, 4 * STEP, seen || !colors.night() ? color : colors.faint());
                  });
        });
  }

  /** Every house that's on the page, from the north so nearer ones cover farther ones. */
  void houses(double tall) {
    for (CityMap.House h : city.houses())
      view.of(h.at())
          .ifPresent(
              b -> {
                double risen = up.applyAsDouble(h);
                if (risen == 0) sketch(b);
                else house(h, inset(b), rise(h, tall) * risen);
              });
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

  /** How much small things show on something this wide, from 0 to 1, so they never pop up. */
  private static double detail(double wide) {
    return Math.clamp(2 * (wide / ROOM_FOR_DETAIL - 1), 0, 1);
  }

  private void sketch(MapView.Box on) {
    MapView.Box b = inset(on);
    if (Math.min(b.right() - b.left(), b.bottom() - b.top()) < ROOM_FOR_DETAIL / 2) {
      flat(b, 5 * STEP, colors.faint());
      return;
    }
    flat(
        new MapView.Box(b.left(), b.top(), b.right(), b.top() + LINE), 5 * STEP,
        colors.sketch());
    flat(
        new MapView.Box(b.left(), b.bottom() - LINE, b.right(), b.bottom()), 5 * STEP,
        colors.sketch());
    flat(
        new MapView.Box(b.left(), b.top(), b.left() + LINE, b.bottom()), 5 * STEP,
        colors.sketch());
    flat(
        new MapView.Box(b.right() - LINE, b.top(), b.right(), b.bottom()), 5 * STEP,
        colors.sketch());
  }

  private void house(CityMap.House h, MapView.Box b, double high) {
    // Its own width, not what the map's edge leaves of it.
    double wide = (h.at().maxX() - h.at().minX()) * view.size() / view.blocks();
    if (h.height() == 0) {
      flat(b, 5 * STEP, colors.earth());
      return;
    }
    int color = own(h);
    if (wide < SMALL) {
      flat(b, 5 * STEP, color);
      return;
    }
    float low = 5 * STEP;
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
    if (colors.night()) {
      // Each era has its own edge around the roof.
      flat(roof, z, colors.quiet(ARGB.opaque(h.era()), quiet));
      flat(inset(inset(roof)), z + STEP, color);
    } else {
      flat(roof, z, ARGB.scaleRGB(color, 0.8f));
      flat(inset(roof), z + STEP, color);
    }
    if (detail(wide) > 0) windows(h, b, high, detail(wide));
  }

  /** A building's color for its file's type and age. */
  private int own(CityMap.House h) {
    return colors.quiet(fade.of(ARGB.opaque(h.color()), h.old()), quiet);
  }

  /** The newer the last edit, the more windows are lit. */
  private void windows(CityMap.House h, MapView.Box b, double high, double shown) {
    int across = (int) Math.clamp((h.at().maxX() - h.at().minX()) / WINDOW, 1, MOST_WINDOWS);
    int floors =
        (int) Math.clamp(high * view.blocks() / view.size() * LEAN / WINDOW, 0, MOST_WINDOWS);
    int wall = ARGB.scaleRGB(own(h), 0.62f);
    double room = (b.right() - b.left()) / across;
    for (int f = 0; f < floors; f++)
      for (int i = 0; i < across; i++) {
        long seed = (h.at().minX() * 31L + h.at().minZ()) * 31 + f * 7L + i;
        double own = part(seed);
        long night = (long) Math.floor(seconds / EVENING + own);
        boolean lit = part(seed * 31 + night) > h.age() / 100;
        double low = (f + 0.3) / floors;
        double top = (f + 0.8) / floors;
        double left = b.left() + (i + 0.28) * room;
        double right = b.left() + (i + 0.72) * room;
        int glass = lit ? colors.light() : ARGB.scaleRGB(own(h), 0.3f);
        onWall(
            b, high, left, right, low, top,
            ARGB.srgbLerp((float) shown, wall, colors.quiet(glass, quiet)));
      }
  }

  /** A piece of the wall you see, with its height from 0 to 1. */
  private void onWall(
      MapView.Box b, double high, double left, double right, double low, double top, int color) {
    double y = b.bottom() + 0.03;
    float near = 5 * STEP + STEP;
    quad(
        left, y - low * high * LEAN, (float) (near - low * high),
        right, y - low * high * LEAN, (float) (near - low * high),
        right, y - top * high * LEAN, (float) (near - top * high),
        left, y - top * high * LEAN, (float) (near - top * high), color);
  }

  /** Each file's icon, on its roof or on a dark badge over it. Needs the icons' own picture. */
  void icons(List<MapMarks.Shown<MapView.Icon>> icons, double tall, double badge, float over) {
    for (MapMarks.Shown<MapView.Icon> i : icons) {
      CityMap.House h = i.what().house();
      if (up.applyAsDouble(h) != 1) continue;
      double x = view.x(h.x());
      double y = view.y(h.z()) - lean(h, tall, view);
      float shown = (float) (i.lit() * view.within(x, y, i.size()));
      if (shown == 0) continue;
      float z = over == 0 ? (float) (8 * STEP - rise(h, tall)) : over;
      if (badge > 0)
        picture(FileIcons.BADGE, x, y, i.size(), z, ARGB.white((float) badge * shown), 0);
      int own = ARGB.srgbLerp((float) badge, WHITE, ARGB.opaque(h.color()));
      picture(
          FileIcons.spot(h.icon()), x, y, i.size(), z + STEP,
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
    if (colors.night()) {
      int shine = ARGB.color((int) (255 * colors.glow() * 0.35), look.light(seconds, 0));
      for (double by = 2.5; by > 1; by -= 0.5)
        kite(x, y, wide * by, tall * by, z, shine, shine);
    } else kite(x, y, wide + 0.6, tall + 0.8, z, colors.ink(), colors.ink());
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

  /** A star that points north, in ink on paper. */
  void compass(double x, double y, double size, float z) {
    for (int i = 0; i < 4; i++) {
      double turn = Math.PI / 2 * i;
      double long_ = i == 0 ? size : size * 0.7;
      double tipX = x + Math.sin(turn) * long_;
      double tipY = y - Math.cos(turn) * long_;
      double sideX = Math.cos(turn) * size * 0.2;
      double sideY = Math.sin(turn) * size * 0.2;
      int bright = i == 0 ? 0xFFC0392B : colors.night() ? colors.soft() : 0xFF8A6A45;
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

  /** An ink border around the city, with the page past it. */
  void border(float z) {
    double s = view.size();
    double out = 1;
    double in = out - 0.6;
    int color = colors.ink();
    flat(new MapView.Box(-out, -out, s + out, -in), z, color);
    flat(new MapView.Box(-out, s + in, s + out, s + out), z, color);
    flat(new MapView.Box(-out, -in, -in, s + in), z, color);
    flat(new MapView.Box(s + in, -in, s + out, s + in), z, color);
  }

  private static double part(long seed) {
    long mixed = (seed ^ seed >>> 30) * 0xBF58476D1CE4E5B9L;
    mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
    return (mixed >>> 40) / (double) (1 << 24);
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
