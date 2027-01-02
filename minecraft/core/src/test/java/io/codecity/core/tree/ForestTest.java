package io.codecity.core.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.Fixtures;
import io.codecity.core.city.City;
import io.codecity.core.city.CityFactoryTest;
import io.codecity.core.city.CityStreet;
import io.codecity.core.facts.CommitFacts;
import io.codecity.core.render.BlockRect;
import io.codecity.core.scan.Commit;
import io.codecity.core.scan.Manifest;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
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

  /** The city of a repo with days of one commit up to busy ones, newest first as in a scan. */
  private static City city(String name, int commits, int busiest, List<String> folders) {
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
    Manifest m = Fixtures.manifest(name);
    return CityFactoryTest.city(
        new Manifest(m.tree(), m.lines(), m.bytes(), NOW.toString(), all, List.of()));
  }

  /** Every folder of a repo, and one that is gone from it. */
  private static List<String> folders(String name) {
    return Stream.concat(
            CityFactoryTest.city(name).streets().stream().map(CityStreet::path),
            Stream.of("", "gone/away"))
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
    City city = city(name, commits, busiest, folders(name));
    List<CityTree> trees = city.trees();
    assertEquals(commits, trees.size());
    assertEquals(trees, Forest.plant(city, LOOK));
    List<BlockRect> built = built(city);
    for (CityTree t : trees)
      for (BlockRect r : built)
        assertTrue(r.distance(t.x(), t.z()) >= reach(t) - 2, "leaves over something built");
    for (int i = 0; i < trees.size(); i++)
      for (int j = 0; j < i; j++) {
        CityTree a = trees.get(i);
        CityTree b = trees.get(j);
        boolean one = isGone(city, a) == isGone(city, b) && home(city, a).equals(home(city, b));
        double room = (reach(a) + reach(b)) * (one ? LOOK.together() : LOOK.apart());
        assertTrue(apart(a, b) >= room - 1e-3, "too close");
      }
  }

  private static CommitFacts commit(City c, CityTree t) {
    return c.facts().commits().get(t.commit());
  }

  private static boolean isGone(City c, CityTree t) {
    return commit(c, t).home() == null;
  }

  private static BlockRect main(City c) {
    return c.streets().stream().filter(s -> c.folder(s).isRepo()).findAny().orElseThrow().base();
  }

  private static BlockRect home(City c, CityTree t) {
    return c.streets().stream()
        .filter(s -> s.path().equals(commit(c, t).folder()))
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
    String folder = CityFactoryTest.city("weighted-200").streets().getLast().path();
    City city = city("weighted-200", 600, 6, List.of(folder));
    List<CityTree> trees = city.trees();
    double old = mean(city, trees.subList(0, 200));
    double middle = mean(city, trees.subList(200, 400));
    double fresh = mean(city, trees.subList(400, 600));
    assertTrue(fresh < middle && middle < old, fresh + ", " + middle + ", " + old);
  }

  /** Commits about no folder follow the main street, from the newest at its start to its end. */
  @Test
  void treesWithoutAFolderLineTheWholeMainStreet() {
    City city = city("weighted-200", 90, 6, List.of(""));
    List<CityTree> trees = city.trees().reversed();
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
    City city = city("weighted-200", 400, 6, folders("weighted-200"));
    List<CityTree> trees = city.trees().stream().filter(t -> !isGone(city, t)).toList();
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
    String folder = CityFactoryTest.city("weighted-200").streets().getLast().path();
    List<CityTree> there = city("weighted-200", 50, 3, List.of(folder)).trees();
    List<CityTree> gone =
        city("weighted-200", 50, 3, List.of(folder + "/gone/away")).trees();
    for (int i = 0; i < there.size(); i++) {
      assertEquals(there.get(i).x(), gone.get(i).x());
      assertEquals(there.get(i).z(), gone.get(i).z());
    }
  }

  /** They used to crowd the main street, as if they were about the whole repo. */
  @Test
  void commitsOfFoldersThatAreGoneStandAllAroundTheCity() {
    City city = city("weighted-200", 300, 6, List.of("old app/src", "old app", "posts"));
    List<CityTree> trees = city.trees();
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
  void oldCommitsAreTallAndBigOnesWide() {
    City city = city("weighted-200", 200, 4, List.of(""));
    for (CityTree a : city.trees())
      for (CityTree b : city.trees()) {
        if (a.grown() > b.grown()) assertTrue(a.height() > b.height());
        if (commit(city, a).files() > commit(city, b).files()) assertTrue(a.width() > b.width());
      }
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
    List<String> folders = folders("weighted-2000");
    long start = System.nanoTime();
    assertEquals(100_000, city("weighted-2000", 100_000, 60, folders).trees().size());
    long seconds = (System.nanoTime() - start) / 1_000_000_000;
    System.out.println("100000 trees in " + seconds + " s");
    assertTrue(seconds < 60, seconds + " s");
  }

  @Test
  void aRepoWithoutCommitsHasNoTrees() {
    assertTrue(CityFactoryTest.city("one-file").trees().isEmpty());
  }
}
