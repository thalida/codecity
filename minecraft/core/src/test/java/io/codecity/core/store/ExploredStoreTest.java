package io.codecity.core.store;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExploredStoreTest {
  @TempDir Path dir;
  private final UUID ada = new UUID(1, 2);
  private final UUID bo = new UUID(3, 4);

  @Test
  void whatWasFoundSurvivesARestart() {
    ExploredStore store = new ExploredStore(dir, "explored");
    List<Long> found = store.visit(ada, 7, -40, 90, 50);
    assertFalse(found.isEmpty());
    assertTrue(store.visit(ada, 7, -40, 90, 50).isEmpty());
    store.save();
    ExploredStore reopened = new ExploredStore(dir, "explored");
    assertEquals(Set.copyOf(found), Set.copyOf(reopened.squares(ada, 7)));
    assertTrue(reopened.squares(ada, 8).isEmpty());
    assertTrue(reopened.squares(bo, 7).isEmpty());
  }

  @Test
  void aDamagedFileIsKeptAndStartsOver() throws IOException {
    Path file = dir.resolve("explored").resolve(ada + ".json");
    Files.createDirectories(file.getParent());
    for (String broken : new String[] {"{\"7\": [", "null", "{\"7\": [null]}", "[1]"}) {
      Files.writeString(file, broken);
      ExploredStore store = new ExploredStore(dir, "explored");
      assertTrue(store.squares(ada, 7).isEmpty());
      assertEquals(broken, Files.readString(file.resolveSibling(file.getFileName() + ".broken")));
      store.visit(ada, 7, 0, 0, 0);
      store.save();
      assertEquals(1, new ExploredStore(dir, "explored").squares(ada, 7).size());
    }
  }
}
