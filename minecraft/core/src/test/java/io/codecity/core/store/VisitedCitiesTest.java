package io.codecity.core.store;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.client.RepoAddress;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VisitedCitiesTest {
  @TempDir Path dir;

  @Test
  void listsEveryCityOnceWithTheLastVisitedFirst() throws IOException {
    world("one", city("a/a", 0, "2026-01-01T00:00:00Z"), city("b/b", 1, "2026-01-03T00:00:00Z"));
    world("two", city("a/a", 0, "2026-01-05T00:00:00Z"));
    Files.createDirectories(dir.resolve("saves/no-cities"));
    assertEquals(List.of("a/a", "b/b"), names());
  }

  @Test
  void keepsACityWhoseWorldIsGone() throws IOException {
    Path index = world("one", city("a/a", 0, "2026-01-01T00:00:00Z"));
    names();
    Files.delete(index);
    assertEquals(List.of("a/a"), names());
  }

  @Test
  void leavesADamagedWorldOutAndAlone() throws IOException {
    Path broken = world("broken", "{");
    String before = Files.readString(broken);
    world("one", city("a/a", 0, "2026-01-01T00:00:00Z"));
    assertEquals(List.of("a/a"), names());
    assertEquals(before, Files.readString(broken));
  }

  @Test
  void aCityKnowsItsRepoAgain() throws Exception {
    for (String typed : List.of("Some/Repo", "https://git.example.com/Group/Sub/Repo")) {
      RepoAddress repo = RepoAddress.parse(typed, "a-branch");
      var entry = new CityStore.Entry(repo.key(), repo.displayName(), 0, 0, "");
      assertEquals(repo.key(), entry.repo().key());
      assertEquals(repo.displayName(), entry.repo().displayName());
    }
  }

  private List<String> names() {
    return VisitedCities.update(dir.resolve("visited.json"), dir.resolve("saves"), "codecity")
        .stream()
        .map(CityStore.Entry::name)
        .toList();
  }

  private Path world(String name, String... cities) throws IOException {
    Path index = dir.resolve("saves").resolve(name).resolve("codecity/cities.json");
    Files.createDirectories(index.getParent());
    return Files.writeString(index, "{\"next\":9,\"cities\":[" + String.join(",", cities) + "]}");
  }

  private static String city(String name, int number, String at) {
    return """
        {"key":"https://github.com/%s","name":"%s","number":%d,"build":0,"savedAt":"%s"}"""
        .formatted(name, name, number, at);
  }
}
