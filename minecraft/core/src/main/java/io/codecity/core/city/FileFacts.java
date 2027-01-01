package io.codecity.core.city;

import io.codecity.core.scan.Commit;
import io.codecity.core.scan.FileNode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What a file's card says about it. Anything null is not known, or means nothing for this file.
 *
 * @param wide how many pixels across a picture or video is
 * @param created the day the file was first saved, counted from 1970
 * @param edited the day of its last edit
 * @param changes how many commits changed it since it was first saved
 * @param edits how many weeks it was worked on, with the one it was first saved
 * @param picture what hangs on its building, never null
 */
public record FileFacts(
    Integer lines, Long size, Integer wide, Integer high, Long created, Long edited,
    Integer changes, Integer edits, Picture picture) {
  public static final FileFacts UNKNOWN =
      new FileFacts(null, null, null, null, null, null, null, null, Picture.NONE);

  private static final long KB = 1024;
  private static final long MB = KB * KB;
  private static final DateTimeFormatter DATE =
      DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

  static FileFacts of(FileNode f) {
    boolean picture = f.mediaWidth() != null && f.mediaHeight() != null;
    return new FileFacts(
        f.binary() || f.isMedia() ? null : f.lines(),
        f.size(),
        picture ? f.mediaWidth() : null,
        picture ? f.mediaHeight() : null,
        created(f),
        edited(f),
        f.changes(),
        f.edits(),
        Picture.of(f));
  }

  /** The last day someone worked on it, as for its wear. Git also dates a file when it's only moved. */
  private static Long edited(FileNode f) {
    List<Integer> days = f.workedOn();
    return days.isEmpty() ? BuildingColors.day(f.modified()) : Long.valueOf(days.getFirst());
  }

  /** Moving a file starts it over for git, but it's at least as old as the first work on it. */
  private static Long created(FileNode f) {
    Long created = BuildingColors.day(f.created());
    List<Integer> days = f.workedOn();
    if (days.isEmpty()) return created;
    long first = days.getLast();
    return created == null ? first : Long.valueOf(Math.min(created, first));
  }

  /** Today, as every other day here: the same one wherever someone plays. */
  public static LocalDate today() {
    return LocalDate.now(ZoneOffset.UTC);
  }

  /** How tall what hangs on its building is, for each block it is wide. */
  public double shape() {
    return picture == Picture.IMAGE && wide != null && high != null
        ? (double) high / Math.max(1, wide)
        : 1;
  }

  /** How much is in it, worded as in the web app. */
  public List<String> contents() {
    List<String> out = new ArrayList<>();
    if (wide != null && high != null) out.add(wide + "×" + high);
    if (lines != null) out.add(count(lines, "line"));
    out.add(size == null ? "size unknown" : bytes(size));
    return out;
  }

  /** When it was last edited, or else first saved. */
  public List<String> dates() {
    return dates(edited, created);
  }

  /** The day of a commit, or nothing if nobody knows. */
  public static String made(Commit c) {
    Long day = BuildingColors.day(c.date());
    return day == null ? "" : DATE.format(LocalDate.ofEpochDay(day));
  }

  /** When a commit was made, in seconds, or null if nobody knows. */
  public static Long moment(Commit c) {
    Instant at = BuildingColors.date(c.date());
    return at == null ? null : at.getEpochSecond();
  }

  /** How long ago a commit was made, in its largest whole unit, or null if nobody knows. */
  public static String age(Commit c, LocalDate today) {
    Long day = BuildingColors.day(c.date());
    if (day == null) return null;
    String ago = ago(day, today);
    return ago == null ? "committed today" : "committed " + ago + " ago";
  }

  static List<String> dates(Long edited, Long created) {
    if (edited != null) return List.of("Edited " + DATE.format(LocalDate.ofEpochDay(edited)));
    return created == null
        ? List.of()
        : List.of("Created " + DATE.format(LocalDate.ofEpochDay(created)));
  }

  /** How long nobody edited it, in the largest whole unit, or null if nobody knows. */
  public static String untouched(Long edited, LocalDate today) {
    if (edited == null) return null;
    String ago = ago(edited, today);
    return ago == null ? "edited today" : "no edits for " + ago;
  }

  /** The same for a street, by the average day of its buildings' last edits. */
  public static String average(Long edited, LocalDate today) {
    if (edited == null) return null;
    String ago = ago(edited, today);
    return ago == null ? "edited today" : "avg " + ago + " without edits";
  }

  /** What a commit did to files. A merge often does nothing to any. */
  public static String changed(int files) {
    return files == 0 ? "no files changed" : "edited " + count(files, "file");
  }

  /** In the largest whole unit, or null for today. */
  private static String ago(long day, LocalDate today) {
    Period p = Period.between(LocalDate.ofEpochDay(day), today);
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
