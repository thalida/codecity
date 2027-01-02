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
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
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
   * @param lines of those that have any
   * @param inside how much folders hold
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
    private final Map<String, Weeks> weeks = new HashMap<>();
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
              weeks.put(f.path(), Weeks.of(f));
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
      Map<String, CommitFacts> commits = commits(folders);
      Map<String, Integer> lately = lately();
      return new Facts(
          repo, now, styles, files, folders, commits, people(commits.values()),
          Picks.of(
              files.values(), commits.values(), folders.values(),
              f -> nodes.get(f.path()).edits(), f -> lately.get(f.path())),
          ends(folders.values(), commits.values()));
    }

    private FileFacts file(FileNode f) {
      String type = f.extension().toLowerCase(Locale.ROOT);
      Kind kind = Kind.of(f, type);
      boolean sized = f.mediaWidth() != null && f.mediaHeight() != null;
      Weeks worked = weeks.get(f.path());
      Long modified = Days.second(f.modified());
      // Git also dates a file when it's only moved, so the days of work on it go first.
      Long edited =
          worked.last().isEmpty()
              ? Days.of(modified) : Long.valueOf(worked.last().getFirst());
      return new FileFacts(
          f.path(), kind, FileIcons.of(f), BuildingColors.color(type, palette), f.size(),
          f.binary() || f.isMedia() ? null : f.lines(), sized ? f.mediaWidth() : null,
          sized ? f.mediaHeight() : null, created(f, worked),
          Work.of(worked.many(), styles, wear(worked, modified), edited, edited));
    }

    /** Moving a file starts it over for git, but it's at least as old as the first work on it. */
    private static Long created(FileNode f, Weeks worked) {
      Long created = Days.of(Days.second(f.created()));
      if (worked.last().isEmpty()) return created;
      long first = worked.last().getLast();
      return created == null ? first : Long.valueOf(Math.min(created, first));
    }

    private double wear(Weeks worked, Long modified) {
      Aging aging = palette.aging();
      List<Integer> days = worked.last();
      if (!days.isEmpty()) {
        int many = worked.many() == null ? 0 : worked.many();
        // Back to the week its building went up in.
        int repairs = Math.max(0, many - styles.from().get(styles.style(many)));
        return Wear.after(days.subList(0, Math.min(days.size(), repairs + 1)), now, aging);
      }
      return modified == null ? SettingsLoader.wornWithoutDate() : Wear.since(modified, now, aging);
    }

    /** In how many weeks someone worked on each of a folder's own files lately, added up. */
    private Map<String, Integer> lately() {
      long from = Days.of(now) - SettingsLoader.freshDays();
      Map<String, Integer> out = new HashMap<>();
      weeks.forEach(
          (path, worked) -> {
            for (int day : worked.last())
              if (day > from) out.merge(RepoPath.above(path), 1, Integer::sum);
          });
      return out;
    }

    private Map<String, CommitFacts> commits(Map<String, FolderFacts> folders) {
      Map<String, CommitFacts> out = new LinkedHashMap<>();
      scan.commits().stream()
          .filter(c -> Days.second(c.date()) != null)
          .map(
              c ->
                  new CommitFacts(
                      c.sha(), c.subject(), Days.second(c.date()), c.files(), c.folder(),
                      home(c.folder(), folders), c.authors()))
          .sorted(Comparator.comparingLong(CommitFacts::second).reversed())
          .forEach(c -> out.put(c.number(), c));
      return out;
    }

    private static String home(String folder, Map<String, FolderFacts> folders) {
      if (folder.isEmpty()) return RepoPath.TOP;
      for (String at = folder; !at.equals(RepoPath.TOP); at = RepoPath.above(at))
        if (folders.containsKey(at)) return at;
      return null;
    }

    private List<Person> people(Collection<CommitFacts> commits) {
      Map<String, Person> out = new HashMap<>();
      for (Author a : scan.authors())
        out.put(a.name(), new Person(a.name(), a.commits(), a.hue()));
      // A scan from before they were counted doesn't list them, only names them.
      for (CommitFacts c : commits)
        for (String who : c.people())
          out.computeIfAbsent(
              who, name -> new Person(name, 0, Math.floorMod(name.hashCode(), 360)));
      return out.values().stream()
          .sorted(
              Comparator.comparingInt(Person::commits).reversed().thenComparing(Person::name))
          .toList();
    }

    private Ends ends(Collection<FolderFacts> folders, Collection<CommitFacts> commits) {
      List<FileFacts> full = files.values().stream().filter(f -> !f.isEmpty()).toList();
      return new Ends(
          Scale.of(full.stream().filter(f -> f.bytes() != null).mapToDouble(FileFacts::bytes)),
          Scale.of(
              nodes.values().stream()
                  .filter(f -> !f.isEmpty() && f.lines() != null && f.lines() > 0)
                  .mapToDouble(FileNode::lines)),
          Scale.of(folders.stream().mapToDouble(FolderFacts::inside)),
          Scale.of(
              folders.stream().filter(f -> !f.isRepo()).mapToDouble(FolderFacts::beside)),
          Scale.of(commits.stream().mapToDouble(CommitFacts::files)),
          Scale.of(scan.authors().stream().mapToDouble(Author::commits)));
    }
  }
}
