package io.codecity.core.facts;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** How cards and maps word what is known. Days are counted from 1970. */
public final class Says {
  /** Goes before a number that is the average of many files. */
  public static final String AVERAGE = "avg ";

  private static final long KB = 1024;
  private static final long MB = KB * KB;
  private static final DateTimeFormatter DATE =
      DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

  private Says() {}

  /** What cards count from: today, and not yet the day the city is as old as. */
  public static long today() {
    return LocalDate.now(ZoneOffset.UTC).toEpochDay();
  }

  /** Where something is, from the top of the repo. */
  public static String place(String folder) {
    return "/" + (folder.equals(RepoPath.TOP) ? "" : folder);
  }

  /** How much is in a file, worded as in the web app. */
  public static List<String> contents(FileFacts f) {
    List<String> out = new ArrayList<>();
    if (f.wide() != null) out.add(f.wide() + "×" + f.high());
    if (f.lines() != null) out.add(count(f.lines(), "line"));
    out.add(f.bytes() == null ? "size unknown" : bytes(f.bytes()));
    return out;
  }

  public static List<String> contents(FolderFacts f) {
    List<String> out = new ArrayList<>();
    out.add(count(f.files(), "file"));
    if (f.folders() > 0) out.add(count(f.folders(), "folder"));
    return out;
  }

  /** When a file was last edited, or else first saved. */
  public static List<String> dates(FileFacts f) {
    return f.work().edited() == null ? day("Created ", f.created()) : dates(f.work());
  }

  /** When something was last edited. */
  public static List<String> dates(Work w) {
    return day("Edited ", w.edited());
  }

  private static List<String> day(String what, Long day) {
    return Stream.ofNullable(day).map(d -> what + day(d)).toList();
  }

  private static String day(long day) {
    return DATE.format(LocalDate.ofEpochDay(day));
  }

  /** The day of a commit. */
  public static String made(CommitFacts c) {
    return day(c.day());
  }

  /** How long ago a commit was made, in its largest whole unit. */
  public static String age(CommitFacts c, long today) {
    String ago = ago(c.day(), today);
    return ago == null ? "committed today" : "committed " + ago + " ago";
  }

  /** What a commit did to files. A merge often does nothing to any. */
  public static String changed(CommitFacts c) {
    return c.files() == 0 ? "no files changed" : "edited " + count(c.files(), "file");
  }

  /**
   * How long nobody edited something, in the largest whole unit, or null if nobody knows.
   *
   * @param average what goes before the number if it is the average of many files, or nothing
   */
  public static String untouched(Work w, long today, String average) {
    if (w.usual() == null) return null;
    String ago = ago(w.usual(), today);
    return ago == null ? "edited today" : "no edits for " + average + ago;
  }

  /**
   * In how many weeks something was edited, or null if nobody knows. In the last style more change
   * nothing, so only what that takes.
   *
   * @param average what goes before the number if it is the average of many files, or nothing
   */
  public static String weeks(Work w, Eras styles, String average) {
    if (w.weeks() == null) return null;
    int last = styles.from().getLast();
    boolean most = last > 0 && w.weeks() >= last;
    return "edited across " + average + (most ? last + "+ weeks" : count(w.weeks(), "week"));
  }

  /** In the largest whole unit, or null for today. */
  private static String ago(long day, long today) {
    Period p = Period.between(LocalDate.ofEpochDay(day), LocalDate.ofEpochDay(today));
    if (p.getYears() > 0) return count(p.getYears(), "year");
    if (p.getMonths() > 0) return count(p.getMonths(), "month");
    return p.getDays() > 0 ? count(p.getDays(), "day") : null;
  }

  public static String count(int n, String what) {
    return String.format(Locale.ENGLISH, "%,d %s%s", n, what, n == 1 ? "" : "s");
  }

  private static String bytes(long n) {
    if (n < KB) return n + " B";
    boolean small = n < MB;
    double shown = (double) n / (small ? KB : MB);
    return String.format(Locale.ENGLISH, "%.1f %s", shown, small ? "KB" : "MB");
  }
}
