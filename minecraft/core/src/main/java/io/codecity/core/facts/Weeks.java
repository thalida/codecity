package io.codecity.core.facts;

import io.codecity.core.scan.FileNode;
import java.util.ArrayList;
import java.util.List;

/**
 * The weeks a file was worked on. Commits soon after each other are one piece of work, so weeks are
 * what counts. The one it was added in is the first.
 *
 * @param many how many there were, or null if nobody knows
 * @param last the last day of work in each that is known, latest first
 */
record Weeks(Integer many, List<Integer> last) {
  private static final int DAYS = 7;

  static Weeks of(FileNode f) {
    List<Integer> last = last(f.workedOn());
    // Without days each commit counts as a week of its own.
    int many = last.isEmpty() && f.edits() != null ? f.edits() + 1 : last.size();
    return new Weeks(f.edits() == null ? null : Integer.valueOf(many), last);
  }

  /**
   * A week starts with the first work after the one before it is over, so a weekend can't make two
   * out of one piece of work.
   */
  private static List<Integer> last(List<Integer> days) {
    List<Integer> out = new ArrayList<>();
    int start = 0;
    for (int day : days.reversed()) {
      if (!out.isEmpty() && day < start + DAYS) out.set(out.size() - 1, day);
      else {
        out.add(day);
        start = day;
      }
    }
    return List.copyOf(out.reversed());
  }
}
