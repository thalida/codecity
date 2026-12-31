package io.codecity.mod;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.FileFacts;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.Explored;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.tree.CityTree;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/** What there is to find in a city. The game's own advancements remember who found it. */
record Discoveries(
    Map<CityIcons.Kind, List<BlockRect>> places, List<Way> ways, BlockRect plaza) {
  /** Any higher and someone is flying over it. */
  private static final double WALKING = CityBuildings.STREET + 4;

  /** @param style which age it is from */
  private record Way(double x, double z, int style) {}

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
    List<Way> ways =
        drawing.streets().entrances().stream()
            .map(
                e -> {
                  BlockRect r = e.street().road();
                  return new Way(
                      (r.minX() + r.maxX()) / 2.0, (r.minZ() + r.maxZ()) / 2.0, e.style());
                })
            .toList();
    return new Discoveries(places, ways, drawing.city().plaza());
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

  /** Looks at where a player is now. */
  void look(ServerPlayer player, CodeCityMod.Services services) {
    if (!SettingsLoader.advancements()) return;
    award(player, "city");
    if (player.getY() > WALKING) return;
    double x = player.getX();
    double z = player.getZ();
    // What is next to where someone arrives isn't found by just arriving.
    if (away(plaza, x, z) == 0) return;
    double from = SettingsLoader.foundFrom();
    places.forEach(
        (kind, at) -> {
          if (at.stream().anyMatch(r -> away(r, x, z) <= from)) award(player, kind.found());
        });
    int city = CityWorlds.number(player.level().dimension());
    if (services.walked().visit(player.getUUID(), city, x, z, 0).isEmpty()) return;
    Explored walked = new Explored();
    walked.add(services.walked().squares(player.getUUID(), city));
    Set<Integer> styles = new HashSet<>();
    Set<Integer> seen = new HashSet<>();
    int left = 0;
    for (Way w : ways) {
      styles.add(w.style);
      if (walked.has(w.x, w.z)) seen.add(w.style);
      else left++;
    }
    // With only one there is nothing to look for.
    if (styles.size() > 1 && seen.size() == styles.size()) award(player, "ages");
    if (ways.size() > 1 && left == 0) award(player, "streets");
  }

  private static double away(BlockRect r, double x, double z) {
    return Math.hypot(
        x - Math.clamp(x, r.minX(), r.maxX()), z - Math.clamp(z, r.minZ(), r.maxZ()));
  }

  private static void award(ServerPlayer player, String name) {
    AdvancementHolder found =
        player.level().getServer().getAdvancements().get(CodeCityMod.id(name));
    if (found == null) return;
    for (String left : player.getAdvancements().getOrStartProgress(found).getRemainingCriteria())
      player.getAdvancements().award(found, left);
  }
}
