package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.FileIcons;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.Explored;
import io.codecity.core.render.MapView;
import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.SettingsLoader;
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
 */
@Environment(EnvType.CLIENT)
record MapPage(
    PoseStack.Pose pose, VertexConsumer to, CityMap city, MapView view, Explored explored,
    ToDoubleFunction<CityMap.House> up, double seconds) {
  static final int INK = 0xFF4A3420;
  static final int PAPER = 0xFFE9D8AE;

  /** Minecraft's own step between what lies over what on a map. */
  static final float STEP = -0.01f;

  // All solid: what is see-through on a held map shows the world behind it, not the page.
  private static final int GRASS = 0xFFA9B66A;
  private static final int MOWN = 0xFF9FAD61;
  private static final int BARE = 0xFFB08A5E;
  private static final int SKETCH = 0xFFA88D68;
  private static final int FAINT = 0xFFC4AC82;
  private static final int SHADOW = 0xFF7F8A4B;
  private static final int LIT = 0xFFFFE08A;
  private static final int WOOD = 0xFF5B3A1E;
  private static final double LINE = 0.35;

  /** How far north a roof leans for how high it is, so the walls facing you show. */
  private static final double LEAN = 0.6;

  /** Smaller than this on the page, a house is only a dab of color. */
  private static final double SMALL = 1.5;

  private static final double ROOM_FOR_DETAIL = 4;
  private static final double WINDOW = 2.2;
  private static final int MOST_WINDOWS = 6;

  /** About how often a light goes on or off somewhere in a building. */
  private static final double EVENING = 20;

  void ground() {
    land();
    for (CityMap.Street s : city.streets()) road(s);
    view.of(city.plaza())
        .ifPresent(
            b -> {
              flat(grow(b, LINE), 3 * STEP, INK);
              flat(b, 5 * STEP, PAPER);
            });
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
    boolean near = side * view.size() / view.blocks() > ROOM_FOR_DETAIL;
    for (int row = north; row <= south; row++) {
      double z = (row + 0.5) * side;
      int top = row * side;
      for (int c = west + (west + row & 1); near && c <= east; c += 2)
        if (explored.has((c + 0.5) * side, z))
          view.of(new BlockRect(c * side, top, c * side + side, top + side))
              .ifPresent(b -> flat(b, 2.5f * STEP, MOWN));
      runs(
          west, east, c -> explored.has((c + 0.5) * side, z),
          (from, till, seen) -> {
            if (seen)
              view.of(new BlockRect(from * side, top, till * side, top + side))
                  .ifPresent(b -> flat(b, 2 * STEP, GRASS));
          });
    }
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

  private void road(CityMap.Street s) {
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
                    flat(wide, 3 * STEP, seen ? INK : SKETCH);
                    flat(on, 4 * STEP, PAPER);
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
    double most = Math.max(1, h.at().maxX() - h.at().minX());
    return h.height() == 0
        ? 0
        : tall * Math.sqrt(h.height() * most) / 2 * view.size() / view.blocks();
  }

  private void sketch(MapView.Box on) {
    MapView.Box b = inset(on);
    if (Math.min(b.right() - b.left(), b.bottom() - b.top()) < ROOM_FOR_DETAIL / 2) {
      flat(b, 5 * STEP, FAINT);
      return;
    }
    flat(new MapView.Box(b.left(), b.top(), b.right(), b.top() + LINE), 5 * STEP, SKETCH);
    flat(new MapView.Box(b.left(), b.bottom() - LINE, b.right(), b.bottom()), 5 * STEP, SKETCH);
    flat(new MapView.Box(b.left(), b.top(), b.left() + LINE, b.bottom()), 5 * STEP, SKETCH);
    flat(new MapView.Box(b.right() - LINE, b.top(), b.right(), b.bottom()), 5 * STEP, SKETCH);
  }

  private void house(CityMap.House h, MapView.Box b, double high) {
    double wide = b.right() - b.left();
    if (h.height() == 0) {
      flat(b, 5 * STEP, BARE);
      return;
    }
    int color = ARGB.opaque(h.color());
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
        b.right() + cast, b.top() - cast / 2, low, b.right(), b.top(), low, SHADOW);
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
    flat(roof, z, ARGB.scaleRGB(color, 0.8f));
    flat(inset(roof), z + STEP, color);
    if (wide < ROOM_FOR_DETAIL) return;
    windows(h, b, high);
    door(h, b, high);
  }

  /** The newer the last edit, the more windows are lit. */
  private void windows(CityMap.House h, MapView.Box b, double high) {
    int across = (int) Math.clamp((b.right() - b.left()) / WINDOW, 1, MOST_WINDOWS);
    int floors = (int) Math.clamp(high * LEAN / WINDOW, 0, MOST_WINDOWS);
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
        onWall(
            b, high, left, right, low, top,
            lit ? LIT : ARGB.scaleRGB(ARGB.opaque(h.color()), 0.3f));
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

  /** A step on the ground, and an arrow on the roof that shows even when the house hides the step. */
  private void door(CityMap.House h, MapView.Box b, double high) {
    double x = view.x(h.door().x());
    double y = view.y(h.door().z());
    // The page's edge may have cut that part of the house off.
    if (x < 0 || y < 0 || x > view.size() || y > view.size()) return;
    double outX = 0;
    double outY = 0;
    switch (h.door().out()) {
      case NORTH -> outY = -1;
      case SOUTH -> outY = 1;
      case WEST -> outX = -1;
      case EAST -> outX = 1;
    }
    if (outX != 0) x = outX < 0 ? b.left() : b.right();
    else y = outY < 0 ? b.top() : b.bottom();
    double half = 0.8;
    flat(
        new MapView.Box(
            x - (outX < 0 ? 1.4 : outX > 0 ? 0 : half), y - (outY < 0 ? 1.4 : outY > 0 ? 0 : half),
            x + (outX > 0 ? 1.4 : outX < 0 ? 0 : half), y + (outY > 0 ? 1.4 : outY < 0 ? 0 : half)),
        6 * STEP, WOOD);
    if (outY > 0) onWall(b, high, x - half, x + half, 0, 0.6, WOOD);
    float z = (float) (5 * STEP - high + 2 * STEP);
    double roofY = y - high * LEAN;
    double tipX = x + outX * 0.9;
    double tipY = roofY + outY * 0.9;
    double backX = x - outX * 1.1;
    double backY = roofY - outY * 1.1;
    quad(
        backX + outY * 1.2, backY - outX * 1.2, z, backX - outY * 1.2, backY + outX * 1.2, z,
        tipX, tipY, z, tipX, tipY, z, INK);
  }

  /** Each file's icon, lying on its roof. Needs the icons' own picture. */
  void icons(double most, double tall) {
    for (CityMap.House h : city.houses()) {
      if (h.height() == 0) continue;
      double x = view.x(h.x());
      double y = view.y(h.z());
      double wide = (h.at().maxX() - h.at().minX()) * view.size() / view.blocks();
      double half = Math.min(most, wide * 0.6) / 2;
      double room = wide / 2;
      if (wide < ROOM_FOR_DETAIL || x < room || y < room) continue;
      if (x > view.size() - room || y > view.size() - room) continue;
      if (up.applyAsDouble(h) != 1) continue;
      double high = rise(h, tall);
      picture(
          FileIcons.spot(h.icon()), x, y - high * LEAN, half,
          (float) (5 * STEP - high + 3 * STEP), 0xFFFFFFFF, 0);
    }
  }

  /** The gem that marks the start, at the page's edge if the start is off it. */
  void gem(double size, float z) {
    GemLook look = SettingsLoader.gem();
    BlockRect p = city.plaza();
    double x = Math.clamp(view.x((p.minX() + p.maxX()) / 2.0), 0, view.size());
    double y = Math.clamp(view.y((p.minZ() + p.maxZ()) / 2.0), 0, view.size());
    double bob = Math.sin(seconds * look.bobs()) * size * 0.12;
    double turn = seconds * look.spin();
    double tall = size * 0.75;
    double wide = size * 0.5;
    y -= tall + bob;
    kite(x, y, wide + 0.6, tall + 0.8, z, INK, INK);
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

  /** What a street's name is written on. */
  void plate(MapView.Name n, double wide, double high, float z) {
    double x = (n.turned() ? high : wide + 1) / 2;
    double y = (n.turned() ? wide + 1 : high) / 2;
    MapView.Box b = new MapView.Box(n.x() - x, n.y() - y, n.x() + x, n.y() + y);
    flat(grow(b, 0.3), z, SKETCH);
    flat(b, z, PAPER);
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
      int bright = i == 0 ? 0xFFC0392B : 0xFF8A6A45;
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
    int color = INK;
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
