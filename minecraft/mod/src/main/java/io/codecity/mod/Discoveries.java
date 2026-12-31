package io.codecity.mod;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Explored;
import io.codecity.core.settings.SettingsLoader;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/** What there is to find in a city. The game's own advancements remember who found it. */
record Discoveries(Map<String, List<BlockRect>> files, List<Way> ways, BlockRect plaza) {
  /** Any higher and someone is flying over it. */
  private static final double WALKING = CityBuildings.STREET + 4;

  /** @param style which age it is from */
  private record Way(double x, double z, int style) {}

  static Discoveries of(CityDrawing drawing) {
    List<CityBuilding> all = drawing.city().buildings();
    Map<String, List<BlockRect>> files = new HashMap<>();
    files.put(CityIcons.Kind.OLDEST.found(), most(all, b -> b.facts().created() == null ? null : -b.facts().created()));
    files.put(CityIcons.Kind.LATEST.found(), most(all, b -> b.facts().edited()));
    files.put(CityIcons.Kind.TALLEST.found(), most(all, b -> b.lot() ? null : (long) b.height()));
    files.put(CityIcons.Kind.EMPTY.found(), most(all, b -> b.lot() ? 0L : null));
    List<Way> ways =
        drawing.streets().entrances().stream()
            .map(
                e -> {
                  BlockRect r = e.street().road();
                  return new Way(
                      (r.minX() + r.maxX()) / 2.0, (r.minZ() + r.maxZ()) / 2.0, e.style());
                })
            .toList();
    return new Discoveries(files, ways, drawing.city().plaza());
  }

  /** One place for each kind there is, the closest to where people arrive, for the map. */
  List<CityIcons.Find> finds() {
    double x = (plaza.minX() + plaza.maxX()) / 2.0;
    double z = (plaza.minZ() + plaza.maxZ()) / 2.0;
    return Stream.of(CityIcons.Kind.values())
        .flatMap(
            k ->
                files.get(k.found()).stream()
                    .min(Comparator.comparingDouble(r -> away(r, x, z)))
                    .map(r -> new CityIcons.Find(k, r))
                    .stream())
        .toList();
  }

  /** Every building with the most of something, as several can share it. */
  private static List<BlockRect> most(List<CityBuilding> all, Function<CityBuilding, Long> of) {
    Long best = all.stream().map(of).filter(Objects::nonNull).max(Long::compare).orElse(null);
    if (best == null) return List.of();
    return all.stream().filter(b -> best.equals(of.apply(b))).map(CityBuilding::base).toList();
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
    files.forEach(
        (name, places) -> {
          if (places.stream().anyMatch(r -> away(r, x, z) <= from)) award(player, name);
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
