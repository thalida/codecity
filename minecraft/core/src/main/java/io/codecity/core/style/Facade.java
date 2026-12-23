package io.codecity.core.style;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.settings.FacadeSettings;
import io.codecity.core.settings.SettingsLoader;

/**
 * Where a building's windows, lights and grime go. The rules are building.frag.glsl's, but the
 * scatter is the mod's own, so single windows don't match the web app's.
 */
public final class Facade {
  private static final FacadeSettings SETTINGS = SettingsLoader.facadeDefaults();
  private static final int MISSING = 1;
  private static final int LIT = 2;
  private static final int GRIME = 3;
  private static final double AMBER_FROM = 0.5;

  private final CityBuilding building;
  private final BuildingLook look;
  private final long seed;

  public Facade(CityBuilding building, BuildingLook look) {
    this.building = building;
    this.look = look;
    this.seed = Dice.seed(building.path());
  }

  /** How many windows fit across a side. */
  public int columns(Facing side) {
    int units = width(building, side) * BlockGrid.UNITS_PER_BLOCK;
    return Math.clamp((int) (units / SETTINGS.widthPerColumn()), 1, SETTINGS.maxColumns());
  }

  static int width(CityBuilding b, Facing side) {
    return side == Facing.NORTH || side == Facing.SOUTH
        ? b.base().maxX() - b.base().minX()
        : b.base().maxZ() - b.base().minZ();
  }

  public Pane pane(Facing side, int column, int floor) {
    if (floor == 0 && side == building.door()) return Pane.NONE;
    double missing = SETTINGS.missing() + look.modifiedAge() * SETTINGS.missingWhenOld();
    if (Dice.roll(seed, MISSING, side.ordinal(), column, floor) < missing) return Pane.MISSING;
    double lit = StrictMath.pow(1 - look.modifiedAge(), SETTINGS.litExponent());
    if (Dice.roll(seed, LIT, side.ordinal(), column, floor) < 1 - lit) return Pane.UNLIT;
    return look.createdAge() >= AMBER_FROM ? Pane.LIT_AMBER : Pane.LIT;
  }

  /** How far a streak runs down from the roof, as a share of the height. 0 for a clean band. */
  public double grime(Facing side, int along) {
    double coverage =
        SETTINGS.grimeNew() + look.createdAge() * (SETTINGS.grimeOld() - SETTINGS.grimeNew());
    double roll = Dice.roll(seed, GRIME, side.ordinal(), along);
    if (roll < 1 - coverage) return 0;
    return 0.15 + 0.6 * Dice.roll(seed, GRIME, side.ordinal(), along, 1);
  }
}
