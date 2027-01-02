package io.codecity.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/** Gives a parity repo a past: who worked on which file when, and types other than source code. */
final class Lived {
  private static final LocalDate SCANNED = LocalDate.of(2027, 1, 1);
  private static final int TODAY = (int) SCANNED.toEpochDay();
  private static final List<String> TYPES = List.of(".py", ".TS", ".md", ".woff2", ".bin", ".svg");
  private static final List<String> PEOPLE = List.of("Ada", "Grace", "Linus", "Margaret", "Zoë");

  private final SplittableRandom random = new SplittableRandom(7);
  private final List<String> folders = new ArrayList<>(List.of("", "", "gone", "gone/deep", "old"));

  private Lived() {}

  static JsonObject in(JsonObject scan) {
    Lived made = new Lived();
    made.folder(scan.getAsJsonObject("tree"), true);
    scan.addProperty("scanned_at", SCANNED + "T09:30:00Z");
    scan.add("commits", made.commits(made.folders.size() * 3));
    JsonArray authors = new JsonArray();
    // The last one is on commits but not on the list, as in a scan that was cut short.
    for (String who : PEOPLE.subList(0, 4)) {
      JsonObject author = new JsonObject();
      author.addProperty("name", who);
      author.addProperty("commits", who.length() * who.length());
      author.addProperty("hue", 60 * who.length());
      authors.add(author);
    }
    scan.getAsJsonObject("stats").add("authors", authors);
    return scan;
  }

  /** Real scans call the top folder ".", and nothing under it starts with its name. */
  private void folder(JsonObject dir, boolean top) {
    String path = dir.get("path").getAsString();
    dir.addProperty("path", top ? "." : path.substring(path.indexOf('/') + 1));
    if (!top) folders.add(dir.get("path").getAsString());
    for (var child : dir.getAsJsonArray("children")) {
      JsonObject c = child.getAsJsonObject();
      if (c.has("children")) folder(c, false);
      else file(c);
    }
  }

  private void file(JsonObject f) {
    String path = f.get("path").getAsString();
    path = path.substring(path.indexOf('/') + 1);
    int kind = random.nextInt(4 * TYPES.size());
    if (kind < TYPES.size()) {
      String type = TYPES.get(kind);
      String before = f.get("extension").getAsString();
      path = path.substring(0, path.length() - before.length()) + type;
      f.addProperty("extension", type);
      f.addProperty("name", path.substring(path.lastIndexOf('/') + 1));
      if (type.equals(".svg")) {
        f.addProperty("mediaKind", "image");
        f.addProperty("media_width", 300);
        f.addProperty("media_height", 40);
      }
      if (type.equals(".woff2") || type.equals(".bin")) {
        f.addProperty("binary", true);
        f.addProperty("lines", 0);
      }
    }
    f.addProperty("path", path);
    switch (random.nextInt(20)) {
      case 0 -> f.add("size", null);
      case 1 -> f.add("lines", null);
      case 2 -> f.addProperty("lines", 0);
      default -> {}
    }
    int missing = random.nextInt(12);
    int old = random.nextInt(1, 4200);
    List<Integer> days = new ArrayList<>();
    // At most 50, some of them twice, as an older server sends them.
    for (int day = old; day >= 0 && days.size() < 50; day -= random.nextInt(1 + old / 4))
      days.addFirst(TODAY - day);
    if (missing > 1) f.addProperty("created", LocalDate.ofEpochDay(days.getLast()) + "T10:00:00Z");
    if (missing > 2)
      f.addProperty("modified", LocalDate.ofEpochDay(days.getFirst()) + "T23:30:00+00:00");
    if (missing > 0) f.addProperty("edits", days.size() - 1);
    if (missing > 3) {
      JsonArray worked = new JsonArray();
      days.forEach(worked::add);
      f.add("worked_on", worked);
    }
  }

  private JsonArray commits(int many) {
    JsonArray all = new JsonArray();
    long second = TODAY * 86400L;
    for (int i = 0; i < many; i++) {
      // Some are made in the same second, and a few have no date or none anyone can read.
      if (random.nextInt(5) > 0) second -= random.nextInt(900_000);
      JsonObject commit = new JsonObject();
      commit.addProperty("sha", String.format("%016x", random.nextLong()));
      if (i % 29 != 28) commit.addProperty("date", java.time.Instant.ofEpochSecond(second) + "");
      if (i % 31 == 30) commit.addProperty("date", "someday");
      if (i % 37 != 36) commit.addProperty("files", random.nextInt(30));
      commit.addProperty("folder", folders.get(random.nextInt(folders.size())));
      commit.addProperty("subject", "Change " + i % 11);
      JsonArray by = new JsonArray();
      int first = random.nextInt(PEOPLE.size());
      for (int n = 0; n <= random.nextInt(3); n++) by.add(PEOPLE.get((first + n) % PEOPLE.size()));
      commit.add("authors", by);
      all.add(commit);
    }
    return all;
  }
}
