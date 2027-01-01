package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.City;
import io.codecity.core.city.CityFactoryTest;
import io.codecity.core.city.CityStreet;
import io.codecity.core.render.BlockRect;
import io.codecity.core.scan.Commit;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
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
  private static Manifest repo(int commits, int busiest, List<String> folders) {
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
                folders.get(random.nextInt(folders.size())), List.of("Ada"), "Fix it"));
    }
    RangeStat one = new RangeStat(1, 1);
    return new Manifest(null, one, one, NOW.toString(), all, List.of());
  }

  /** Every folder of a city, and one that is gone from it. */
  private static List<String> folders(City c) {
    return Stream.concat(c.streets().stream().map(CityStreet::path), Stream.of("", "gone/away"))
        .toList();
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
    return Tree.reach(t.height(), t.width(), LOOK.form(t));
  }

  @ParameterizedTest
  @CsvSource({"one-file, 1, 1", "one-file, 700, 90", "edge-files, 40, 3", "weighted-200, 1400, 95"})
  void everyCommitHasATreeWithRoomAroundIt(String name, int commits, int busiest) {
    City city = CityFactoryTest.city(name);
    Manifest m = repo(commits, busiest, folders(city));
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
        boolean one = isGone(a) == isGone(b) && home(city, a).equals(home(city, b));
        double room = (reach(a) + reach(b)) * (one ? LOOK.together() : LOOK.apart());
        assertTrue(apart(a, b) >= room - 1e-3, "too close");
      }
  }

  private static boolean isGone(CityTree t) {
    return t.commit().folder().startsWith("gone");
  }

  private static BlockRect main(City c) {
    return c.streets().stream().filter(CityStreet::root).findAny().orElseThrow().base();
  }

  private static BlockRect home(City c, CityTree t) {
    return c.streets().stream()
        .filter(s -> s.path().equals(t.commit().folder()))
        .map(CityStreet::base)
        .findAny()
        .orElseGet(() -> main(c));
  }

  private static double away(City c, CityTree t) {
    return home(c, t).distance(t.x(), t.z());
  }

  private static double mean(City c, List<CityTree> trees) {
    return trees.stream().mapToDouble(t -> away(c, t)).average().orElseThrow();
  }

  /** Trees of one folder alone, so no other grove is in the way. */
  @Test
  void theNewestStandClosestToTheirFolder() {
    City city = CityFactoryTest.city("weighted-200");
    String folder = city.streets().getLast().path();
    List<CityTree> trees = Forest.plant(city, repo(600, 6, List.of(folder)), LOOK);
    double old = mean(city, trees.subList(0, 200));
    double middle = mean(city, trees.subList(200, 400));
    double fresh = mean(city, trees.subList(400, 600));
    assertTrue(fresh < middle && middle < old, fresh + ", " + middle + ", " + old);
  }

  /** Commits about no folder follow the main street, from the newest at its start to its end. */
  @Test
  void treesWithoutAFolderLineTheWholeMainStreet() {
    City city = CityFactoryTest.city("weighted-200");
    List<CityTree> trees = Forest.plant(city, repo(90, 6, List.of("")), LOOK).reversed();
    BlockRect main = main(city);
    double whole = Math.hypot(main.maxX() - main.minX(), main.maxZ() - main.minZ());
    double[] far =
        trees.stream().mapToDouble(t -> city.plaza().distance(t.x(), t.z())).toArray();
    double before = -1;
    for (int part = 0; part < 3; part++) {
      double mean = Arrays.stream(far, 30 * part, 30 * (part + 1)).average().orElseThrow();
      assertTrue(mean > before + whole / 6, mean + " after " + before + " of " + whole);
      before = mean;
    }
  }

  @Test
  void treesStandNearerToTheirOwnFolderThanToOthers() {
    City city = CityFactoryTest.city("weighted-200");
    List<CityTree> trees =
        Forest.plant(city, repo(400, 6, folders(city)), LOOK).stream().filter(t -> !isGone(t)).toList();
    double own = mean(city, trees);
    double any =
        trees.stream()
            .mapToDouble(
                t ->
                    city.streets().stream()
                        .mapToDouble(s -> s.base().distance(t.x(), t.z()))
                        .average()
                        .orElseThrow())
            .average()
            .orElseThrow();
    assertTrue(own < any / 2, own + " against " + any);
  }

  /** Work in a folder that is gone belongs to the one it was in. */
  @Test
  void aFolderThatIsGoneLeavesItsTreesToItsParent() {
    City city = CityFactoryTest.city("weighted-200");
    String folder = city.streets().getLast().path();
    List<CityTree> there = Forest.plant(city, repo(50, 3, List.of(folder)), LOOK);
    List<CityTree> gone = Forest.plant(city, repo(50, 3, List.of(folder + "/gone/away")), LOOK);
    for (int i = 0; i < there.size(); i++) {
      assertEquals(there.get(i).x(), gone.get(i).x());
      assertEquals(there.get(i).z(), gone.get(i).z());
    }
  }

  /** They used to crowd the main street, as if they were about the whole repo. */
  @Test
  void commitsOfFoldersThatAreGoneStandAllAroundTheCity() {
    City city = CityFactoryTest.city("weighted-200");
    List<CityTree> trees =
        Forest.plant(city, repo(300, 6, List.of("old app/src", "old app", "posts")), LOOK);
    BlockRect b = city.bounds();
    double x = (b.minX() + b.maxX()) / 2.0;
    double z = (b.minZ() + b.maxZ()) / 2.0;
    int[] sides = new int[4];
    for (CityTree t : trees) {
      boolean flat = Math.abs(t.x() - x) * (b.maxZ() - z) > Math.abs(t.z() - z) * (b.maxX() - x);
      sides[flat ? t.x() > x ? 0 : 1 : t.z() > z ? 2 : 3]++;
    }
    for (int side : sides) assertTrue(side > trees.size() / 12, Arrays.toString(sides));
  }

  @Test
  void treesBesideEachOtherGrowInDifferentWays() {
    City city = CityFactoryTest.city("weighted-200");
    List<CityTree> trees = Forest.plant(city, repo(400, 6, folders(city)), LOOK);
    int alike = 0;
    for (CityTree t : trees) {
      CityTree closest =
          trees.stream()
              .filter(o -> o != t)
              .min(Comparator.comparingDouble(o -> apart(o, t)))
              .orElseThrow();
      if (closest.habit() == t.habit()) alike++;
    }
    assertTrue(alike < trees.size() / 7, alike + " of " + trees.size());
    assertEquals(LOOK.habits().size(), trees.stream().map(CityTree::habit).distinct().count());
  }

  @Test
  void oldCommitsAreTallAndBigOnesWide() {
    Manifest m = repo(200, 4, List.of(""));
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
    City city = CityFactoryTest.city("weighted-2000");
    Manifest m = repo(100_000, 60, folders(city));
    long start = System.nanoTime();
    assertEquals(100_000, Forest.plant(city, m, LOOK).size());
    long seconds = (System.nanoTime() - start) / 1_000_000_000;
    System.out.println("100000 trees in " + seconds + " s");
    assertTrue(seconds < 60, seconds + " s");
  }

  @Test
  void aRepoWithoutCommitsHasNoTrees() {
    RangeStat one = new RangeStat(1, 1);
    Manifest none = new Manifest(null, one, one, null, Collections.emptyList(), List.of());
    assertTrue(Forest.plant(CityFactoryTest.city("one-file"), none, LOOK).isEmpty());
  }
}
