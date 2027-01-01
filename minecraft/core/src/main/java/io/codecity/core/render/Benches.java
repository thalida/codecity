package io.codecity.core.render;

import io.codecity.core.layout.Facing;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Function;
import java.util.function.IntBinaryOperator;

/**
 * Where to sit down and look at something: beside water, at the island's edge, and up on a hill
 * facing the city. Always on level open land, with nothing in the way of the view.
 */
public final class Benches {
  /**
   * @param many how many there are for every 100 by 100 blocks of open land
   * @param apart how many blocks there are between any two
   */
  public record Look(double many, double apart) {
    public static final Look NONE = new Look(0, 0);
  }

  /** The middle of a seat, right over the ground, and which way someone on it looks. */
  public record Bench(int x, int y, int z, Facing facing, View view) {
    /** The ground its seat is on. */
    public BlockRect seat() {
      boolean along = ahead(facing)[0] == 0;
      int right = along ? SIDE : 0;
      int down = along ? 0 : SIDE;
      return new BlockRect(x - right, z - down, x + right + 1, z + down + 1);
    }
  }

  /** What there is to look at. */
  public enum View {
    WATER,
    EDGE,
    CITY
  }

  /** How many blocks of open land there are to one, where there is as much as asked for. */
  private static final double LAND = 10_000;
  /** How many spots are looked at for each before there is taken to be no good view left. */
  private static final int TRIES = 400;
  /** How far a bench reaches from its middle to each side, behind it, and with room for feet. */
  private static final int SIDE = 2;
  private static final int BEHIND = 1;
  private static final int BEFORE = 1;
  /** How far it is from a bench to what it looks at. */
  private static final int NEAR = 2;
  private static final int FAR = 6;
  /** How many blocks of the view have to be open, and how much higher the land in it may get. */
  private static final int OPEN = 12;
  private static final int EYES = 1;
  /** How far over the streets a hill is worth sitting on. */
  private static final int HIGH = 3;
  /** From how many blocks away the city still fills the view. */
  private static final int CLOSE = 60;

  private final Look look;
  private final Island island;
  private final Waters waters;
  private final Room built;
  private final Room forest;
  private final IntBinaryOperator ground;
  private final List<Bench> all = new ArrayList<>();

  /**
   * @param island what they stand on, or null for land that never ends, which has none
   * @param built how far everything built is
   * @param forest how far the nearest tree's leaves are
   * @param ground how high the land is anywhere, water and all
   */
  Benches(
      Look look, Island island, Waters waters, Room built, Room forest, IntBinaryOperator ground,
      long seed) {
    this.look = look;
    this.island = island;
    this.waters = waters;
    this.built = built;
    this.forest = forest;
    this.ground = ground;
    if (island == null) return;
    SplittableRandom random = new SplittableRandom(seed);
    Island.Open land = island.open(SIDE);
    int many = (int) Math.round(look.many * land.area() / LAND);
    // Few spots at random are by water, so lakes get theirs first. The rest go to any good view.
    List<BlockRect> lakes = waters.still();
    for (int i = 0; i < many && !lakes.isEmpty(); i++)
      if (!add(random, facing -> beside(lakes, facing, random))) break;
    for (int i = all.size(); i < many; i++) add(random, facing -> land.any(random));
  }

  List<Bench> all() {
    return all;
  }

  /** Looks at one spot after another until a bench can stand there. */
  private boolean add(SplittableRandom random, Function<Facing, int[]> spot) {
    for (int n = 0; n < TRIES; n++) {
      Facing facing = Facing.values()[random.nextInt(Facing.values().length)];
      int[] at = spot.apply(facing);
      Bench found = look(at[0], at[1], facing);
      if (found != null) return all.add(found);
    }
    return false;
  }

  /** A few blocks back from some water, for someone who looks at it. */
  private static int[] beside(List<BlockRect> lakes, Facing facing, SplittableRandom random) {
    BlockRect of = lakes.get(random.nextInt(lakes.size()));
    int back = random.nextInt(NEAR, FAR + 1);
    return new int[] {of.minX() - back * ahead(facing)[0], of.minZ() - back * ahead(facing)[1]};
  }

  /** A bench here, or null if that is no good spot for one. */
  private Bench look(int x, int z, Facing facing) {
    int[] ahead = ahead(facing);
    if (!dry(x, z)) return null;
    View view = view(x, z, ahead);
    if (view == null) return null;
    if (all.stream().anyMatch(b -> Math.hypot(b.x - x, b.z - z) < look.apart)) return null;
    if (!fits(x, z, ahead)) return null;
    int y = ground.applyAsInt(x, z);
    if (view == View.CITY && y < HIGH) return null;
    return open(x, y, z, ahead) ? new Bench(x, y + 1, z, facing, view) : null;
  }

  /** What someone here would look at, or null if it's nothing worth sitting down for. */
  private View view(int x, int z, int[] ahead) {
    for (int n = NEAR; n <= FAR; n++) {
      int atX = x + n * ahead[0];
      int atZ = z + n * ahead[1];
      if (!island.has(atX, atZ)) return View.EDGE;
      if (waters.at(atX, atZ) != null) return View.WATER;
    }
    return towardCity(x, z, ahead) ? View.CITY : null;
  }

  private boolean dry(int x, int z) {
    return island.has(x, z) && waters.at(x, z) == null;
  }

  /** Whether it can stand here: on level dry land, out from under the trees. */
  private boolean fits(int x, int z, int[] ahead) {
    if (!dry(x, z) || built.at(x, z) <= SIDE || forest.at(x, z) <= SIDE) return false;
    int y = ground.applyAsInt(x, z);
    for (int along = -BEHIND; along <= BEFORE; along++)
      for (int side = -SIDE; side <= SIDE; side++) {
        int atX = x + along * ahead[0] - side * ahead[1];
        int atZ = z + along * ahead[1] + side * ahead[0];
        if (!dry(atX, atZ) || built.at(atX, atZ) <= 0 || forest.at(atX, atZ) <= 0) return false;
        if (ground.applyAsInt(atX, atZ) != y) return false;
      }
    return true;
  }

  private boolean open(int x, int y, int z, int[] ahead) {
    for (int n = 1; n <= OPEN; n++) {
      int atX = x + n * ahead[0];
      int atZ = z + n * ahead[1];
      if (!island.has(atX, atZ)) return true;
      if (built.at(atX, atZ) <= 0 || forest.at(atX, atZ) <= 0) return false;
      if (ground.applyAsInt(atX, atZ) > y + EYES) return false;
    }
    return true;
  }

  private boolean towardCity(int x, int z, int[] ahead) {
    double away = built.at(x, z);
    return away <= CLOSE
        && built.at(x + OPEN * ahead[0], z + OPEN * ahead[1]) < away - OPEN / 2.0;
  }

  private static int[] ahead(Facing facing) {
    return switch (facing) {
      case NORTH -> new int[] {0, -1};
      case SOUTH -> new int[] {0, 1};
      case EAST -> new int[] {1, 0};
      case WEST -> new int[] {-1, 0};
    };
  }
}
