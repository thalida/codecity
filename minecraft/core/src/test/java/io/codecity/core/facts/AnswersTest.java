package io.codecity.core.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.Fixtures;
import io.codecity.core.city.AuthorShapes;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityFactory;
import io.codecity.core.city.CityStreet;
import io.codecity.core.city.FileFacts;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.city.Styles;
import io.codecity.core.city.WearWords;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.pack.Badge;
import io.codecity.core.pack.Eras;
import io.codecity.core.pack.StreetEras;
import io.codecity.core.pack.Timeline;
import io.codecity.core.scan.Author;
import io.codecity.core.scan.ManifestParser;
import io.codecity.core.settings.Scale;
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

  private static final LocalDate TODAY = LocalDate.of(2027, 1, 5);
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
    for (CityBuilding b : city.buildings()) {
      FileFacts f = b.facts();
      say("file", b.path(), b.base(), b.height(), b.color(), b.icon(), b.lot(), f.picture(),
          f.shape());
      work(f.edits(), b.age(), "", f.edited());
      say("", f.contents(), f.dates());
    }
    StreetEras styles = new StreetEras(city.buildings(), ERAS);
    List<StreetPlan> streets = StreetPlan.of(city);
    Scale beside =
        Scale.of(
            city.streets().stream().filter(s -> !s.root()).mapToDouble(CityStreet::files));
    for (StreetPlan p : streets) {
      CityStreet s = p.street();
      say("folder", s.path(), s.name(), s.base(), s.depth(), s.files(), beside.share(s.files()));
      work(
          styles.edits(s.path()), p.facts().age(), FileFacts.AVERAGE, p.facts().usual());
      say("", p.facts().files(), p.facts().contents(), p.facts().dates());
    }
    for (CityTree t : city.trees())
      say("commit", t.commit().sha(), t.x(), t.z(), t.height(), t.width(), t.grown(), t.when(),
          t.seed(), SettingsLoader.trees().share(t.width()), FileFacts.made(t.commit()),
          FileFacts.changed(t.commit().files()), FileFacts.age(t.commit(), TODAY));
    Scale commits = Scale.of(city.authors().stream().mapToDouble(Author::commits));
    Map<String, Integer> shapes = AuthorShapes.of(city.authors(), 12);
    for (Author a : city.authors())
      say("person", a.name(), a.hue(), a.commits(), commits.share(a.commits()),
          shapes.get(a.name()));
    Picks.of(city.buildings(), city.trees(), streets).forEach((what, which) -> say(what, which));
    compare(name);
  }

  /** What a card says about the style and the wear of a file or a folder. */
  private void work(Integer weeks, double wear, String average, Long untouched) {
    Badge style = TIMELINE.badges().get(ERAS.style(weeks));
    say("", weeks, style.at(), 1 - ERAS.part(weeks) / 100, TIMELINE.left(weeks),
        TIMELINE.done(style, weeks), weeks == null ? null : TIMELINE.count(weeks, average),
        wear / 100, WearWords.of(wear).says(), WearWords.percent(wear),
        FileFacts.untouched(untouched, TODAY, average));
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
