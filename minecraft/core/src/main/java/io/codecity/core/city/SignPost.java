package io.codecity.core.city;

import io.codecity.core.layout.Axis;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.render.BlockRect;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A post on a corner where a street leaves its parent, with a sign for each of the two. Every sign
 * hangs out over the other street, in line with the one it names.
 *
 * @param side the street that starts here, and where its sign is from the post
 * @param main the street it leaves, and where its sign is from the post
 */
public record SignPost(int x, int z, Arm side, Arm main) {
  /** A street's name, one block from the post. */
  public record Arm(String name, int dx, int dz) {}

  private record Spot(int x, int z) {}

  /** One for each street that leaves another, unless something is built on both its corners. */
  public static List<SignPost> of(City city) {
    Map<String, CityStreet> byPath = new HashMap<>();
    for (CityStreet s : city.streets()) byPath.put(s.path(), s);
    Map<Long, List<BlockRect>> built = new HashMap<>();
    note(built, city.plaza());
    city.streets().forEach(s -> note(built, s.base()));
    city.buildings().forEach(b -> note(built, b.base()));
    Set<Spot> taken = new HashSet<>();
    List<SignPost> out = new ArrayList<>();
    for (StreetSign at : StreetSign.of(city)) {
      if (at.street().root()) continue;
      CityStreet parent = byPath.get(LayoutEngine.parentPath(at.street().path()));
      if (parent == null) continue;
      corner(at, parent, built, taken).ifPresent(out::add);
    }
    return out;
  }

  private static Optional<SignPost> corner(
      StreetSign at, CityStreet parent, Map<Long, List<BlockRect>> built, Set<Spot> taken) {
    CityStreet s = at.street();
    BlockRect r = s.base();
    BlockRect road = parent.base();
    boolean along = s.axis() == Axis.X;
    // Which way the street runs off, away from its parent.
    int away =
        along
            ? r.minX() + r.maxX() > road.minX() + road.maxX() ? 1 : -1
            : r.minZ() + r.maxZ() > road.minZ() + road.maxZ() ? 1 : -1;
    int end = (int) (along ? at.x() : at.z()) - (away > 0 ? 0 : 1);
    for (int which : new int[] {1, -1}) {
      int edge =
          along ? which > 0 ? r.maxZ() : r.minZ() - 1 : which > 0 ? r.maxX() : r.minX() - 1;
      Spot spot = along ? new Spot(end, edge) : new Spot(edge, end);
      if (isBuilt(built, spot) || !taken.add(spot)) continue;
      Arm side = along ? new Arm(s.name(), -away, 0) : new Arm(s.name(), 0, -away);
      Arm main =
          along ? new Arm(parent.name(), 0, -which) : new Arm(parent.name(), -which, 0);
      return Optional.of(new SignPost(spot.x, spot.z, side, main));
    }
    return Optional.empty();
  }

  private static void note(Map<Long, List<BlockRect>> built, BlockRect r) {
    for (int cx = r.minX() >> 4; cx <= r.maxX() >> 4; cx++)
      for (int cz = r.minZ() >> 4; cz <= r.maxZ() >> 4; cz++)
        built.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(r);
  }

  private static boolean isBuilt(Map<Long, List<BlockRect>> built, Spot at) {
    return built.getOrDefault(key(at.x >> 4, at.z >> 4), List.of()).stream()
        .anyMatch(r -> r.contains(at.x, at.z));
  }

  private static long key(int cx, int cz) {
    return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
  }
}
