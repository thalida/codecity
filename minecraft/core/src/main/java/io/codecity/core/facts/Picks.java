package io.codecity.core.facts;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.FileFacts;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.tree.CityTree;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Which file, folder or commit each landmark is, by its path or number. What is old goes to the one
 * left alone the longest when several are as old, and all others to the one edited last.
 */
public final class Picks {
  private final Map<Landmark, String> found = new EnumMap<>(Landmark.class);

  private Picks() {}

  /** What a file, a commit or a folder goes by when there is a tie, and what it is known by. */
  private record Known<T>(
      Function<T, Long> edited, Function<T, String> name, Function<T, String> id) {}

  /** What nothing is, isn't there. */
  public static Map<Landmark, String> of(
      List<CityBuilding> files, List<CityTree> trees, List<StreetPlan> streets) {
    var file =
        new Known<CityBuilding>(b -> b.facts().edited(), CityBuilding::path, CityBuilding::path);
    var commit =
        new Known<CityTree>(
            t -> FileFacts.moment(t.commit()), t -> t.commit().subject() + t.commit().sha(),
            t -> t.commit().sha());
    var folder =
        new Known<StreetPlan>(
            s -> s.facts().edited(), s -> s.street().path(), s -> s.street().path());
    Picks out = new Picks();
    out.least(Landmark.OLDEST, files, file, b -> b.facts().created());
    out.most(Landmark.LATEST, files, file, b -> b.facts().edited());
    out.most(Landmark.MOST_EDITED, files, file, b -> some(b.facts().changes()));
    out.most(Landmark.LONGEST, files, file, b -> some(b.facts().lines()));
    out.most(Landmark.BIGGEST_FILE, files, file, b -> some(b.facts().size()));
    out.least(Landmark.FIRST_COMMIT, trees, commit, commit.edited);
    out.most(Landmark.LAST_COMMIT, trees, commit, commit.edited);
    out.most(Landmark.BIGGEST_COMMIT, trees, commit, t -> some(t.commit().files()));
    out.most(Landmark.BIGGEST_FOLDER, streets, folder, s -> some(s.street().files()));
    out.most(Landmark.FRESHEST, streets, folder, s -> some(s.street().lately()));
    // One with the newest edit of all in it, like the repo's own, is anything but stale.
    Long newest =
        streets.stream()
            .map(folder.edited).filter(Objects::nonNull).max(Long::compare).orElse(null);
    out.least(
        Landmark.STALEST, streets, folder,
        s -> Objects.equals(s.facts().edited(), newest) ? null : s.facts().edited());
    return out.found;
  }

  /** None at all isn't the most of anything. */
  private static Long some(Number many) {
    return many == null || many.longValue() == 0 ? null : many.longValue();
  }

  private <T> void most(Landmark what, Collection<T> all, Known<T> by, Function<T, Long> of) {
    add(what, all, by, of, Comparator.reverseOrder());
  }

  private <T> void least(Landmark what, Collection<T> all, Known<T> by, Function<T, Long> of) {
    add(what, all, by, of, Comparator.naturalOrder());
  }

  private <T> void add(
      Landmark what, Collection<T> all, Known<T> by, Function<T, Long> of,
      Comparator<Long> first) {
    all.stream()
        .filter(t -> of.apply(t) != null)
        .min(
            Comparator.comparing(of, first)
                .thenComparing(by.edited, Comparator.nullsLast(first))
                .thenComparing(by.name))
        .ifPresent(t -> found.put(what, by.id.apply(t)));
  }
}
