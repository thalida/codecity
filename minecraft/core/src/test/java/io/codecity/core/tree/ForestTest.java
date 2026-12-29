package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.City;
import io.codecity.core.city.CityFactoryTest;
import io.codecity.core.render.BlockRect;
import io.codecity.core.scan.Commit;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ForestTest {
  private static final TreeLook LOOK = SettingsLoader.trees();
  private static final LocalDate NOW = LocalDate.of(2026, 6, 1);

  /** Days of one commit up to busy ones, newest first as a scan has them. */
  private static Manifest repo(int commits, int busiest) {
    Random random = new Random(commits);
    List<Commit> all = new ArrayList<>();
    LocalDate day = NOW;
    while (all.size() < commits) {
      day = day.minusDays(1 + random.nextInt(5));
      int many = Math.min(commits - all.size(), 1 + random.nextInt(busiest));
      for (int i = 0; i < many; i++)
        all.add(
            new Commit(
                Long.toHexString(random.nextLong()), day.toString(), 1 + random.nextInt(40),
                List.of("Ada"), "Fix it"));
    }
    RangeStat one = new RangeStat(1, 1);
    return new Manifest(null, one, one, NOW.toString(), "sig", all, List.of());
  }

  private static List<BlockRect> built(City c) {
    return Stream.of(
            c.buildings().stream().map(b -> b.base()),
            c.streets().stream().map(s -> s.base()),
            Stream.of(c.plaza()))
        .flatMap(s -> s)
        .toList();
  }

  private static double apart(CityTree a, CityTree b) {
    return Math.hypot(a.x() - b.x(), a.z() - b.z());
  }

  private static double reach(CityTree t) {
    return Tree.reach(t.height(), t.width(), LOOK.form(t.grown(), t.when()));
  }

  @ParameterizedTest
  @CsvSource({"one-file, 1, 1", "one-file, 700, 90", "edge-files, 40, 3", "weighted-200, 1400, 95"})
  void everyCommitHasATreeWithRoomAroundIt(String name, int commits, int busiest) {
    City city = CityFactoryTest.city(name);
    Manifest m = repo(commits, busiest);
    List<CityTree> trees = Forest.plant(city, m, LOOK);
    assertEquals(commits, trees.size());
    assertEquals(trees, Forest.plant(city, m, LOOK));
    List<BlockRect> built = built(city);
    for (CityTree t : trees)
      for (BlockRect r : built)
        assertTrue(r.distance(t.x(), t.z()) >= reach(t) - 2, "leaves over something built");
    for (int i = 0; i < trees.size(); i++)
      for (int j = 0; j < i; j++) {
        CityTree a = trees.get(i);
        CityTree b = trees.get(j);
        boolean day = a.commit().date().equals(b.commit().date());
        double room = (reach(a) + reach(b)) * (day ? LOOK.together() : LOOK.apart());
        assertTrue(apart(a, b) >= room - 1e-3, "too close");
      }
  }

  private static double[] thirds(TreeLook look) {
    City city = CityFactoryTest.city("weighted-200");
    List<CityTree> trees = Forest.plant(city, repo(900, 6), look);
    double x = (city.plaza().minX() + city.plaza().maxX()) / 2.0;
    double z = (city.plaza().minZ() + city.plaza().maxZ()) / 2.0;
    double[] thirds = new double[3];
    for (int i = 0; i < trees.size(); i++)
      thirds[i * 3 / trees.size()] += Math.hypot(trees.get(i).x() - x, trees.get(i).z() - z);
    return thirds;
  }

  @Test
  void theOldestCanStandNearestToTheStart() {
    double[] thirds = thirds(order(1, LOOK.nearStart()));
    assertTrue(thirds[0] < thirds[1] && thirds[1] < thirds[2]);
  }

  /** The ones planted last still end up a bit farther, as the best places are gone by then. */
  @Test
  void otherwiseAllAgesAreMixed() {
    double[] sorted = thirds(order(1, 1));
    double[] mixed = thirds(order(0, 1));
    assertTrue(mixed[2] / mixed[0] < (1 + sorted[2] / sorted[0]) / 2);
  }

  private static TreeLook order(double byAge, double nearStart) {
    return new TreeLook(
        LOOK.shown(), LOOK.low(), LOOK.high(), LOOK.halfLife(), LOOK.narrow(), LOOK.wide(),
        LOOK.youngWidth(), LOOK.clear(), LOOK.hug(), LOOK.apart(), LOOK.together(), LOOK.grove(),
        byAge, nearStart, LOOK.blend(), LOOK.woods(), LOOK.months(), LOOK.young(), LOOK.old(),
        LOOK.light(), LOOK.lightEvery(), LOOK.litters(), LOOK.litterAmount(),
        LOOK.litterReach());
  }

  @Test
  void oldCommitsAreTallAndBigOnesWide() {
    Manifest m = repo(200, 4);
    List<CityTree> trees = Forest.plant(CityFactoryTest.city("weighted-200"), m, LOOK);
    CityTree oldest = trees.getFirst();
    CityTree newest = trees.getLast();
    assertTrue(oldest.height() > 1.5 * newest.height());
    List<CityTree> day =
        trees.stream().sorted((a, b) -> a.commit().files() - b.commit().files()).toList();
    for (CityTree a : day)
      for (CityTree b : day)
        if (a.grown() == b.grown() && a.commit().files() > b.commit().files())
          assertTrue(a.width() > b.width());
  }

  @Test
  void theLeavesFollowTheYear() {
    assertEquals(LOOK.months().getFirst(), LOOK.leaves(0.1));
    assertEquals(LOOK.months().getLast(), LOOK.leaves(11.9));
  }

  /** The leaves are one kind, and near a new season only what lies on them and under them mixes. */
  @Test
  void onlySnowAndLitterMixNearANewSeason() {
    double spring = 2.01;
    double june = 5.5;
    assertTrue(LOOK.form(1, spring).snow() > 0, "No snow left on the first cherry trees");
    assertEquals(0.0, LOOK.form(1, june).snow());
    assertTrue(LOOK.form(1, 0.5).snow() > LOOK.form(1, spring).snow());
    assertNotEquals(LOOK.litter(spring, 0), LOOK.litter(spring, 1));
    assertEquals(LOOK.litter(june + 1, 0), LOOK.litter(june + 1, 1));
  }

  /** The most commits a scan can have. */
  @Test
  @Timeout(90)
  void theBiggestRepoDoesntTakeForever() {
    Manifest m = repo(100_000, 60);
    long start = System.nanoTime();
    assertEquals(100_000, Forest.plant(CityFactoryTest.city("weighted-2000"), m, LOOK).size());
    long seconds = (System.nanoTime() - start) / 1_000_000_000;
    System.out.println("100000 trees in " + seconds + " s");
    assertTrue(seconds < 60, seconds + " s");
  }

  @Test
  void aRepoWithoutCommitsHasNoTrees() {
    RangeStat one = new RangeStat(1, 1);
    Manifest none = new Manifest(null, one, one, null, "sig", Collections.emptyList(), List.of());
    assertTrue(Forest.plant(CityFactoryTest.city("one-file"), none, LOOK).isEmpty());
  }
}
