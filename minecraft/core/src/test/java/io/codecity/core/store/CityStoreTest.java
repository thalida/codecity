package io.codecity.core.store;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.City;
import io.codecity.core.city.CityFactoryTest;
import io.codecity.core.city.CityLoader;
import io.codecity.core.client.RepoAddress;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CityStoreTest {
  @TempDir Path dir;

  private static RepoAddress repo(String name) {
    return assertDoesNotThrow(() -> RepoAddress.parse("a/" + name, null));
  }

  private static CityLoader.Loaded loaded(String name, String parityCase) {
    City c = CityFactoryTest.city(parityCase);
    City named =
        new City(
            "a/" + name, repo(name), "sig", c.buildings(), c.streets(), c.plaza(), c.bounds());
    return new CityLoader.Loaded(named, ("scan of " + name).getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void survivesARestart() throws IOException {
    CityLoader.Loaded x = loaded("x", "edge-files");
    CityStore.Entry saved = new CityStore(dir).save(x);

    CityStore reopened = new CityStore(dir);
    assertEquals(Optional.of(saved), reopened.find(repo("x")));
    assertEquals(List.of(saved), reopened.list());
    assertEquals(Optional.of(x.city()), reopened.city(saved.number()));
    assertEquals(Optional.empty(), reopened.find(repo("y")));
    assertEquals(Optional.empty(), reopened.city(99));
    Path scan = dir.resolve("cities").resolve(saved.number() + "").resolve("scan.json.gz");
    try (GZIPInputStream in = new GZIPInputStream(Files.newInputStream(scan))) {
      assertEquals("scan of x", new String(in.readAllBytes(), StandardCharsets.UTF_8));
    }
  }

  @Test
  void sameRepoKeepsItsNumber() throws IOException {
    CityStore store = new CityStore(dir);
    int number = store.save(loaded("x", "one-file")).number();
    store.save(loaded("y", "one-file"));
    store.city(number);
    CityLoader.Loaded grown = loaded("x", "weighted-200");
    assertEquals(number, store.save(grown).number());
    assertEquals(2, store.list().size());
    assertEquals(grown.city(), store.city(number).orElseThrow());
    assertEquals(grown.city(), new CityStore(dir).city(number).orElseThrow());
  }

  @Test
  void newRepoNeverReusesANumber() throws IOException {
    CityStore store = new CityStore(dir);
    int first = store.save(loaded("x", "one-file")).number();
    int second = store.save(loaded("y", "one-file")).number();
    assertTrue(second > first);
    // The list is lost, but the old cities' folders are still there.
    Files.delete(dir.resolve("cities.json"));
    assertTrue(new CityStore(dir).save(loaded("z", "one-file")).number() > second);
  }

  @Test
  void interruptedSaveIsInvisible() throws IOException {
    CityStore store = new CityStore(dir);
    CityStore.Entry x = store.save(loaded("x", "one-file"));
    byte[] before = Files.readAllBytes(dir.resolve("cities.json"));
    store.save(loaded("y", "one-file"));
    Files.write(dir.resolve("cities.json"), before);
    Files.writeString(dir.resolve("cities.json.tmp"), "{\"cit");

    CityStore reopened = new CityStore(dir);
    assertEquals(List.of(x), reopened.list());
    assertTrue(reopened.find(repo("y")).isEmpty());
    int again = reopened.save(loaded("y", "edge-files")).number();
    assertEquals(
        loaded("y", "edge-files").city(), new CityStore(dir).city(again).orElseThrow());
  }

  @Test
  void damagedCityIsSkipped() throws IOException {
    CityStore store = new CityStore(dir);
    int x = store.save(loaded("x", "weighted-200")).number();
    int y = store.save(loaded("y", "one-file")).number();
    Path file = dir.resolve("cities").resolve(x + "").resolve("city.json.gz");
    byte[] whole = Files.readAllBytes(file);
    Files.write(file, java.util.Arrays.copyOf(whole, whole.length / 2));

    CityStore reopened = new CityStore(dir);
    assertTrue(reopened.city(x).isEmpty());
    assertTrue(reopened.city(x).isEmpty());
    assertTrue(reopened.city(y).isPresent());
    // Loading it again repairs it.
    assertEquals(x, reopened.save(loaded("x", "weighted-200")).number());
    assertTrue(reopened.city(x).isPresent());
  }

  @Test
  void damagedIndexIsKept() throws IOException {
    new CityStore(dir).save(loaded("x", "one-file"));
    for (String broken : List.of("{\"cities\": [{", "null", "{}", "{\"cities\": [null]}")) {
      Files.writeString(dir.resolve("cities.json"), broken);
      CityStore reopened = new CityStore(dir);
      assertTrue(reopened.list().isEmpty(), broken);
      assertEquals(broken, Files.readString(dir.resolve("cities.json.broken")));
      assertFalse(Files.exists(dir.resolve("cities.json")));
      reopened.save(loaded("y", "one-file"));
      assertEquals(1, new CityStore(dir).list().size());
    }
  }

  @Test
  void safeFromSeveralThreads() throws Exception {
    CityStore store = new CityStore(dir);
    int first = store.save(loaded("x0", "one-file")).number();
    long until = System.nanoTime() + 2_000_000_000L;
    ExecutorService pool = Executors.newFixedThreadPool(8);
    List<Future<?>> work = new ArrayList<>();
    for (int t = 0; t < 8; t++) {
      int thread = t;
      work.add(
          pool.submit(
              () -> {
                for (int i = 0; System.nanoTime() < until; i++) {
                  if (thread < 4) {
                    store.save(loaded("x" + (i + thread) % 6, "one-file"));
                  } else {
                    assertTrue(store.city(first).isPresent());
                    for (CityStore.Entry e : store.list()) store.city(e.number()).orElseThrow();
                  }
                }
                return null;
              }));
    }
    for (Future<?> f : work) f.get();
    pool.shutdown();
    assertEquals(6, store.list().size());
    assertEquals(6, store.list().stream().map(CityStore.Entry::number).distinct().count());
    assertEquals(store.list(), new CityStore(dir).list());
  }
}
