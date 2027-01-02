package io.codecity.core.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.Scans;
import io.codecity.core.scan.Author;
import io.codecity.core.scan.Commit;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.MediaKind;
import io.codecity.core.settings.SettingsLoader;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FactsTest {
  private static final Eras STYLES = new Eras(List.of(1, 3));

  private static Facts facts(Manifest scan) {
    return Facts.of("a/b", scan, STYLES, SettingsLoader.worldPalette());
  }

  private static Commit commit(String sha, String date, String folder, String... who) {
    return new Commit(sha, date, 2, folder, List.of(who), "Do " + sha);
  }

  @ParameterizedTest
  @CsvSource({"a.WOFF2, FONT", "a.ttf, FONT", "a.zip, DATA"})
  void aBinaryFileIsAFontOrData(String name, Kind kind) {
    FileFacts f = Scans.facts(STYLES, Scans.binary(name, null, null, null)).files().get(name);
    assertEquals(kind, f.kind());
    assertNull(f.lines());
  }

  @Test
  void onlyAPictureHangsInItsOwnShape() {
    var files =
        Scans.facts(
                STYLES, Scans.binary("a.png", MediaKind.IMAGE, 100, 50),
                Scans.binary("a.SVG", MediaKind.IMAGE, 100, 50),
                Scans.binary("a.mp4", MediaKind.VIDEO, 100, 50),
                Scans.binary("b.png", MediaKind.IMAGE, 100, null))
            .files();
    assertEquals(0.5, files.get("a.png").hung());
    assertEquals(Kind.DRAWING, files.get("a.SVG").kind());
    assertEquals(0.5, files.get("a.mp4").shape());
    assertEquals(1, files.get("a.mp4").hung());
    assertEquals(1, files.get("b.png").shape());
    assertNull(files.get("b.png").wide());
  }

  /** Git dates a moved file like a new one, and its card would say so while it looks worn. */
  @Test
  void aMovedFileKeepsTheDaysItWasWorkedOn() {
    FileNode moved = Scans.file("a.c", 10L, 5, "2024-10-03T00:00:00Z", List.of(15000, 14000));
    FileFacts f = facts(Scans.of("2024-10-04T00:00:00Z", List.of(moved), List.of()))
        .files().get("a.c");
    assertEquals(15000, f.work().edited());
    assertEquals(14000, f.created());
  }

  @Test
  void aFileWithoutWeeksHasTheStyleOfItsFolder() {
    var files =
        facts(
                Scans.of(
                    null,
                    List.of(
                        Scans.file("a/new", 1L, 1, null, List.of(100)),
                        Scans.file("a/b/unknown", 1L, 1)),
                    List.of()))
            .files();
    assertNull(files.get("a/b/unknown").work().weeks());
    assertEquals(0, files.get("a/b/unknown").work().style());
    assertEquals(1, Scans.facts(STYLES, Scans.file("a", 1L, 1)).files().get("a").work().style());
  }

  @Test
  void withoutADateTodayIsTheNewestThereIs() {
    FileNode file = Scans.file("a.c", 10L, 5, "2024-10-03T00:00:00Z", List.of());
    Commit late = commit("x", "2024-10-05T00:00:00Z", "");
    assertEquals(1728086400, facts(Scans.of(null, List.of(file), List.of(late))).now());
    assertEquals(1727913600, facts(Scans.of("someday", List.of(file), List.of())).now());
    assertEquals(0, facts(Scans.of(null, List.of(), List.of())).now());
  }

  @Test
  void aCommitKnowsItsFolderAndWhetherThatIsGone() {
    Facts all =
        facts(
            Scans.of(
                "2024-10-04", List.of(Scans.file("a/b/c", 1L, 1)),
                List.of(
                    commit("old", "2024-01-01", ""), commit("new", "2024-03-01", "a/b"),
                    commit("moved", "2024-02-01", "a/gone/deep"), commit("never", null, "a"),
                    commit("gone", "2024-02-02", "gone/b"), commit("bad", "someday", "a"))));
    assertEquals(
        List.of("new", "gone", "moved", "old"), List.copyOf(all.commits().keySet()));
    assertEquals("a/b", all.commits().get("new").folder());
    assertFalse(all.commits().get("new").gone());
    assertTrue(all.commits().get("gone").gone());
    assertTrue(all.commits().get("moved").gone(), "one around it is still there");
    assertEquals(RepoPath.TOP, all.commits().get("old").folder());
    assertFalse(all.commits().get("old").gone());
    assertEquals(277, all.age(all.commits().get("old")));
  }

  @Test
  void everyoneOnACommitIsAPerson() {
    Manifest scan =
        Scans.of(null, List.of(), List.of(commit("x", "2024-03-01", "", "Ada", "Zoë", "Linus")));
    Manifest counted =
        new Manifest(
            scan.tree(), scan.lines(), scan.bytes(), null, scan.commits(),
            List.of(new Author("Ada", 3, 10), new Author("Bob", 9, 20), new Author("Al", 3, 30)));
    List<Person> people = facts(counted).people();
    assertEquals(
        List.of("Bob", "Ada", "Al", "Linus", "Zoë"), people.stream().map(Person::name).toList());
    assertEquals(0, people.getLast().commits());
    assertEquals(3, facts(counted).ends().commits().low(), "those nobody counted don't");
  }
}
