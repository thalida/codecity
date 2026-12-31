package io.codecity.core.city;

import io.codecity.core.client.RepoAddress;
import io.codecity.core.layout.Axis;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.layout.StartArea;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.LobbyLook;
import io.codecity.core.store.CityStore;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where a CodeCity world starts: one street, with a gate along it for each repo that was added.
 * It is laid out as a city without buildings, so what works in a city works here.
 *
 * @param plans its streets, the main one first
 * @param edits what each gate's style goes by, by its path. One that isn't there is as new
 */
public record Lobby(City city, List<StreetPlan> plans, Map<String, Integer> edits) {
  /** The path of the gate that adds a repo. The others have their repo's key. */
  public static final String ADD = "+";
  /** What the portal in a city leads to. */
  public static final String BACK = "<";
  private static final String ADD_NAME = "Add a repo";
  private static final String NAME = "CodeCity";
  private static final RepoAddress HOME = new RepoAddress("https://codecity.io", null);

  /** Whether a street is a repo's gate. No folder's path has this in it. */
  public static boolean isRepo(String path) {
    return path.contains("://");
  }

  /** @param repos in the order they were added, so that no gate ever moves */
  public static Lobby of(List<CityStore.Entry> repos, LobbyLook look, StartArea start) {
    int gates = repos.size() + 1;
    int rows = (gates + 1) / 2;
    int west = -(look.street() / 2);
    int east = west + look.street();
    int end = look.first() + (rows - 1) * look.apart() + (look.apart() + 1) / 2;
    BlockRect ground = new BlockRect(west, -end, east, 0);
    FolderFacts facts =
        new FolderFacts(0, MostCommon.Why.COMMON, null, null, repos.size(), 0);
    CityStreet street = new CityStreet(LayoutEngine.ROOT_PATH, NAME, ground, Axis.Y, 0, true);
    StreetPlan main = StreetPlan.of(street, null, facts);

    List<StreetPlan> plans = new ArrayList<>(List.of(main));
    Map<String, Integer> edits = new LinkedHashMap<>();
    for (int slot = 0; slot < gates; slot++) {
      CityStore.Entry repo = slot == 0 ? null : repos.get(slot - 1);
      RepoFront front = repo == null || repo.front() == null ? RepoFront.UNKNOWN : repo.front();
      int wide = Math.clamp(front.width(), look.least(), Math.max(look.least(), look.apart() - 2));
      int from = -(look.first() + slot / 2 * look.apart()) - wide / 2;
      boolean right = slot % 2 == 0;
      // From the middle of the street, as the folders' streets of a city do.
      BlockRect own =
          right
              ? new BlockRect(0, from, east + look.deep(), from + wide)
              : new BlockRect(west - look.deep(), from, 0, from + wide);
      String path = repo == null ? ADD : repo.key();
      String name = repo == null ? ADD_NAME : repo.name();
      StreetPlan plan =
          StreetPlan.of(
              new CityStreet(path, name, own, Axis.X, 1, false), street, front.facts());
      plans.add(plan);
      main.leaving().add(plan);
      if (front.edits() != null) edits.put(path, front.edits());
    }

    BlockRect plaza = CityFactory.plaza(start);
    BlockRect bounds = plaza;
    for (StreetPlan p : plans) bounds = bounds.union(p.street().base());
    City city =
        new City(
            NAME, HOME, "", List.of(), plans.stream().map(StreetPlan::street).toList(), plaza,
            bounds, List.of(), List.of());
    return new Lobby(city, List.copyOf(plans), edits);
  }
}
