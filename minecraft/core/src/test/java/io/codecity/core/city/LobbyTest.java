package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.CityStore;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class LobbyTest {
  private static Lobby with(int repos) {
    List<CityStore.Entry> all =
        IntStream.range(0, repos)
            .mapToObj(
                i ->
                    new CityStore.Entry(
                        "https://github.com/test/r" + i, "test/r" + i, i, 0, "",
                        new RepoFront(5 + 2 * (i % 6), 1 + i, FolderFacts.EMPTY)))
            .toList();
    return Lobby.of(all, SettingsLoader.lobby(), SettingsLoader.worldPlaza());
  }

  @Test
  void hasAGateToAddARepoFromTheStart() {
    List<StreetPlan> plans = with(0).plans();
    assertEquals(2, plans.size());
    assertEquals(Lobby.ADD, plans.get(1).street().path());
  }

  @Test
  void addingAReposLeavesTheOtherGatesWhereTheyAre() {
    List<StreetPlan> few = with(3).plans();
    List<StreetPlan> more = with(12).plans();
    for (int i = 1; i < few.size(); i++) assertEquals(few.get(i).road(), more.get(i).road());
  }

  @Test
  void gatesDontTouchAndAllLeaveTheStreet() {
    List<StreetPlan> plans = with(25).plans();
    StreetPlan main = plans.getFirst();
    assertEquals(26, main.leaving().size());
    for (StreetPlan a : main.leaving()) {
      assertFalse(a.road().overlaps(main.road()));
      assertTrue(a.road().minZ() > main.road().minZ() && a.road().maxZ() < 0);
      for (StreetPlan b : main.leaving())
        assertTrue(a == b || !a.road().overlaps(b.road()));
    }
  }
}
