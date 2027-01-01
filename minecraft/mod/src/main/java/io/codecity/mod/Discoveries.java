package io.codecity.mod;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.FileFacts;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.tree.CityTree;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/** What there is to find in a city. */
record Discoveries(Map<CityIcons.Kind, List<BlockRect>> places, BlockRect plaza) {
  static Discoveries of(CityDrawing drawing) {
    List<CityBuilding> all = drawing.city().buildings();
    List<CityTree> trees = drawing.city().trees();
    Function<CityBuilding, BlockRect> base = CityBuilding::base;
    Function<CityTree, BlockRect> crown = CityMap.Tree::crown;
    Map<CityIcons.Kind, List<BlockRect>> places = new EnumMap<>(CityIcons.Kind.class);
    places.put(CityIcons.Kind.OLDEST, most(all, base, b -> less(b.facts().created())));
    places.put(CityIcons.Kind.LATEST, most(all, base, b -> b.facts().edited()));
    places.put(
        CityIcons.Kind.MOST_EDITED, most(all, base, b -> some(b.facts().changes())));
    places.put(CityIcons.Kind.LONGEST, most(all, base, b -> some(b.facts().lines())));
    places.put(CityIcons.Kind.BIGGEST_FILE, most(all, base, b -> some(b.facts().size())));
    places.put(
        CityIcons.Kind.FIRST_COMMIT,
        most(trees, crown, t -> less(FileFacts.moment(t.commit()))));
    places.put(
        CityIcons.Kind.LAST_COMMIT, most(trees, crown, t -> FileFacts.moment(t.commit())));
    places.put(
        CityIcons.Kind.BIGGEST_COMMIT, most(trees, crown, t -> (long) t.commit().files()));
    List<StreetPlan> streets =
        drawing.streets().entrances().stream().map(CityStreets.Entrance::street).toList();
    places.put(
        CityIcons.Kind.BIGGEST_FOLDER,
        most(streets, StreetPlan::road, s -> some(s.street().files())));
    places.put(
        CityIcons.Kind.FRESHEST,
        most(streets, StreetPlan::road, s -> some(s.street().lately())));
    // One with the newest edit of all in it, like the repo's own, is anything but stale.
    Long newest = streets.stream()
        .map(s -> s.facts().edited()).filter(Objects::nonNull).max(Long::compare).orElse(null);
    places.put(
        CityIcons.Kind.STALEST,
        most(
            streets, StreetPlan::road,
            s -> Objects.equals(s.facts().edited(), newest) ? null : less(s.facts().edited())));
    return new Discoveries(places, drawing.city().plaza());
  }

  /** One place for each kind there is, the closest to where people arrive, for the map. */
  List<CityIcons.Find> finds() {
    double x = (plaza.minX() + plaza.maxX()) / 2.0;
    double z = (plaza.minZ() + plaza.maxZ()) / 2.0;
    return places.entrySet().stream()
        .flatMap(
            e ->
                e.getValue().stream()
                    .min(Comparator.comparingDouble(r -> away(r, x, z)))
                    .map(r -> new CityIcons.Find(e.getKey(), r))
                    .stream())
        .toList();
  }

  /** None at all isn't the most of anything. */
  private static Long some(Number many) {
    return many == null || many.longValue() == 0 ? null : many.longValue();
  }

  /** For what has the least of something, or null if nobody knows. */
  private static Long less(Long of) {
    return of == null ? null : -of;
  }

  /** All with the most of something, as several can share it. */
  private static <T> List<BlockRect> most(
      List<T> all, Function<T, BlockRect> at, Function<T, Long> of) {
    Long best = all.stream().map(of).filter(Objects::nonNull).max(Long::compare).orElse(null);
    if (best == null) return List.of();
    return all.stream().filter(t -> best.equals(of.apply(t))).map(at).toList();
  }

  private static double away(BlockRect r, double x, double z) {
    return Math.hypot(
        x - Math.clamp(x, r.minX(), r.maxX()), z - Math.clamp(z, r.minZ(), r.maxZ()));
  }
}
