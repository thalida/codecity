package io.codecity.core.scan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.Fixtures;
import java.io.StringReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ManifestParserTest {
  private static Manifest parse(String json) throws ManifestFormatException {
    return ManifestParser.parse(new StringReader(json));
  }

  /** A one-file repo whose file carries the given extra properties. */
  private static FileNode file(String extra) throws ManifestFormatException {
    String json =
        """
        {"tree": {"name": "r", "path": "r", "type": "directory", "children": [
          {"name": "f.c", "path": "r/f.c", "type": "file", "extension": ".c"%s}]}}"""
            .formatted(extra.isEmpty() ? "" : ", " + extra);
    return assertInstanceOf(FileNode.class, parse(json).tree().children().getFirst());
  }

  @Test
  void readsTheTree() {
    Manifest m = Fixtures.manifest("one-file");
    assertEquals(1, m.tree().children().size());
    FileNode f = assertInstanceOf(FileNode.class, m.tree().children().getFirst());
    assertEquals("root/f00000.c", f.path());
    assertEquals(".c", f.extension());
    assertEquals(9658L, f.size());
    assertEquals(558, f.lines());
    assertEquals(new RangeStat(558, 558), m.lines());
    assertEquals(new RangeStat(9658, 9658), m.bytes());
  }

  @Test
  void readsEverythingAboutAFile() throws Exception {
    FileNode f =
        file(
            """
            "size": 7, "lines": 0, "binary": true, "mediaKind": "video", "media_width": 16,
            "media_height": 9, "created": "2026-01-02T03:04:05Z", "modified": "2026-02-03T04:05:06Z"
            """);
    assertEquals(MediaKind.VIDEO, f.mediaKind());
    assertEquals(16, f.mediaWidth());
    assertEquals(9, f.mediaHeight());
    assertEquals("2026-01-02T03:04:05Z", f.created());
    assertEquals("2026-02-03T04:05:06Z", f.modified());
    assertTrue(f.isMedia());
    assertFalse(f.isData());
  }

  @ParameterizedTest
  @CsvSource({
    // Added, and then edited again and again within a week.
    "3, '9, 9, 9, 9', 1, 9",
    "3, '15, 12, 9, 9', 1, 15",
    "3, '30, 16, 15, 9', 3, '30, 16, 15'",
    "0, '9', 1, 9",
    // Daily work is a new week every seventh day.
    "14, '14, 13, 12, 11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0', 3, '14, 13, 6'",
    // Nothing says when.
    "7, '', 8, ''",
  })
  void countsEditsInOneWeekOnce(int edits, String days, int counted, String last)
      throws Exception {
    FileNode f = file("\"edits\": %d, \"worked_on\": [%s]".formatted(edits, days));
    assertEquals(counted, f.edits());
    assertEquals("[" + last + "]", f.workedOn().toString());
  }

  @Test
  void readsScanFacts() throws Exception {
    Manifest m =
        parse(
            """
            {"scanned_at": "2026-12-23T00:00:00Z", "content_signature": "abc",
             "tree": {"name": "r", "path": "r", "type": "directory"}}""");
    assertEquals("2026-12-23T00:00:00Z", m.scannedAt());
    assertEquals("abc", m.contentSignature());
    assertEquals(0, m.tree().children().size());
  }

  @Test
  void keepsNullSizeUnknown() throws Exception {
    FileNode f = file("\"size\": null, \"lines\": null");
    assertNull(f.size());
    assertNull(f.lines());
    assertFalse(f.isEmpty());
  }

  @Test
  void zeroBytesIsEmptyEvenForMedia() throws Exception {
    assertTrue(file("\"size\": 0, \"lines\": 0, \"mediaKind\": \"image\"").isEmpty());
  }

  @Test
  void zeroLinesTextIsEmpty() throws Exception {
    assertTrue(file("\"size\": 5, \"lines\": 0, \"binary\": false").isEmpty());
    FileNode binary = file("\"size\": 5, \"lines\": 0, \"binary\": true");
    assertFalse(binary.isEmpty());
    assertTrue(binary.isData());
  }

  @Test
  void missingOptionalFields() throws Exception {
    FileNode f = file("");
    assertNull(f.created());
    assertNull(f.modified());
    assertNull(f.mediaKind());
    assertFalse(f.binary());
  }

  @Test
  void missingStatsUseSafeRange() throws Exception {
    String tree = "\"tree\": {\"name\": \"r\", \"path\": \"r\", \"type\": \"directory\"}";
    RangeStat safe = new RangeStat(1, 1);
    assertEquals(safe, parse("{" + tree + "}").lines());
    Manifest zeros =
        parse(
            "{" + tree + ", \"stats\": {\"lineCountRange\": {\"min\": 0, \"max\": 0}, "
                + "\"byteSizeRange\": null}}");
    assertEquals(safe, zeros.lines());
    assertEquals(safe, zeros.bytes());
  }

  @Test
  void widthCountFallsBack() {
    assertEquals(3, new DirNode("d", "d", java.util.List.of(), 0, 3).widthCount());
    assertEquals(9, new DirNode("d", "d", java.util.List.of(), 9, 3).widthCount());
  }

  @Test
  void countsFilesNotFolders() {
    assertEquals(600, Fixtures.manifest("nested-600").tree().fileCount());
  }

  @Test
  void ignoresUnknownFields() throws Exception {
    Manifest m =
        parse(
            """
            {"brandNew": {"a": [1, {}]}, "tree": {"brandNew": {}, "name": "r", "path": "r",
             "type": "directory", "children": [{"brandNew": [[]], "name": "f", "path": "r/f",
             "type": "file", "extension": ""}]}, "stats": {"brandNew": {}}}""");
    assertEquals(1, m.tree().children().size());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "[]",
        "{}",
        "{\"tree\": 5}",
        "{\"tree\": null}",
        "{\"tree\": {\"name\": \"r\", \"path\": \"r\", \"type\": \"file\"}}",
        "{\"tree\": {\"name\": \"r\", \"type\": \"directory\"}}",
        "{\"tree\": {\"name\": \"r\", \"path\": \"r\", \"type\": \"directory\", \"children\": [3]}}",
        "{\"tree\": {\"name\": \"r\", \"path\": \"r\", \"type\": \"directory\", \"children\": [",
        "{\"tree\": {\"name\": \"r\", \"path\": \"r\", \"type\": \"directory\", "
            + "\"descendants_count\": \"many\"}}",
      })
  void rejectsNonsense(String json) {
    assertThrows(ManifestFormatException.class, () -> parse(json));
  }

  @Test
  void deepTreesDoNotOverflow() throws Exception {
    int depth = 2_000;
    String open = "{\"name\": \"d\", \"path\": \"d\", \"type\": \"directory\", \"children\": [";
    Manifest m = parse("{\"tree\": " + open.repeat(depth) + "]}".repeat(depth) + "}");
    int seen = 1;
    for (DirNode d = m.tree(); !d.children().isEmpty(); d = (DirNode) d.children().getFirst()) seen++;
    assertEquals(depth, seen);
    assertEquals(0, m.tree().fileCount());
  }
}
