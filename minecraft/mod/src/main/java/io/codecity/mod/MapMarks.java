package io.codecity.mod;

import io.codecity.core.amount.Fade;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.MapView;
import io.codecity.core.settings.MapLabels;
import io.codecity.core.settings.SettingsLoader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;

/**
 * The names and icons on a city's map. In your hand they are only picked anew when it has zoomed a good
 * deal, and the old ones fade into the new, so nothing blinks while you fly.
 */
@Environment(EnvType.CLIENT)
record MapMarks(
    List<MapMarks.Shown<MapView.Name>> names, List<MapMarks.Shown<MapView.Icon>> icons) {
  /** How much farther out the map is each time they are picked anew. */
  private static final double STEP = 1.25;
  /** A jump or a flight of stairs is never enough. */
  private static final double SPARE = 0.3;
  /** In how many steps they change with height besides. */
  private static final int HEIGHTS = 4;

  /** @param blocks how many blocks across the map they are picked for is */
  record Zoom(double blocks, double above) {}

  /** @param lit how much of it there is by now, from 0 to 1 */
  record Shown<T>(T what, double lit, double size) {}

  private record Picked(
      CityMap city, Zoom at, MapLabels as, List<MapView.Name> names, List<MapView.Icon> icons) {
    static final Picked NONE = new Picked(null, null, null, List.of(), List.of());
  }

  private static final Fading<MapView.Name> NAMES = new Fading<>();
  private static final Fading<MapView.Icon> ICONS = new Fading<>();
  private static Picked held = Picked.NONE;
  private static Picked wall = Picked.NONE;
  private static Picked picture = Picked.NONE;
  private static double last;

  /** The zoom to pick for, never closer than the map itself, or they would touch. */
  static Zoom zoom(MapView view, MapView all, double above) {
    double near = Math.min(SettingsLoader.mapDistance(), view.blocks());
    double steps = Math.ceil(Math.log(view.blocks() / near) / Math.log(STEP) - SPARE);
    double blocks = near * Math.pow(STEP, Math.max(0, steps) + SPARE);
    double height = Math.ceil(above * HEIGHTS - SPARE) / HEIGHTS;
    return new Zoom(Math.min(blocks, all.blocks()), Math.max(0, height));
  }

  /** For the map in your hand, a little closer to what belongs there than the last time. */
  static MapMarks held(CityMap city, Zoom zoom, double size, double now) {
    if (held.city != city) {
      NAMES.clear();
      ICONS.clear();
    }
    held = again(held, city, zoom, size, SettingsLoader.mapLabels(zoom.above));
    double fade = SettingsLoader.mapFade();
    double passed = now - last;
    last = now;
    NAMES.towards(
        held.names, n -> n.text() + Math.round(n.x()) + "/" + Math.round(n.z()),
        MapView.Name::high, fade, passed);
    ICONS.towards(held.icons, MapView.Icon::house, MapView.Icon::half, fade, passed);
    return new MapMarks(NAMES.shown(), ICONS.shown());
  }

  /** For a map in a frame, which always shows the same. */
  static MapMarks onWall(CityMap city, Zoom zoom, double size) {
    wall = again(wall, city, zoom, size, SettingsLoader.mapLabels(zoom.above));
    return still(wall);
  }

  /** For a picture, which is drawn anew only when it zooms or moves. */
  static MapMarks picked(CityMap city, Zoom zoom, double size, MapLabels as) {
    picture = again(picture, city, zoom, size, as);
    return still(picture);
  }

  private static MapMarks still(Picked all) {
    return new MapMarks(
        all.names.stream().map(n -> new Shown<>(n, 1, n.high())).toList(),
        all.icons.stream().map(i -> new Shown<>(i, 1, i.half())).toList());
  }

  /** Without the names that are smaller than this. */
  MapMarks legible(double least) {
    return new MapMarks(names.stream().filter(n -> n.size >= least).toList(), icons);
  }

  private static Picked again(
      Picked last, CityMap city, Zoom zoom, double size, MapLabels as) {
    boolean same = last.city == city && zoom.equals(last.at) && as.equals(last.as);
    return same ? last : pick(city, zoom, size, as);
  }

  private static Picked pick(CityMap city, Zoom zoom, double size, MapLabels as) {
    MapView view = new MapView(0, 0, zoom.blocks, size);
    var font = Minecraft.getInstance().font;
    List<MapView.Name> names =
        as.name() == 0
            ? List.of()
            : view.names(
                city.streets(), as.name(), as.usual(), as.least(),
                s -> (double) font.width(s) / font.lineHeight);
    double tall = SettingsLoader.mapTallness();
    List<MapView.Icon> icons =
        as.icon() == 0
            ? List.of()
            : view.icons(
                MapView.biggestFirst(city), as.icon(), as.over(), as.from(), names,
                h -> MapPage.lean(h, tall, view));
    return new Picked(city, zoom, as, names, icons);
  }

  private static final class Fading<T> {
    private final Map<Object, Shown<T>> all = new HashMap<>();

    void clear() {
      all.clear();
    }

    void towards(
        List<T> want, Function<T, Object> key, ToDoubleFunction<T> size, double fade,
        double passed) {
      Map<Object, T> wanted = new HashMap<>();
      want.forEach(w -> wanted.put(key.apply(w), w));
      all.replaceAll(
          (k, s) -> {
            T now = wanted.remove(k);
            if (now == null)
              return new Shown<>(s.what, Fade.step(s.lit, false, fade, fade, passed), s.size);
            double to = size.applyAsDouble(now);
            return new Shown<>(
                now, Fade.step(s.lit, true, fade, fade, passed),
                Fade.near(s.size, to, fade, passed));
          });
      all.values().removeIf(s -> s.lit <= 0);
      // Nothing was there yet when a map is first looked at, so nothing has to fade in.
      double from = all.isEmpty() ? 1 : Fade.step(0, true, fade, fade, passed);
      wanted.forEach((k, w) -> all.put(k, new Shown<>(w, from, size.applyAsDouble(w))));
    }

    List<Shown<T>> shown() {
      return List.copyOf(all.values());
    }
  }
}
