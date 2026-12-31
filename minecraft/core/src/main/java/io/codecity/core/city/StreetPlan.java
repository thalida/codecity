package io.codecity.core.city;

import io.codecity.core.layout.Axis;
import io.codecity.core.layout.Facing;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A street as it is walked: in through its entrance, past the streets that leave it, to its end.
 *
 * @param from the street it leaves, or null for the main one, which starts at the plaza
 * @param road its own ground, from its entrance on. The rest of it lies under its parent.
 * @param entrance which way you look when you walk out of it
 * @param facts what is in its folder, or in the nearest one above it with any files
 * @param leaving the streets that start along this one
 */
public record StreetPlan(
    CityStreet street, CityStreet from, BlockRect road, Facing entrance, FolderFacts facts,
    List<StreetPlan> leaving) {
  private static final FolderFacts EMPTY =
      new FolderFacts(0, MostCommon.Why.COMMON, null, null, 0, 0);

  /** Every street, each after the one it leaves. */
  public static List<StreetPlan> of(City city) {
    Map<String, FolderFacts> facts = 
        FolderFacts.of(city.buildings(), SettingsLoader.streetLook().nearEras());
    Map<String, CityStreet> streets = new HashMap<>();
    for (CityStreet s : city.streets()) streets.put(s.path(), s);
    Map<String, StreetPlan> plans = new HashMap<>();
    List<StreetPlan> out = new ArrayList<>();
    for (CityStreet s :
        city.streets().stream()
            .sorted(Comparator.comparingInt(CityStreet::depth))
            .toList()) {
      String above = LayoutEngine.parentPath(s.path());
      CityStreet from = s.root() ? null : streets.get(above);
      FolderFacts own =
          facts.getOrDefault(
              s.path(), plans.containsKey(above) ? plans.get(above).facts.empty() : EMPTY);
      StreetPlan plan = of(s, from, own);
      plans.put(s.path(), plan);
      if (from != null) plans.get(above).leaving.add(plan);
      out.add(plan);
    }
    return out;
  }

  private static StreetPlan of(CityStreet s, CityStreet from, FolderFacts facts) {
    BlockRect r = s.base();
    boolean along = s.axis() == Axis.X;
    if (from == null)
      // The main street runs north, or east in cities from before it did.
      return new StreetPlan(
          s, null, r, along ? Facing.WEST : Facing.SOUTH, facts, new ArrayList<>());
    // Streets start in the middle of their parent, so the entrance is at its edge.
    BlockRect at = from.base();
    boolean later =
        along
            ? r.minX() + r.maxX() > at.minX() + at.maxX()
            : r.minZ() + r.maxZ() > at.minZ() + at.maxZ();
    BlockRect road =
        along
            ? later
                ? new BlockRect(at.maxX(), r.minZ(), r.maxX(), r.maxZ())
                : new BlockRect(r.minX(), r.minZ(), at.minX(), r.maxZ())
            : later
                ? new BlockRect(r.minX(), at.maxZ(), r.maxX(), r.maxZ())
                : new BlockRect(r.minX(), r.minZ(), r.maxX(), at.minZ());
    Facing entrance =
        along ? later ? Facing.WEST : Facing.EAST : later ? Facing.NORTH : Facing.SOUTH;
    return new StreetPlan(s, from, road, entrance, facts, new ArrayList<>());
  }

  /** The part of this street right in front of one that leaves it, as deep as that one is wide. */
  public BlockRect before(StreetPlan side) {
    BlockRect own = street.base();
    BlockRect to = side.road;
    return side.street.axis() == Axis.X
        ? new BlockRect(own.minX(), to.minZ(), own.maxX(), to.maxZ())
        : new BlockRect(to.minX(), own.minZ(), to.maxX(), own.maxZ());
  }
}
