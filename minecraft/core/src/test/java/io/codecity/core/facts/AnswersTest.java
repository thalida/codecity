package io.codecity.core.facts;

import io.codecity.core.Fixtures;
import io.codecity.core.Written;
import io.codecity.core.city.AuthorShapes;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityFactory;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.city.Styles;
import io.codecity.core.city.WearWords;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.pack.Badge;
import io.codecity.core.pack.Timeline;
import io.codecity.core.scan.ManifestParser;
import io.codecity.core.settings.AllayLook;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.tree.CityTree;
import java.io.StringReader;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;

/**
 * Everything a city says and shows about its repo, written down for each file, folder, commit and
 * person.
 */
class AnswersTest {
  @SuppressWarnings("unused") // read by @FieldSource
  static final List<String> CASES =
      List.of("one-file", "edge-files", "names", "weighted-200", "nested-600");

  private static final Eras ERAS = Eras.spaced(5, 12);
  private static final Timeline TIMELINE =
      new Timeline(
          IntStream.range(0, 5).mapToObj(i -> new Badge("Style " + i, "", "", i)).toList(), ERAS);

  private final Written says = new Written();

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
      FileFacts f = city.file(b);
      says.say("file", b.path(), b.base(), b.height(), f.color(), f.icon(), f.kind() == Kind.EMPTY,
          hangs(f.kind()), f.hung());
      work(f.work(), facts.today(), "");
      says.say("", Says.contents(f), Says.date(f));
    }
    for (StreetPlan p : StreetPlan.of(city)) {
      FolderFacts f = city.folder(p.street());
      says.say("folder", f.path(), f.name(), p.street().base(), f.depth(), f.beside(),
          facts.ends().beside().share(f.beside()));
      work(f.work(), facts.today(), Says.AVERAGE);
      says.say("", f.inside(), Says.contents(f), Says.dates(f));
    }
    for (CityTree t : city.trees()) {
      CommitFacts c = city.commit(t);
      says.say("commit", c.number(), t.x(), t.z(), t.height(), t.width(), t.grown(), t.when(),
          t.seed(), facts.ends().changed().share(c.files()), Says.made(c), Says.changed(c),
          Says.age(c, facts.today()));
    }
    Map<String, Integer> shapes =
        AuthorShapes.of(facts.people(), 12);
    AllayLook allays = SettingsLoader.allays();
    for (Person p : facts.people())
      says.say("person", p.name(), p.hue(), p.commits(), facts.ends().commits().share(p.commits()),
          allays.size(facts.ends().commits().share(p.commits())),
          shapes.get(p.name()));
    facts.landmarks().forEach((what, which) -> says.say(what, which));
    says.compare(name);
  }

  private static String hangs(Kind kind) {
    return switch (kind) {
      case TEXT, EMPTY -> "NONE";
      case IMAGE -> "IMAGE";
      case FONT -> "LETTER";
      case VIDEO, DATA -> "BYTES";
    };
  }

  /** What a card says about the style and the wear of a file or a folder. */
  private void work(Work w, long today, String average) {
    says.say("", w.weeks(), w.style(), w.part(), w.left(), TIMELINE.done(w),
        Says.weeks(w, ERAS, average), w.wear(), WearWords.of(w.wear()).says(),
        WearWords.percent(w.wear()), Says.untouched(w, today, average));
  }
}
