package io.codecity.core.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.layout.Occupancy.Entry;
import io.codecity.core.layout.Occupancy.Kind;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OccupancyTest {
  private static Entry box(double x, double y, double w, double d) {
    return new Entry(x - w / 2, y - d / 2, x + w / 2, y + d / 2, Kind.BUILDING, false, false);
  }

  private static List<Entry> hits(Occupancy o, double x1, double y1, double x2, double y2) {
    List<Entry> out = new ArrayList<>();
    o.query(x1, y1, x2, y2, out::add);
    return out;
  }

  @Test
  void aSingleRectIsFoundInItsOwnBox() {
    Occupancy o = new Occupancy();
    Entry r = box(10, 10, 4, 4);
    o.insert(r);
    assertEquals(List.of(r), hits(o, 0, 0, 20, 20));
  }

  @Test
  void aDisjointRegionIsEmpty() {
    Occupancy o = new Occupancy();
    assertEquals(List.of(), hits(o, 0, 0, 1, 1));
    o.insert(box(10, 10, 4, 4));
    assertEquals(List.of(), hits(o, 100, 100, 110, 110));
  }

  @Test
  void returnsOnlyTheOverlappingOnes() {
    Occupancy o = new Occupancy();
    Entry a = box(10, 10, 4, 4);
    o.insert(a);
    o.insert(box(50, 50, 4, 4));
    o.insert(box(10, 50, 4, 4));
    assertEquals(List.of(a), hits(o, 0, 0, 20, 20));
  }

  @Test
  void touchingIsNotAHit() {
    Occupancy o = new Occupancy();
    o.insert(box(0, 0, 10, 10));
    assertEquals(0, hits(o, 5, -5, 15, 5).size());
    assertEquals(1, hits(o, 5 - 1e-6, -5, 15, 5).size());
  }

  @Test
  void queryMatchesBruteForce() {
    Random rng = new Random(7);
    Occupancy o = new Occupancy();
    List<Entry> all = new ArrayList<>();
    // One endless strip, like the one that keeps children off their parent street.
    all.add(new Entry(-1e9, -16, 1e9, 16, Kind.STREET, true, false));
    while (all.size() < 2_000) {
      all.add(box(
          rng.nextInt(4_000) - 2_000, rng.nextInt(4_000) - 2_000,
          1 + rng.nextInt(120), 1 + rng.nextInt(120)));
    }
    all.forEach(o::insert);
    double inf = Double.POSITIVE_INFINITY;
    for (int q = 0; q < 500; q++) {
      double x1 = rng.nextInt(4_400) - 2_200;
      double y1 = rng.nextInt(4_400) - 2_200;
      double x2 = q % 3 == 0 ? inf : x1 + rng.nextInt(600);
      double y2 = q % 5 == 0 ? inf : y1 + rng.nextInt(600);
      Set<Entry> expected = new HashSet<>();
      int count = 0;
      for (Entry e : all) {
        if (e.minX() < x2 - 1e-9 && e.maxX() > x1 + 1e-9
            && e.minY() < y2 - 1e-9 && e.maxY() > y1 + 1e-9) {
          expected.add(e);
          count++;
        }
      }
      List<Entry> found = hits(o, x1, y1, x2, y2);
      assertEquals(expected, new HashSet<>(found));
      assertEquals(count, found.size());
    }
  }
}
