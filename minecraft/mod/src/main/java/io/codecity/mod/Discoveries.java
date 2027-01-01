package io.codecity.mod;

import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.FileFacts;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.tree.CityTree;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * What there is to find in a city, one place for each kind. What is old goes to the one left alone
 * the longest when several are as old, and all others to the one edited last.
 */
final class Discoveries {
  private final List<CityIcons.Find> finds = new ArrayList<>();

  private Discoveries() {}

  /** What a file, a commit or a folder goes by when there is a tie. */
  private record Known<T>(
      Function<T, BlockRect> at, Function<T, Long> edited, Function<T, String> name) {}

  static List<CityIcons.Find> of(CityDrawing drawing) {
    List<CityBuilding> files = drawing.city().buildings();
    List<CityTree> trees = drawing.city().trees();
    List<StreetPlan> streets =
        drawing.streets().entrances().stream().map(CityStreets.Entrance::street).toList();
    var file =
        new Known<CityBuilding>(CityBuilding::base, b -> b.facts().edited(), CityBuilding::path);
    var commit =
        new Known<CityTree>(
            CityMap.Tree::crown, t -> FileFacts.moment(t.commit()),
            t -> t.commit().subject() + t.commit().sha());
    var folder =
        new Known<StreetPlan>(StreetPlan::road, s -> s.facts().edited(), s -> s.street().path());
    Discoveries out = new Discoveries();
    out.least(CityIcons.Kind.OLDEST, files, file, b -> b.facts().created());
    out.most(CityIcons.Kind.LATEST, files, file, b -> b.facts().edited());
    out.most(CityIcons.Kind.MOST_EDITED, files, file, b -> some(b.facts().changes()));
    out.most(CityIcons.Kind.LONGEST, files, file, b -> some(b.facts().lines()));
    out.most(CityIcons.Kind.BIGGEST_FILE, files, file, b -> some(b.facts().size()));
    out.least(CityIcons.Kind.FIRST_COMMIT, trees, commit, commit.edited);
    out.most(CityIcons.Kind.LAST_COMMIT, trees, commit, commit.edited);
    out.most(CityIcons.Kind.BIGGEST_COMMIT, trees, commit, t -> some(t.commit().files()));
    out.most(CityIcons.Kind.BIGGEST_FOLDER, streets, folder, s -> some(s.street().files()));
    out.most(CityIcons.Kind.FRESHEST, streets, folder, s -> some(s.street().lately()));
    // One with the newest edit of all in it, like the repo's own, is anything but stale.
    Long newest =
        streets.stream()
            .map(folder.edited).filter(Objects::nonNull).max(Long::compare).orElse(null);
    out.least(
        CityIcons.Kind.STALEST, streets, folder,
        s -> Objects.equals(s.facts().edited(), newest) ? null : s.facts().edited());
    return List.copyOf(out.finds);
  }

  /** None at all isn't the most of anything. */
  private static Long some(Number many) {
    return many == null || many.longValue() == 0 ? null : many.longValue();
  }

  private <T> void most(CityIcons.Kind kind, List<T> all, Known<T> by, Function<T, Long> of) {
    add(kind, all, by, of, Comparator.reverseOrder());
  }

  private <T> void least(CityIcons.Kind kind, List<T> all, Known<T> by, Function<T, Long> of) {
    add(kind, all, by, of, Comparator.naturalOrder());
  }

  private <T> void add(
      CityIcons.Kind kind, List<T> all, Known<T> by, Function<T, Long> of, Comparator<Long> first) {
    all.stream()
        .filter(t -> of.apply(t) != null)
        .min(
            Comparator.comparing(of, first)
                .thenComparing(by.edited, Comparator.nullsLast(first))
                .thenComparing(by.name))
        .ifPresent(t -> finds.add(new CityIcons.Find(kind, by.at.apply(t))));
  }
}
