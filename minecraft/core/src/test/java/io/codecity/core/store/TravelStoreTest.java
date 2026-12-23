package io.codecity.core.store;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.store.TravelStore.Place;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TravelStoreTest {
  private static final Place BED =
      new Place("minecraft:overworld", -1234.5678901, 64.0625, 1e-7, -179.99f, 12.5f);
  private static final Place FORT = new Place("minecraft:the_nether", 1, 2, 3, 4, 5);

  @TempDir Path dir;
  private final UUID ada = new UUID(1, 2);
  private final UUID bo = new UUID(3, 4);

  @Test
  void homeSurvivesARestart() {
    TravelStore store = new TravelStore(dir);
    assertEquals(Optional.empty(), store.home(ada));
    store.setHome(ada, FORT);
    store.setHome(ada, BED);
    store.setHome(bo, FORT);
    assertEquals(Optional.of(BED), new TravelStore(dir).home(ada));
    store.clearHome(ada);
    assertEquals(Optional.empty(), store.home(ada));
    TravelStore reopened = new TravelStore(dir);
    assertEquals(Optional.empty(), reopened.home(ada));
    assertEquals(Optional.of(FORT), reopened.home(bo));
  }

  @Test
  void damagedHomesAreKept() throws IOException {
    for (String broken : new String[] {"{\"homes\": {", "null", "{}"}) {
      Files.writeString(dir.resolve("players.json"), broken);
      TravelStore store = new TravelStore(dir);
      assertTrue(store.home(ada).isEmpty());
      assertEquals(broken, Files.readString(dir.resolve("players.json.broken")));
      store.setHome(ada, BED);
      assertEquals(Optional.of(BED), new TravelStore(dir).home(ada));
    }
  }

  @Test
  void aFullDiskDoesNotForgetHome() throws IOException {
    Path file = dir.resolve("not-a-folder");
    Files.writeString(file, "");
    TravelStore store = new TravelStore(file);
    store.setHome(ada, BED);
    assertEquals(Optional.of(BED), store.home(ada));
  }

  @Test
  void remembersWhoIsInACity() {
    TravelStore store = new TravelStore(dir);
    assertFalse(store.inCity(ada));
    store.setInCity(ada, true);
    store.setHome(bo, BED);
    TravelStore reopened = new TravelStore(dir);
    assertTrue(reopened.inCity(ada));
    assertFalse(reopened.inCity(bo));
    reopened.setInCity(ada, false);
    assertFalse(new TravelStore(dir).inCity(ada));
    assertEquals(Optional.of(BED), new TravelStore(dir).home(bo));
  }

  @Test
  void readsHomesSavedBeforeCitiesWereTracked() throws IOException {
    Files.writeString(
        dir.resolve("players.json"),
        "{\"homes\":{\"" + ada + "\":{\"dimension\":\"minecraft:overworld\",\"x\":1,\"y\":2,"
            + "\"z\":3,\"yaw\":4,\"pitch\":5}}}");
    TravelStore store = new TravelStore(dir);
    assertTrue(store.home(ada).isPresent());
    assertFalse(store.inCity(ada));
  }
}
