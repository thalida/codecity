package io.codecity.core.store;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.codecity.core.Fixtures;
import io.codecity.core.city.City;
import io.codecity.core.city.CityFactory;
import io.codecity.core.city.CityFactoryTest;
import io.codecity.core.city.CityLoader;
import io.codecity.core.city.CityStreet;
import io.codecity.core.city.Styles;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.scan.ManifestParser;
import io.codecity.core.settings.SettingsLoader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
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
import java.util.zip.GZIPOutputStream;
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
            "a/" + name, repo(name), c.facts(), c.buildings(), c.streets(), c.plaza(), c.bounds(),
            c.trees(), c.authors());
    return new CityLoader.Loaded(named, ("scan of " + name).getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void survivesARestart() throws IOException {
    CityLoader.Loaded x = loaded("x", "edge-files");
    CityStore.Entry saved = new CityStore(dir, Styles.NONE).save(x);

    CityStore reopened = new CityStore(dir, Styles.NONE);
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

  /** The atlas would show what the city was before it was rebuilt. */
  @Test
  void aRebuiltCityHasNoOldMap() throws IOException {
    CityStore store = new CityStore(dir, Styles.NONE);
    int number = store.save(loaded("x", "edge-files")).number();
    store.saveMap(number, new byte[] {1});
    store.save(loaded("x", "weighted-200"));
    assertEquals(Optional.empty(), store.map(number));
  }

  /** Building it again instead would move the streets of a world that's half explored. */
  @Test
  void aCitySavedBeforeStreetsHadNamesOpensWithThem() throws IOException {
    CityLoader.Loaded x = loaded("x", "weighted-200");
    int number = new CityStore(dir, Styles.NONE).save(x).number();
    Path file = dir.resolve("cities").resolve(number + "").resolve("city.json.gz");
    JsonObject saved;
    try (var in = new InputStreamReader(new GZIPInputStream(Files.newInputStream(file)))) {
      saved = JsonParser.parseReader(in).getAsJsonObject();
    }
    for (var s : saved.getAsJsonObject("city").getAsJsonArray("streets"))
      s.getAsJsonObject().remove("name");
    try (var out = new GZIPOutputStream(Files.newOutputStream(file))) {
      out.write(saved.toString().getBytes(StandardCharsets.UTF_8));
    }
    City opened = new CityStore(dir, Styles.NONE).city(number).orElseThrow();
    for (int i = 0; i < opened.streets().size(); i++) {
      CityStreet was = x.city().streets().get(i);
      assertEquals(was.base(), opened.streets().get(i).base());
      assertEquals(was.root() ? "a/x" : was.name(), opened.streets().get(i).name());
    }
  }

  @Test
  void sameRepoKeepsItsNumberAndCountsItsBuilds() throws IOException {
    CityStore store = new CityStore(dir, Styles.NONE);
    CityStore.Entry first = store.save(loaded("x", "one-file"));
    int number = first.number();
    store.save(loaded("y", "one-file"));
    store.city(number);
    CityLoader.Loaded grown = loaded("x", "weighted-200");
    CityStore.Entry again = store.save(grown);
    assertEquals(number, again.number());
    assertEquals(first.build() + 1, again.build());
    assertEquals(again, store.save(grown), "The same city counted twice");
    assertEquals(2, store.list().size());
    assertEquals(grown.city(), store.city(number).orElseThrow());
    assertEquals(grown.city(), new CityStore(dir, Styles.NONE).city(number).orElseThrow());
    // Without the list, so its world isn't mistaken for an older one.
    Files.delete(dir.resolve("cities.json"));
    assertEquals(again.build(), new CityStore(dir, Styles.NONE).find(repo("x")).orElseThrow().build());
  }

  @Test
  void newRepoNeverReusesANumber() throws IOException {
    CityStore store = new CityStore(dir, Styles.NONE);
    int first = store.save(loaded("x", "one-file")).number();
    int second = store.save(loaded("y", "one-file")).number();
    assertTrue(second > first);
    // The list is lost, but the old cities' folders are still there.
    Files.delete(dir.resolve("cities.json"));
    assertTrue(new CityStore(dir, Styles.NONE).save(loaded("z", "one-file")).number() > second);
  }

  @Test
  void interruptedSaveIsInvisible() throws IOException {
    CityStore store = new CityStore(dir, Styles.NONE);
    CityStore.Entry x = store.save(loaded("x", "one-file"));
    byte[] before = Files.readAllBytes(dir.resolve("cities.json"));
    store.save(loaded("y", "one-file"));
    Files.write(dir.resolve("cities.json"), before);
    Files.writeString(dir.resolve("cities.json.tmp"), "{\"cit");

    CityStore reopened = new CityStore(dir, Styles.NONE);
    assertEquals(List.of(x), reopened.list());
    assertTrue(reopened.find(repo("y")).isEmpty());
    int again = reopened.save(loaded("y", "edge-files")).number();
    assertEquals(
        loaded("y", "edge-files").city(), new CityStore(dir, Styles.NONE).city(again).orElseThrow());
  }

  @Test
  void damagedCityIsSkipped() throws IOException {
    CityStore store = new CityStore(dir, Styles.NONE);
    int x = store.save(loaded("x", "weighted-200")).number();
    int y = store.save(loaded("y", "one-file")).number();
    Path file = dir.resolve("cities").resolve(x + "").resolve("city.json.gz");
    byte[] whole = Files.readAllBytes(file);
    Files.write(file, java.util.Arrays.copyOf(whole, whole.length / 2));

    CityStore reopened = new CityStore(dir, Styles.NONE);
    assertTrue(reopened.city(x).isEmpty());
    assertTrue(reopened.city(x).isEmpty());
    assertTrue(reopened.city(y).isPresent());
  }

  private void damage(int number, String file) throws IOException {
    Path path = dir.resolve("cities").resolve(number + "").resolve(file);
    byte[] whole = Files.readAllBytes(path);
    Files.write(path, java.util.Arrays.copyOf(whole, whole.length / 2));
  }

  /** A city whose saved reply is a real one, as it is outside these tests. */
  private static CityLoader.Loaded real(String name) throws Exception {
    String reply = "{\"manifest\": " + Fixtures.json("edge-files").get("manifest") + "}";
    City city =
        CityFactory.build(
            repo(name),
            ManifestParser.parseReply(new StringReader(reply)),
            SettingsLoader.worldLayout(),
            SettingsLoader.worldPlaza(),
            SettingsLoader.paletteDefaults(), SettingsLoader.trees(),
            Styles.NONE);
    return new CityLoader.Loaded(city, reply.getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void damagedCityIsRebuiltFromItsOwnScan() throws Exception {
    CityLoader.Loaded x = real("x");
    int number = new CityStore(dir, Styles.NONE).save(x).number();
    damage(number, "city.json.gz");
    assertEquals(Optional.of(x.city()), new CityStore(dir, Styles.NONE).city(number));
    // Mended for good, so the scan isn't needed next time.
    damage(number, "scan.json.gz");
    assertEquals(Optional.of(x.city()), new CityStore(dir, Styles.NONE).city(number));
  }

  @Test
  void anotherFormatIsRebuiltFromItsScan() throws Exception {
    CityLoader.Loaded x = real("x");
    int number = new CityStore(dir, Styles.NONE).save(x).number();
    Path file = dir.resolve("cities").resolve(number + "").resolve("city.json.gz");
    try (var out = new java.util.zip.GZIPOutputStream(Files.newOutputStream(file))) {
      out.write("{\"format\": 999, \"city\": {}}".getBytes(StandardCharsets.UTF_8));
    }
    assertEquals(Optional.of(x.city()), new CityStore(dir, Styles.NONE).city(number));
  }

  @Test
  void aLostCityStartsAgainInACleanWorld() throws Exception {
    int number = new CityStore(dir, Styles.NONE).save(real("x")).number();
    damage(number, "city.json.gz");
    damage(number, "scan.json.gz");
    CityStore store = new CityStore(dir, Styles.NONE);
    assertTrue(store.city(number).isEmpty());
    // Its old world holds streets that the repo may no longer have, but its maps stay good.
    CityStore.Entry again = store.save(loaded("x", "weighted-200"));
    assertEquals(number, again.number());
    assertEquals(1, again.build());
    assertEquals(List.of(again), store.list());
    assertTrue(new CityStore(dir, Styles.NONE).city(again.number()).isPresent());
  }

  @Test
  void theLatestCityIsFirst() throws IOException {
    CityStore store = new CityStore(dir, Styles.NONE);
    CityStore.Entry x = store.save(loaded("x", "one-file"));
    CityStore.Entry y = store.save(loaded("y", "one-file"));
    assertEquals(List.of(y, x), store.list());
    store.visited(x.number());
    assertEquals(List.of(x, y), new CityStore(dir, Styles.NONE).list());
    CityStore.Entry again = store.save(loaded("y", "weighted-200"));
    assertEquals(List.of(again, x), store.list());
  }

  @Test
  void aCityKeepsItsMap() throws IOException {
    CityStore store = new CityStore(dir, Styles.NONE);
    int number = store.save(loaded("x", "one-file")).number();
    assertTrue(store.map(number).isEmpty());
    store.saveMap(number, new byte[] {1, 2, 3});
    byte[] read = new CityStore(dir, Styles.NONE).map(number).orElseThrow();
    assertEquals(3, read.length);
  }

  @Test
  void savesNothingOnceClosed() throws IOException {
    CityStore store = new CityStore(dir, Styles.NONE);
    store.save(loaded("x", "one-file"));
    store.close();
    assertThrows(IOException.class, () -> store.save(loaded("y", "one-file")));
    assertEquals(1, new CityStore(dir, Styles.NONE).list().size());
    assertFalse(Files.exists(dir.resolve("cities").resolve("1")));
  }

  @Test
  void damagedIndexIsRebuilt() throws IOException {
    CityStore.Entry x = new CityStore(dir, Styles.NONE).save(loaded("x", "one-file"));
    for (String broken : List.of("{\"cities\": [{", "null", "{}", "{\"cities\": [null]}")) {
      Files.writeString(dir.resolve("cities.json"), broken);
      CityStore reopened = new CityStore(dir, Styles.NONE);
      assertEquals(Optional.of(x.number()), reopened.find(repo("x")).map(CityStore.Entry::number));
      assertEquals(broken, Files.readString(dir.resolve("cities.json.broken")));
      assertEquals(reopened.list(), new CityStore(dir, Styles.NONE).list());
    }
  }

  @Test
  void safeFromSeveralThreads() throws Exception {
    CityStore store = new CityStore(dir, Styles.NONE);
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
    assertEquals(store.list(), new CityStore(dir, Styles.NONE).list());
  }
}
