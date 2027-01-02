package io.codecity.core.facts;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Which file, folder or commit each landmark is, by its path or number. What is old goes to the one
 * left alone the longest when several are as old, and all others to the one edited last.
 */
final class Picks {
  private final Map<Landmark, String> found = new EnumMap<>(Landmark.class);

  private Picks() {}

  /** What a file, a commit or a folder goes by when there is a tie, and what it is known by. */
  private record Known<T>(
      Function<T, Long> edited, Function<T, String> name, Function<T, String> id) {}

  /**
   * What nothing is, isn't there. The biggest and the freshest folder go by the files right in them,
   * or the repo itself would always be both.
   *
   * @param lately in how many weeks someone worked on each file right in a folder lately, added up
   */
  static Map<Landmark, String> of(
      Collection<FileFacts> files, Collection<CommitFacts> commits, Collection<FolderFacts> folders,
      Function<FolderFacts, Integer> lately) {
    var file = new Known<FileFacts>(f -> f.work().edited(), FileFacts::path, FileFacts::path);
    var commit =
        new Known<CommitFacts>(
            CommitFacts::second, c -> c.subject() + c.number(), CommitFacts::number);
    var folder =
        new Known<FolderFacts>(f -> f.work().edited(), FolderFacts::path, FolderFacts::path);
    Picks out = new Picks();
    out.least(Landmark.OLDEST, files, file, FileFacts::created);
    out.most(Landmark.LATEST, files, file, file.edited);
    out.most(Landmark.MOST_EDITED, files, file, f -> some(f.work().weeks()));
    out.most(Landmark.LONGEST, files, file, f -> some(f.lines()));
    out.most(Landmark.BIGGEST_FILE, files, file, f -> some(f.bytes()));
    out.least(Landmark.FIRST_COMMIT, commits, commit, commit.edited);
    out.most(Landmark.LAST_COMMIT, commits, commit, commit.edited);
    out.most(Landmark.BIGGEST_COMMIT, commits, commit, c -> some(c.files()));
    out.most(Landmark.BIGGEST_FOLDER, folders, folder, f -> some(f.beside()));
    out.most(Landmark.FRESHEST, folders, folder, f -> some(lately.apply(f)));
    // One with the newest edit of all in it, like the repo's own, is anything but stale.
    Long newest =
        folders.stream()
            .map(folder.edited).filter(Objects::nonNull).max(Long::compare).orElse(null);
    out.least(
        Landmark.STALEST, folders, folder,
        f -> Objects.equals(f.work().edited(), newest) ? null : f.work().edited());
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
