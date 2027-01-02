package io.codecity.core.facts;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.FileIcons;
import io.codecity.core.scan.Author;
import io.codecity.core.scan.Commit;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.TreeNode;
import io.codecity.core.settings.Aging;
import io.codecity.core.settings.PaletteSettings;
import io.codecity.core.settings.Scale;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;

/**
 * Everything known about a repo at one moment, worked out once. Whoever shows or says something
 * about it reads it here, and nothing else counts, compares, averages, ranks or breaks a tie.
 *
 * @param now the moment it was scanned, in seconds from 1970
 * @param styles which ones there were to give out
 * @param files by their path from the top of the repo
 * @param folders by their path too, each after the one it is in
 * @param commits by their number, newest first, without those nobody knows the date of
 * @param people everyone who worked on it, those with the most commits first, then by name
 * @param landmarks the path of the file or folder each is, or the number of the commit
 */
public record Facts(
    String repo, long now, Eras styles, Map<String, FileFacts> files,
    Map<String, FolderFacts> folders, Map<String, CommitFacts> commits, List<Person> people,
    Map<Landmark, String> landmarks, Ends ends) {
  /**
   * From the smallest through the usual to the biggest there is of everything.
   *
   * @param bytes of files with anything in them
   * @param lines of those whose lines mean anything
   * @param inside how many files are in folders at any depth
   * @param beside how many files are right in them, but for the repo itself
   * @param changed how many files commits changed
   * @param commits how many people made
   */
  public record Ends(
      Scale bytes, Scale lines, Scale inside, Scale beside, Scale changed, Scale commits) {}

  /** @param repo what it is called, as a scan only has the last two parts of a longer address */
  public static Facts of(String repo, Manifest scan, Eras styles, PaletteSettings palette) {
    return new Reading(repo, scan, styles, palette).facts();
  }

  /** Of something with no files and no commits, such as the lobby. */
  public static Facts none(String name) {
    Scale all = Scale.of(DoubleStream.empty());
    return new Facts(
        name, 0, new Eras(List.of(0)), Map.of(), Map.of(), Map.of(), List.of(), Map.of(),
        new Ends(all, all, all, all, all, all));
  }

  /** The day everything is as old as, for what anyone sees and what cards say, from 1970. */
  public long today() {
    return Days.of(now);
  }

  /** How many whole days ago a commit was made. */
  public long age(CommitFacts c) {
    return Math.max(0, today() - c.day());
  }

  /** What one scan says while it is worked out. */
  private static final class Reading {
    private final String repo;
    private final Manifest scan;
    private final Eras styles;
    private final PaletteSettings palette;
    private final long now;
    private final Map<String, FileNode> nodes = new LinkedHashMap<>();
    private final Map<String, List<Integer>> weeks = new HashMap<>();
    private final Map<String, FileFacts> files = new LinkedHashMap<>();
    private final List<Folders.Sum> sums = new ArrayList<>();

    Reading(String repo, Manifest scan, Eras styles, PaletteSettings palette) {
      this.repo = repo;
      this.scan = scan;
      this.styles = styles;
      this.palette = palette;
      walk();
      now = now();
      for (Folders.Sum s : sums)
        for (TreeNode n : s.dir.children())
          if (n instanceof FileNode f) {
            FileFacts known = file(f);
            files.put(f.path(), known);
            s.add(known);
          }
    }

    /** Not by calling itself, as some repos nest hundreds deep. */
    private void walk() {
      Deque<Folders.Sum> left = new ArrayDeque<>(List.of(new Folders.Sum(scan.tree(), null)));
      while (!left.isEmpty()) {
        Folders.Sum at = left.pop();
        sums.add(at);
        for (TreeNode n : at.dir.children())
          switch (n) {
            case FileNode f -> {
              nodes.put(f.path(), f);
              weeks.put(f.path(), Weeks.of(f.workedOn()));
            }
            case DirNode d -> left.push(new Folders.Sum(d, at));
          }
      }
    }

    /** The scan's own date, or the newest one in it, so an old scan doesn't age by itself. */
    private long now() {
      Long scanned = Days.second(scan.scannedAt());
      if (scanned != null) return scanned;
      return Stream.concat(
              nodes.values().stream().map(FileNode::modified),
              scan.commits().stream().map(Commit::date))
          .map(Days::second)
          .filter(Objects::nonNull)
          .max(Long::compare)
          .orElse(0L);
    }

    Facts facts() {
      Map<String, FolderFacts> folders =
          Folders.of(repo, sums, styles, SettingsLoader.streetLook().outliers());
      files.replaceAll(
          (path, f) -> {
            Work w = f.work();
            Work around = folders.get(f.folder()).work();
            return f.with(
                Work.of(w.weeks(), around, styles, w.wear(), w.edited(), w.usual()));
          });
      Map<String, CommitFacts> commits = commits(folders);
      Map<String, Integer> lately = lately();
      return new Facts(
          repo, now, styles, files, folders, commits, people(commits.values()),
          Picks.of(
              files.values(), commits.values(), folders.values(),
              f -> lately.get(f.path())),
          ends(folders.values(), commits.values()));
    }

    private FileFacts file(FileNode f) {
      Kind kind = Kind.of(f);
      boolean sized = f.mediaWidth() != null && f.mediaHeight() != null;
      List<Integer> worked = weeks.get(f.path());
      Long modified = Days.second(f.modified());
      // Git also dates a file when it's only moved, so the days of work on it go first.
      Long edited =
          worked.isEmpty() ? Days.of(modified) : Long.valueOf(worked.getFirst());
      return new FileFacts(
          f.path(), kind, FileIcons.of(f), BuildingColors.color(f.extension(), palette), f.size(),
          f.binary() || f.isMedia() ? null : f.lines(), sized ? f.mediaWidth() : null,
          sized ? f.mediaHeight() : null, created(f),
          Work.of(
              worked.isEmpty() ? null : Integer.valueOf(worked.size()), Work.outside(styles),
              styles, wear(worked, modified), edited, edited));
    }

    /** Moving a file starts it over for git, but it's at least as old as the first work on it. */
    private static Long created(FileNode f) {
      Long created = Days.of(Days.second(f.created()));
      if (f.workedOn().isEmpty()) return created;
      long first = f.workedOn().getLast();
      return created == null ? first : Long.valueOf(Math.min(created, first));
    }

    /** @param worked the last day of work in each week, latest first */
    private double wear(List<Integer> worked, Long modified) {
      Aging aging = palette.aging();
      if (worked.isEmpty())
        return modified == null
            ? SettingsLoader.wornWithoutDate() : Wear.since(modified, now, aging);
      // Back to the week its building went up in.
      int weeks = worked.size();
      int repairs = weeks - Math.max(1, styles.from().get(styles.style(weeks)));
      return Wear.after(worked.subList(0, repairs + 1), now, aging);
    }

    /** In how many weeks someone worked on each file right in a folder lately, added up. */
    private Map<String, Integer> lately() {
      long from = Days.of(now) - SettingsLoader.freshDays();
      Map<String, Integer> out = new HashMap<>();
      weeks.forEach(
          (path, worked) -> {
            for (int day : worked)
              if (day > from) out.merge(RepoPath.above(path), 1, Integer::sum);
          });
      return out;
    }

    private Map<String, CommitFacts> commits(Map<String, FolderFacts> folders) {
      Map<String, CommitFacts> out = new LinkedHashMap<>();
      scan.commits().stream()
          .filter(c -> Days.second(c.date()) != null)
          .map(
              c -> {
                String folder = c.folder().isEmpty() ? RepoPath.TOP : c.folder();
                boolean gone = !c.folder().isEmpty() && !folders.containsKey(folder);
                return new CommitFacts(
                    c.sha(), c.subject(), Days.second(c.date()), c.files(), folder, gone,
                    c.authors());
              })
          .sorted(Comparator.comparingLong(CommitFacts::second).reversed())
          .forEach(c -> out.put(c.number(), c));
      return out;
    }

    private List<Person> people(Collection<CommitFacts> commits) {
      Map<String, Person> out = new HashMap<>();
      for (Author a : scan.authors())
        out.put(a.name(), new Person(a.name(), a.commits(), a.hue()));
      // A scan from before they were counted doesn't list them, only names them.
      for (CommitFacts c : commits)
        for (String who : c.people())
          out.computeIfAbsent(
              who, name -> new Person(name, null, Math.floorMod(name.hashCode(), 360)));
      return out.values().stream()
          .sorted(
              Comparator.comparing(
                      Person::commits, Comparator.nullsLast(Comparator.<Integer>reverseOrder()))
                  .thenComparing(Person::name))
          .toList();
    }

    private Ends ends(Collection<FolderFacts> folders, Collection<CommitFacts> commits) {
      List<FileFacts> full = files.values().stream().filter(f -> !f.isEmpty()).toList();
      return new Ends(
          scale(full, FileFacts::bytes),
          scale(full, FileFacts::lines), scale(folders, FolderFacts::inside),
          scale(folders.stream().filter(f -> !f.isRepo()).toList(), FolderFacts::beside),
          scale(commits, CommitFacts::files), scale(scan.authors(), Author::commits));
    }

    /** From the smallest to the biggest of those that are known. */
    private static <T> Scale scale(Collection<T> all, Function<T, Number> of) {
      return Scale.of(
          all.stream().map(of).filter(Objects::nonNull).mapToDouble(Number::doubleValue));
    }
  }
}
