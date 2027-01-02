package io.codecity.core.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.Scans;
import io.codecity.core.facts.Eras;
import io.codecity.core.scan.FileNode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FoldersTest {
  /** The weeks each style starts at. */
  private static final List<Integer> WEEKS = List.of(0, 3, 9);

  private static final Eras STYLES = new Eras(WEEKS);
  private static final Work OUTSIDE = Work.outside(STYLES);

  private static FileFacts since(Long edited, double wear) {
    return file(Work.of(null, OUTSIDE, STYLES, wear, edited, edited));
  }

  private static FileFacts worked(Integer weeks) {
    return file(Work.of(weeks, OUTSIDE, STYLES, 0, null, null));
  }

  private static FileFacts file(Work work) {
    return new FileFacts("a", Kind.TEXT, "x", "red", null, null, null, null, null, work);
  }

  private static Work folder(double outliers, List<FileFacts> files) {
    return Folders.work(files, OUTSIDE, STYLES, outliers);
  }

  /** How worn a street with buildings this worn is, in percent. */
  private static double worn(double outliers, double... percents) {
    return 100
        * folder(outliers, Arrays.stream(percents).mapToObj(p -> since(null, p / 100)).toList())
            .wear();
  }

  @Test
  void aFolderCountsEverythingBelowIt() {
    FileNode[] files =
        Arrays.stream(new String[] {"a/one", "a/b/two", "a/b/three", "a/c/d/four", "top"})
            .map(p -> Scans.file(p, 1L, 1)).toArray(FileNode[]::new);
    var folders = Scans.facts(STYLES, files).folders();
    assertEquals(new FolderFacts("a/b", "b", 2, 2, 0, 2, folders.get("a/b").work()),
        folders.get("a/b"));
    assertEquals(new FolderFacts("a", "a", 1, 4, 3, 1, folders.get("a").work()),
        folders.get("a"));
    FolderFacts top = folders.get(RepoPath.TOP);
    assertEquals(new FolderFacts(".", "a/b", 0, 5, 4, 1, top.work()), top);
    assertEquals(0, folders.get("a/c").beside());
  }

  @Test
  void aStreetIsAsWornAsItsBuildingsAreOnAverage() {
    assertEquals(40, worn(0, 0, 20, 100), 1e-9);
    assertEquals(70, worn(0.25, 70), 1e-9);
  }

  @Test
  void outliersDoNotPullAStreet() {
    assertEquals(10, worn(0.25, 10, 10, 10, 10, 100), 1e-9);
    assertEquals(90, worn(0.25, 0, 90, 90, 90, 90), 1e-9);
  }

  @Test
  void aStreetNeverJumpsWhenOneMoreBuildingIsWorn() {
    double before = 0;
    for (int old = 1; old <= 100; old++) {
      double[] all = new double[100];
      Arrays.fill(all, 100 - old, 100, 90);
      double now = worn(0.25, all);
      assertTrue(now >= before && now - before < 2, old + " worn ones: " + before + " to " + now);
      before = now;
    }
    assertEquals(90, before, 1e-9);
  }

  @Test
  void aStreetWasLeftAloneAsLongAsTheBuildingsThatMakeItWorn() {
    Work street =
        folder(
            0.25,
            List.of(since(900L, 0), since(100L, 0.8), since(300L, 0.9), since(null, 0.95)));
    assertEquals(200L, street.usual());
    assertEquals(900L, street.edited());
    // A street without files looks like the one it's on, but says nothing about its files.
    Work empty = Folders.work(List.of(), street, STYLES, 0.25);
    assertNull(empty.usual());
    assertEquals(street.wear(), empty.wear());
    assertNull(empty.edited());
  }

  /** What a street becomes with this many files of each style. */
  private static int style(int... many) {
    return folder(
            0,
            IntStream.range(0, many.length).boxed()
                .flatMap(s -> Collections.nCopies(many[s], worked(WEEKS.get(s))).stream()).toList())
        .style();
  }

  @Test
  void aStreetGetsItsMostCommonStyle() {
    assertEquals(0, style(5, 1, 1));
    assertEquals(2, style(1, 1, 5));
    assertEquals(0, style(4, 3, 3));
    assertEquals(2, style(3, 0, 3), "the newer of two with as many");
  }

  @Test
  void aStreetWasWorkedOnAsMuchAsItsFilesOfThatStyleOnAverage() {
    List<FileFacts> files = new ArrayList<>();
    for (int weeks : new int[] {3, 3, 7, 7, 8, 0, 900}) files.add(worked(weeks));
    assertEquals(6, folder(0, files).weeks());
  }

  @Test
  void aStreetNobodyCountedForLooksLikeTheOneItLeaves() {
    Work around = folder(0, List.of(worked(9)));
    for (var files : List.of(List.of(worked(null)), List.<FileFacts>of())) {
      Work street = Folders.work(files, around, STYLES, 0);
      assertEquals(around.style(), street.style());
      assertNull(street.weeks());
    }
    Work unknown = folder(0, List.of(worked(null)));
    assertNull(unknown.weeks());
    assertEquals(STYLES.middle(), unknown.style());
  }
}
