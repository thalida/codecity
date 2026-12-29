package io.codecity.core.tree;

import io.codecity.core.city.City;
import io.codecity.core.render.BlockRect;
import io.codecity.core.scan.Commit;
import io.codecity.core.scan.Manifest;
import io.codecity.core.settings.TreeLook;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

/**
 * Finds a place for every commit of a repo along its streets: the oldest nearest to where the city
 * starts, or all ages mixed, those of one day close together, and none on a street or a plot.
 */
public final class Forest {
  /** How finely places are looked for, in blocks. */
  private static final int STEP = 2;
  /** A bigger forest is looked at more roughly, or it would take minutes and all of the memory. */
  private static final double MOST_SQUARES = 4e6;
  /** How much of the ground round shapes of every size can cover before one no longer fits. */
  private static final double FILLED = 0.5;
  /** How far from its first tree a day goes on, before the rest of it stands somewhere else. */
  private static final double GROVES = 2;
  /** Turns counting into places far from the ones before, which still end up everywhere. */
  private static final double GOLDEN = (Math.sqrt(5) - 1) / 2;

  /** A tree that has no place yet. */
  private record Seedling(
      Commit commit, LocalDate day, double grown, double height, double width, double reach) {}

  private final List<Seedling> all;
  private final TreeLook look;
  private final Room room;
  private final double gemX;
  private final double gemZ;
  /** The smallest reach among the trees still to come, which are ever younger. */
  private double least;
  private final double most;
  /** How far each square is from a street, where people walk. */
  private final float[] street;
  /** How much closer to a street a tree would rather be. In a deep forest most can't be close. */
  private final double hug;
  /** How far each square is from the leaves of other days' trees, with room to spare. */
  private final float[] others;
  /** The same for the trees of the day that is being planted. */
  private final float[] today;
  /** Every square that may get a tree, nearest to the gem first, and how far that is. */
  private final int[] order;
  private final float[] far;
  /** Which of those are right along a street. */
  private final int[] edge;
  private final Skips skips;

  private Forest(City city, List<Seedling> all, TreeLook look, double extra) {
    this.all = all;
    this.look = look;
    least = all.stream().mapToDouble(Seedling::reach).min().orElseThrow();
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
    for (int n = 0; n < room.free.length; n++) room.free[n] -= (float) clear;
    gemX = (city.plaza().minX() + city.plaza().maxX()) / 2.0;
    gemZ = (city.plaza().minZ() + city.plaza().maxZ()) / 2.0;
    others = new float[room.free.length];
    today = new float[room.free.length];
    Arrays.fill(others, Float.MAX_VALUE);
    Arrays.fill(today, Float.MAX_VALUE);
    double[] away = new double[room.free.length];
    for (int n = 0; n < away.length; n++) away[n] = Math.hypot(room.x(n) - gemX, room.z(n) - gemZ);
    // The distance goes in the high half of each number, so sorting those sorts the squares.
    order =
        IntStream.range(0, away.length)
            .filter(n -> room.free[n] > least && room.free[n] <= most + band)
            .mapToLong(n -> (long) Float.floatToIntBits((float) away[n]) << 32 | n)
            .sorted()
            .mapToInt(l -> (int) l)
            .toArray();
    far = new float[order.length];
    for (int i = 0; i < far.length; i++) far[i] = (float) away[order[i]];
    int[] along =
        IntStream.range(0, order.length).filter(i -> street[order[i]] <= clear + 2 * most).toArray();
    edge = along.length > 0 ? along : IntStream.range(0, order.length).toArray();
    skips = new Skips(order.length);
  }

  /** Where every commit's tree stands. The same repo always gets the same forest. */
  public static List<CityTree> plant(City city, Manifest m, TreeLook look) {
    if (!look.shown()) return List.of();
    List<Seedling> all = seedlings(m, look);
    if (all.isEmpty()) return List.of();
    // Every commit has a tree, so where they don't fit the forest reaches out farther.
    for (double extra = 1; ; extra *= 1.5) {
      List<CityTree> planted = new Forest(city, all, look, extra).plant();
      if (planted != null) return planted;
    }
  }

  private static List<Seedling> seedlings(Manifest m, TreeLook look) {
    record Dated(Commit commit, LocalDate day) {}
    List<Dated> dated =
        m.commits().stream()
            .map(c -> new Dated(c, day(c.date())))
            .filter(d -> d.day != null)
            .sorted(Comparator.comparing(Dated::day).thenComparing(d -> d.commit.date()))
            .toList();
    if (dated.isEmpty()) return List.of();
    LocalDate now = Objects.requireNonNullElse(day(m.scannedAt()), dated.getLast().day);
    var files = dated.stream().mapToInt(d -> d.commit.files()).summaryStatistics();
    double low = Math.log1p(files.getMin());
    double high = Math.log1p(files.getMax());
    List<Seedling> out = new ArrayList<>(dated.size());
    for (Dated d : dated) {
      double grown = look.grown(Math.max(0, now.toEpochDay() - d.day.toEpochDay()));
      double share = high > low ? (Math.log1p(d.commit.files()) - low) / (high - low) : 0.5;
      double height = look.height(grown);
      double width = look.width(grown, share);
      double reach = Tree.reach(height, width, look.form(grown, when(d.day)));
      out.add(new Seedling(d.commit, d.day, grown, height, width, reach));
    }
    return out;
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

  /** @return null if one had nowhere to go */
  private List<CityTree> plant() {
    double ground = 0;
    for (Seedling s : all) ground += s.reach * s.reach;
    double[] smallest = new double[all.size()];
    for (int i = all.size() - 1; i >= 0; i--)
      smallest[i] =
          i + 1 < all.size() ? Math.min(all.get(i).reach, smallest[i + 1]) : all.get(i).reach;
    double covered = 0;
    int groves = 0;
    List<CityTree> out = new ArrayList<>(all.size());
    for (int from = 0, to; from < all.size(); from = to) {
      to = from;
      while (to < all.size()
          && to - from < look.grove()
          && all.get(to).day.equals(all.get(from).day)) to++;
      double mixed = Math.pow(++groves * GOLDEN % 1, look.nearStart());
      // Across the middle of all the leaves of the grove, if it stands on open ground.
      double grove = 0;
      for (Seedling s : all.subList(from, to)) grove += s.reach * s.reach;
      grove = Math.sqrt(grove / FILLED) * look.together();
      least = smallest[from];
      int first = -1;
      int ring = 0;
      List<int[]> placed = new ArrayList<>(to - from);
      for (int i = from; i < to; i++) {
        Seedling s = all.get(i);
        int at = -1;
        if (first >= 0) {
          int last = (int) Math.ceil((GROVES * grove + s.reach) / room.step);
          ring = open(first, ring, last);
          at = beside(s, first, ring, last);
        }
        if (at < 0) {
          at = first = start(s, mixed + (covered / ground - mixed) * look.byAge(), grove);
          ring = 0;
        }
        if (at < 0) return null;
        placed.add(new int[] {at, i});
        keep(today, at, s.reach, look.together(), false);
        covered += s.reach * s.reach;
        out.add(
            new CityTree(
                room.x(at), room.z(at), s.height, s.width, s.grown, when(s.day), s.commit));
      }
      for (int[] p : placed) {
        double reach = all.get(p[1]).reach;
        keep(others, p[0], reach, look.apart(), false);
        keep(today, p[0], reach, look.together(), true);
      }
    }
    return out;
  }

  /**
   * The first tree of a grove, close to a street.
   *
   * @param share how far from the gem, from 0 to 1, going by all the ground along streets
   * @param grove how much open ground there would best be, for the others with it
   */
  private int start(Seedling s, double share, double grove) {
    if (order.length == 0) return -1;
    int middle = edge[(int) Math.clamp(share * edge.length, 0, edge.length - 1)];
    double wanted = far[middle];
    double cheapest = Double.MAX_VALUE;
    int best = -1;
    for (int way = -1; way <= 1; way += 2)
      for (int i = skips.next(way < 0 ? middle : middle + 1, way);
          i >= 0 && i < order.length && Math.abs(far[i] - wanted) < cheapest;
          i = skips.next(i + way, way)) {
        int n = order[i];
        if (others[n] < least * look.apart() || room.free[n] < least + 1) {
          skips.drop(i);
          continue;
        }
        if (!fits(s, n)) continue;
        double cost =
            Math.abs(far[i] - wanted)
                + hug * (street[n] - s.reach)
                + Math.max(0, grove - others[n]);
        if (cost < cheapest) {
          cheapest = cost;
          best = n;
        }
      }
    return best;
  }

  private boolean fits(Seedling s, int n) {
    return room.free[n] >= s.reach + 1
        && others[n] >= s.reach * look.apart()
        && today[n] >= s.reach * look.together();
  }

  /** As close to the first tree of its grove as there is room, and close to a street. */
  private int beside(Seedling s, int first, int from, int to) {
    double[] cheapest = {Double.MAX_VALUE};
    int[] best = {-1};
    for (int ring = from; ring <= to && (double) ring * room.step < cheapest[0]; ring++)
      around(
          first, ring,
          n -> {
            if (!fits(s, n)) return true;
            double cost =
                Math.hypot(room.x(n) - room.x(first), room.z(n) - room.z(first))
                    + hug * (street[n] - s.reach);
            if (cost < cheapest[0]) {
              cheapest[0] = cost;
              best[0] = n;
            }
            return true;
          });
    return best[0];
  }

  /** The first ring around a day's first tree that isn't full, which only ever gets wider. */
  private int open(int first, int ring, int last) {
    int at = ring;
    while (at <= last
        && around(first, at, n -> today[n] < least * look.together() || others[n] < least * look.apart()
            || room.free[n] < least + 1)) at++;
    return at;
  }

  private interface Square {
    /** Whether to go on. */
    boolean at(int n);
  }

  /** Goes through the squares of the ring that are on the ground, and says if it got to the end. */
  private boolean around(int middle, int ring, Square use) {
    int x = middle % room.wide;
    int z = middle / room.wide;
    for (int j = Math.max(0, z - ring); j <= Math.min(room.deep - 1, z + ring); j++) {
      boolean whole = Math.abs(j - z) == ring;
      for (int i = x - ring; i <= x + ring; i += whole || ring == 0 ? 1 : 2 * ring)
        if (i >= 0 && i < room.wide && !use.at(j * room.wide + i)) return false;
    }
    return true;
  }

  /** Marks how close to this tree others can come, or takes the marks away again. */
  private void keep(float[] marks, int at, double reach, double space, boolean clear) {
    double wide = (reach + most) * space;
    int out = (int) Math.ceil(wide / room.step);
    int x = at % room.wide;
    int z = at / room.wide;
    for (int j = Math.max(0, z - out); j <= Math.min(room.deep - 1, z + out); j++)
      for (int i = Math.max(0, x - out); i <= Math.min(room.wide - 1, x + out); i++) {
        int n = j * room.wide + i;
        float left = (float) (Math.hypot(i - x, j - z) * room.step - reach * space);
        marks[n] = clear ? Float.MAX_VALUE : Math.min(marks[n], left);
      }
  }

  /** Goes past squares no tree can have any more without looking at each of them again. */
  private static final class Skips {
    private final int[] up;
    private final int[] down;

    Skips(int many) {
      up = IntStream.rangeClosed(0, many).toArray();
      down = IntStream.rangeClosed(0, many).toArray();
    }

    void drop(int i) {
      up[i] = i + 1;
      down[i + 1] = i;
    }

    /** The nearest one that is left, from here on in one direction. */
    int next(int i, int way) {
      if (way > 0) return i >= up.length ? i : find(up, i);
      return i < 0 ? i : find(down, i + 1) - 1;
    }

    private static int find(int[] to, int i) {
      int end = i;
      while (to[end] != end) end = to[end];
      while (to[i] != end) {
        int then = to[i];
        to[i] = end;
        i = then;
      }
      return end;
    }
  }
}
