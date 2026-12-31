package io.codecity.core.city;

import io.codecity.core.pack.Eras;
import io.codecity.core.pack.StreetEras;
import io.codecity.core.settings.SettingsLoader;

/**
 * What a repo's gate in the lobby looks like and says: the same as its city's main street.
 *
 * @param width of its main street, in blocks
 * @param edits the main street's style goes by, or null if nobody knows
 */
public record RepoFront(int width, Integer edits, FolderFacts facts) {
  static final RepoFront UNKNOWN = new RepoFront(0, null, FolderFacts.EMPTY);

  public static RepoFront of(City city, Eras eras) {
    StreetPlan main =
        StreetPlan.of(city).stream().filter(p -> p.from() == null).findFirst().orElse(null);
    if (main == null) return UNKNOWN;
    StreetEras times =
        new StreetEras(city.buildings(), eras, SettingsLoader.streetLook().nearEras());
    return new RepoFront(
        main.street().width(), times.edits(main.street().path()), main.facts());
  }
}
