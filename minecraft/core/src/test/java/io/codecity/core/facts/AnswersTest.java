package io.codecity.core.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.Fixtures;
import io.codecity.core.city.AuthorShapes;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityFactory;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.city.Styles;
import io.codecity.core.city.WearWords;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.pack.Badge;
import io.codecity.core.pack.Eras;
import io.codecity.core.pack.Timeline;
import io.codecity.core.scan.Author;
import io.codecity.core.scan.ManifestParser;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.tree.CityTree;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

/**
 * Everything a city says and shows about its repo, written down for each file, folder, commit and
 * person. When an answer changes on purpose, copy what the failed test wrote over the old one.
 */
class AnswersTest {
  @SuppressWarnings("unused") // read by @FieldSource
  static final List<String> CASES =
      List.of("one-file", "edge-files", "names", "weighted-200", "nested-600");

  private static final long TODAY = LocalDate.of(2027, 1, 5).toEpochDay();
  private static final Eras ERAS = Eras.spaced(5, 12);
  private static final Timeline TIMELINE =
      new Timeline(
          IntStream.range(0, 5).mapToObj(i -> new Badge("Style " + i, "", "", i)).toList(), ERAS);

  private final List<String> says = new ArrayList<>();

  private void say(Object... parts) {
    List<String> out = new ArrayList<>();
    for (Object p : parts)
      out.add(p instanceof Double d ? String.format(Locale.ROOT, "%.6f", d) : "" + p);
    says.add(String.join(" | ", out));
  }

  @ParameterizedTest
  @FieldSource("CASES")
  void nothingIsSaidDifferently(String name) throws Exception {
    City city =
        CityFactory.build(
            new RepoAddress("https://github.com/a/" + name, null),
            ManifestParser.parse(new StringReader(Fixtures.lived(name).toString())),
            SettingsLoader.worldLayout(), SettingsLoader.worldPlaza(),
            SettingsLoader.worldPalette(), SettingsLoader.trees(),
            new Styles(ERAS, c -> Map.of()));
    Facts facts = city.facts();
    for (CityBuilding b : city.buildings()) {
      FileFacts f = facts.files().get(b.path());
      say("file", b.path(), b.base(), b.height(), f.color(), f.icon(), f.kind() == Kind.EMPTY,
          hangs(f.kind()), f.hung());
      work(f.work(), "");
      say("", Says.contents(f), Says.dates(f));
    }
    for (StreetPlan p : StreetPlan.of(city)) {
      FolderFacts f = facts.folders().get(p.street().path());
      say("folder", f.path(), f.name(), p.street().base(), f.depth(), f.beside(),
          facts.ends().beside().share(f.beside()));
      work(f.work(), Says.AVERAGE);
      say("", f.files(), Says.contents(f), Says.dates(f.work()));
    }
    Map<String, CommitFacts> commits = new HashMap<>();
    facts.commits().forEach(c -> commits.put(c.number(), c));
    for (CityTree t : city.trees()) {
      CommitFacts c = commits.get(t.commit().sha());
      say("commit", c.number(), t.x(), t.z(), t.height(), t.width(), t.grown(), t.when(),
          t.seed(), facts.ends().changed().share(c.files()), Says.made(c), Says.changed(c),
          Says.age(c, TODAY));
    }
    Map<String, Integer> shapes =
        AuthorShapes.of(
            facts.people().stream().map(p -> new Author(p.name(), p.commits(), p.hue())).toList(),
            12);
    for (Person p : facts.people())
      say("person", p.name(), p.hue(), p.commits(), facts.ends().commits().share(p.commits()),
          shapes.get(p.name()));
    facts.landmarks().forEach((what, which) -> say(what, which));
    compare(name);
  }

  private static String hangs(Kind kind) {
    return switch (kind) {
      case TEXT, EMPTY, DRAWING -> "NONE";
      case IMAGE -> "IMAGE";
      case FONT -> "LETTER";
      case VIDEO, DATA -> "BYTES";
    };
  }

  /** What a card says about the style and the wear of a file or a folder. */
  private void work(Work w, String average) {
    Badge style = TIMELINE.badges().get(w.style());
    say("", w.weeks(), w.style(), w.part(), w.left(), TIMELINE.done(style, w.weeks()),
        Says.weeks(w, ERAS, average), w.wear(), WearWords.of(100 * w.wear()).says(),
        WearWords.percent(100 * w.wear()), Says.untouched(w, TODAY, average));
  }

  private void compare(String name) throws IOException {
    String now = String.join("\n", says) + "\n";
    String before;
    try (var in = AnswersTest.class.getResourceAsStream("/answers/" + name + ".txt")) {
      before = in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    if (now.equals(before)) return;
    Path out = Path.of("build", "answers", name + ".txt");
    Files.createDirectories(out.getParent());
    Files.writeString(out, now);
    List<String> was = before.lines().toList();
    for (int i = 0; i < was.size(); i++)
      assertEquals(was.get(i), i < says.size() ? says.get(i) : "", "All of it is in " + out);
    assertEquals(was.size(), says.size(), "All of it is in " + out);
  }
}
