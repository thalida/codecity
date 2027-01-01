package io.codecity.core.tree;

import io.codecity.core.city.City;
import io.codecity.core.city.CityStreet;
import io.codecity.core.layout.Axis;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Room;
import io.codecity.core.scan.Commit;
import io.codecity.core.scan.Manifest;
import io.codecity.core.settings.TreeLook;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * Finds a place for every commit of a repo near the street of the folder it was mostly about, the
 * newest right by it and older ones farther out. Those about no folder line the main street, the
 * newest where it starts. Those about folders that are gone are the old forest around the city.
 */
public final class Forest {
  /** How finely places are looked for, in blocks. */
  private static final int STEP = 2;
  /** A bigger forest is looked at more roughly, or it would take minutes and all of the memory. */
  private static final double MOST_SQUARES = 4e6;
  /** How much of the ground round shapes of every size can cover before one no longer fits. */
  private static final double FILLED = 0.5;
  /** How many squares are looked at together, along each side. */
  private static final int PATCH = 16;

  /** How many trees after each other near one place all grow another way. */
  private static final int UNLIKE = 2;

  /** How long a part of the main street some of its trees share. */
  private static final int PART = PATCH * STEP;

  /**
   * What trees want to be close to.
   *
   * @param grove the trees that stand together, which can have more than one home
   */
  private record Home(int grove, BlockRect at) {}

  /** A tree that has no place yet. */
  private record Seedling(
      Commit commit, Home home, int habit, double when, double grown, double height, double width,
      double reach) {}

  /** Newest first. */
  private final List<Seedling> all;
  private final TreeLook look;
  private final Room room;
  /** How far each square is from a street, where people walk. */
  private final float[] street;
  /** How much closer to a street a tree would rather be. In a deep forest most can't be close. */
  private final double hug;
  private final double most;
  /** How far each square is from the leaves of any tree, with the room there is in a grove. */
  private final float[] near;
  /** How far it is from those of the closest grove, with the room between groves, and which. */
  private final float[] closest;
  private final int[] whose;
  /** The same for the closest of all the other groves. */
  private final float[] next;
  /** For each patch the biggest reach that may still fit in it, or 0 for none. */
  private final double[] fits;
  private final int across;
  private final Map<Home, Search> searches = new HashMap<>();

  private Forest(City city, List<Seedling> all, TreeLook look, double extra) {
    this.all = all;
    this.look = look;
    most = all.stream().mapToDouble(Seedling::reach).max().orElseThrow();
    BlockRect b = city.bounds();
    double needed = 0;
    for (Seedling s : all) needed += Math.PI * Math.pow(s.reach * Math.max(1, look.apart()), 2);
    needed *= extra / FILLED;
    double sides = (b.maxX() - b.minX()) + (b.maxZ() - b.minZ());
    double clear = look.clear() * Math.max(b.maxX() - b.minX(), b.maxZ() - b.minZ());
    // How wide a band around the city has that much ground.
    double band = (Math.sqrt(sides * sides + 4 * needed) - sides) / 4;
    hug = look.hug() / Math.max(1, band / (2 * most));
    int around = (int) Math.ceil(clear + 2 * most * Math.max(1, look.apart()) + band);
    BlockRect area = b.grow(around);
    double squares =
        (double) (area.maxX() - area.minX()) * (area.maxZ() - area.minZ()) / (STEP * STEP);
    int step = STEP * (int) Math.ceil(Math.sqrt(Math.max(1, squares / MOST_SQUARES)));
    List<BlockRect> walked = new ArrayList<>(List.of(city.plaza()));
    city.streets().forEach(s -> walked.add(s.base()));
    List<BlockRect> built = new ArrayList<>(walked);
    city.buildings().forEach(h -> built.add(h.base()));
    room = new Room(area, built, step);
    street = new Room(area, walked, step).free;
    int many = room.free.length;
    for (int n = 0; n < many; n++) room.free[n] -= (float) clear;
    near = new float[many];
    closest = new float[many];
    next = new float[many];
    whose = new int[many];
    Arrays.fill(near, Float.MAX_VALUE);
    Arrays.fill(closest, Float.MAX_VALUE);
    Arrays.fill(next, Float.MAX_VALUE);
    across = (room.wide + PATCH - 1) / PATCH;
    fits = new double[across * ((room.deep + PATCH - 1) / PATCH)];
    // Trees keep off the edge of the ground, or their leaves would hang over it.
    for (int n = 0; n < many; n++) {
      int x = n % room.wide * room.step;
      int z = n / room.wide * room.step;
      double edge =
          Math.min(Math.min(x, z), Math.min(room.wide * room.step - x, room.deep * room.step - z));
      room.free[n] = (float) Math.min(room.free[n], edge);
      fits[patch(n)] = Math.max(fits[patch(n)], room.free[n] - 1);
    }
  }

  /** Where every commit's tree stands. The same repo always gets the same forest. */
  public static List<CityTree> plant(City city, Manifest m, TreeLook look) {
    if (!look.shown()) return List.of();
    List<Seedling> all = seedlings(city, m, look);
    if (all.isEmpty()) return List.of();
    // Every commit has a tree, so where they don't fit the forest reaches out farther.
    for (double extra = 1; ; extra *= 1.5) {
      List<CityTree> planted = new Forest(city, all, look, extra).plant();
      if (planted != null) return planted;
    }
  }

  private static List<Seedling> seedlings(City city, Manifest m, TreeLook look) {
    record Dated(Commit commit, LocalDate day) {}
    List<Dated> dated =
        m.commits().stream()
            .map(c -> new Dated(c, day(c.date())))
            .filter(d -> d.day != null)
            .sorted(
                Comparator.comparing(Dated::day).thenComparing(d -> d.commit.date()).reversed())
            .toList();
    if (dated.isEmpty()) return List.of();
    LocalDate now = Objects.requireNonNullElse(day(m.scannedAt()), dated.getFirst().day);
    var files = dated.stream().mapToInt(d -> d.commit.files()).summaryStatistics();
    double low = Math.log1p(files.getMin());
    double high = Math.log1p(files.getMax());
    Map<String, BlockRect> streets = new HashMap<>();
    city.streets().forEach(s -> streets.put(s.path(), s.base()));
    Map<BlockRect, Home> homes = new HashMap<>();
    List<BlockRect> main = mainStreet(city);
    long lining = dated.stream().filter(d -> d.commit.folder().isEmpty()).count();
    long lined = 0;
    OldForest gone =
        new OldForest(
            city,
            dated.stream()
                .map(d -> d.commit.folder())
                .filter(f -> !f.isEmpty() && street(f, streets) == null)
                .toList(),
            look.oldGrove(), PART);
    Map<Home, List<Integer>> beside = new HashMap<>();
    List<Seedling> out = new ArrayList<>(dated.size());
    for (Dated d : dated) {
      double grown = look.grown(Math.max(0, now.toEpochDay() - d.day.toEpochDay()));
      double share = high > low ? (Math.log1p(d.commit.files()) - low) / (high - low) : 0.5;
      double height = look.height(grown);
      double width = look.width(grown, share);
      String folder = d.commit.folder();
      BlockRect street = street(folder, streets);
      Home home;
      if (folder.isEmpty()) home = new Home(0, main.get((int) (lined++ * main.size() / lining)));
      else if (street == null) home = new Home(-1 - gone.which(folder), gone.next(folder));
      else home = homes.computeIfAbsent(street, at -> new Home(homes.size() + 1, at));
      long seed = CityTree.seed(d.commit);
      List<Integer> last = beside.computeIfAbsent(home, h -> new ArrayList<>());
      int habit = TreeHabit.pick(look.habits(), seed, last);
      last.add(habit);
      if (last.size() > UNLIKE) last.removeFirst();
      double reach = Tree.reach(height, width, look.form(grown, when(d.day), habit, seed));
      out.add(new Seedling(d.commit, home, habit, when(d.day), grown, height, width, reach));
    }
    return out;
  }

  /** The main street in short parts, from where the city starts to its far end. */
  private static List<BlockRect> mainStreet(City city) {
    CityStreet street =
        city.streets().stream().filter(CityStreet::root).findFirst().orElse(null);
    if (street == null) return List.of(city.plaza());
    BlockRect r = street.base();
    boolean along = street.axis() == Axis.X;
    int from = along ? r.minX() : r.minZ();
    int till = along ? r.maxX() : r.maxZ();
    int many = Math.ceilDiv(till - from, PART);
    List<BlockRect> parts = new ArrayList<>(many);
    for (int i = 0; i < many; i++) {
      int a = from + (till - from) * i / many;
      int b = from + (till - from) * (i + 1) / many;
      parts.add(
          along
              ? new BlockRect(a, r.minZ(), b, r.maxZ())
              : new BlockRect(r.minX(), a, r.maxX(), b));
    }
    BlockRect start = city.plaza();
    int x = (start.minX() + start.maxX()) / 2;
    int z = (start.minZ() + start.maxZ()) / 2;
    boolean starts = parts.getFirst().distance(x, z) <= parts.getLast().distance(x, z);
    return starts ? parts : parts.reversed();
  }

  /** A folder's street, or that of the closest one around it that has any, or null. */
  private static BlockRect street(String folder, Map<String, BlockRect> streets) {
    for (String at = folder; !at.isEmpty(); at = at.substring(0, Math.max(0, at.lastIndexOf('/'))))
      if (streets.containsKey(at)) return streets.get(at);
    return null;
  }

  private static LocalDate day(String date) {
    if (date == null || date.length() < 10) return null;
    try {
      return LocalDate.parse(date.substring(0, 10));
    } catch (DateTimeException e) {
      return null;
    }
  }

  /** From 0, the first of January, to 12, the end of December. */
  private static double when(LocalDate day) {
    return day.getMonthValue() - 1 + (day.getDayOfMonth() - 1.0) / day.lengthOfMonth();
  }

  private int patch(int n) {
    return n / room.wide / PATCH * across + n % room.wide / PATCH;
  }

  /** @return null if one had nowhere to go */
  private List<CityTree> plant() {
    // The smallest reach among the trees still to come. Patches without room for it are done.
    double[] least = new double[all.size() + 1];
    least[all.size()] = Double.MAX_VALUE;
    for (int i = all.size() - 1; i >= 0; i--) least[i] = Math.min(all.get(i).reach, least[i + 1]);
    List<CityTree> out = new ArrayList<>(all.size());
    for (int i = 0; i < all.size(); i++) {
      Seedling s = all.get(i);
      int at = searches.computeIfAbsent(s.home, Search::new).place(s, least[i]);
      if (at < 0) return null;
      keep(at, s);
      out.add(
          new CityTree(room.x(at), room.z(at), s.height, s.width, s.grown, s.when, s.habit, s.commit));
    }
    return out.reversed();
  }

  /** Looks for places from one home outwards. */
  private final class Search {
    private final Home home;
    /** The patches that still had room, closest first, and how far away each is. */
    private int[] patches;
    private double[] away;
    private int left;

    Search(Home home) {
      this.home = home;
      double[] to = new double[fits.length];
      for (int p = 0; p < to.length; p++) to[p] = away(p);
      // The distance goes in the high half of each number, so sorting those sorts the patches.
      patches =
          IntStream.range(0, fits.length)
              .filter(p -> fits[p] > 0)
              .mapToLong(p -> (long) Float.floatToIntBits((float) to[p]) << 32 | p)
              .sorted()
              .mapToInt(l -> (int) l)
              .toArray();
      away = Arrays.stream(patches).mapToDouble(p -> to[p]).toArray();
      left = patches.length;
    }

    /** From the home to the closest corner or side of a patch. */
    private double away(int p) {
      int x = room.x(p % across * PATCH);
      int z = room.z(p / across * PATCH * room.wide);
      int size = (PATCH - 1) * room.step;
      BlockRect at = home.at;
      double dx = Math.max(0, Math.max(at.minX() - x - size, x - at.maxX()));
      double dz = Math.max(0, Math.max(at.minZ() - z - size, z - at.maxZ()));
      return Math.hypot(dx, dz);
    }

    int place(Seedling s, double least) {
      double cheapest = Double.MAX_VALUE;
      int best = -1;
      int kept = 0;
      int i = 0;
      for (; i < left && away[i] < cheapest; i++) {
        int p = patches[i];
        if (fits[p] < least) continue;
        patches[kept] = p;
        away[kept++] = away[i];
        if (fits[p] < s.reach) continue;
        double fit = 0;
        int x0 = p % across * PATCH;
        int z0 = p / across * PATCH;
        for (int z = z0; z < Math.min(room.deep, z0 + PATCH); z++)
          for (int x = x0; x < Math.min(room.wide, x0 + PATCH); x++) {
            int n = z * room.wide + x;
            fit = Math.max(fit, atMost(n));
            if (!fits(s, n)) continue;
            double cost = home.at.distance(room.x(n), room.z(n)) + hug * (street[n] - s.reach);
            if (cost < cheapest) {
              cheapest = cost;
              best = n;
            }
          }
        fits[p] = fit;
      }
      if (kept < i) {
        System.arraycopy(patches, i, patches, kept, left - i);
        System.arraycopy(away, i, away, kept, left - i);
        left -= i - kept;
      }
      return best;
    }
  }

  /** The biggest reach any tree can have there. The closest grove can't be every tree's own. */
  private double atMost(int n) {
    return Math.min(
        room.free[n] - 1, Math.min(near[n] / look.together(), next[n] / look.apart()));
  }

  private boolean fits(Seedling s, int n) {
    float others = whose[n] == s.home.grove ? next[n] : closest[n];
    return room.free[n] >= s.reach + 1
        && near[n] >= s.reach * look.together()
        && others >= s.reach * look.apart();
  }

  /** Marks how close to this tree others can come. */
  private void keep(int at, Seedling s) {
    double wide = (s.reach + most) * Math.max(look.apart(), look.together());
    int out = (int) Math.ceil(wide / room.step);
    int x = at % room.wide;
    int z = at / room.wide;
    for (int j = Math.max(0, z - out); j <= Math.min(room.deep - 1, z + out); j++)
      for (int i = Math.max(0, x - out); i <= Math.min(room.wide - 1, x + out); i++) {
        int n = j * room.wide + i;
        double away = Math.hypot(i - x, j - z) * room.step;
        near[n] = Math.min(near[n], (float) (away - s.reach * look.together()));
        float left = (float) (away - s.reach * look.apart());
        if (whose[n] == s.home.grove) closest[n] = Math.min(closest[n], left);
        else if (left < closest[n]) {
          next[n] = closest[n];
          closest[n] = left;
          whose[n] = s.home.grove;
        } else next[n] = Math.min(next[n], left);
      }
  }
}
