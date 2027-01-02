package io.codecity.core.facts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.Fixtures;
import io.codecity.core.city.City;
import io.codecity.core.city.CityFactory;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.city.Styles;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.scan.ManifestParser;
import io.codecity.core.settings.SettingsLoader;
import java.io.StringReader;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PicksTest {
  private static final String TIES =
      """
      {"tree": {"name": "root", "type": "directory", "path": "root", "children_count": 4,
        "descendants_count": 4, "children": [%s, %s, %s, %s]},
       "commits": [%s, %s, %s]}
      """
          .formatted(
              file("a-new", 1, 2020, 2023), file("b-old", 9, 2020, 2021),
              file("d-new", 9, 2022, 2023), file("c-new", 9, 2022, 2023),
              commit("a", 2021), commit("c", 2023), commit("b", 2023));

  private static String file(String name, int lines, int created, int edited) {
    return """
        {"name": "%1$s.txt", "type": "file", "path": "root/%1$s.txt", "extension": ".txt",
         "size": %2$d, "lines": %2$d, "created": "%3$d-01-01T00:00:00Z",
         "modified": "%4$d-01-01T00:00:00Z"}"""
        .formatted(name, lines, created, edited);
  }

  private static String commit(String subject, int year) {
    return """
        {"sha": "%1$s", "date": "%2$d-01-01T00:00:00Z", "files": 3, "subject": "%1$s",
         "authors": ["Someone"]}"""
        .formatted(subject, year);
  }

  /** The old go to what was left alone the longest, all others to what was edited last. */
  @Test
  void whoeverWasLeftAloneOrEditedLastWinsATie() throws Exception {
    City city =
        CityFactory.build(
            new RepoAddress("https://github.com/a/b", null),
            ManifestParser.parse(new StringReader(TIES)), SettingsLoader.worldLayout(),
            Fixtures.START, SettingsLoader.paletteDefaults(), SettingsLoader.trees(), Styles.NONE);
    assertEquals(
        Map.of(
            Landmark.OLDEST, "root/b-old.txt", Landmark.LONGEST, "root/c-new.txt",
            Landmark.BIGGEST_FILE, "root/c-new.txt", Landmark.LATEST, "root/a-new.txt",
            Landmark.FIRST_COMMIT, "a", Landmark.LAST_COMMIT, "b", Landmark.BIGGEST_COMMIT, "b",
            Landmark.BIGGEST_FOLDER, "root"),
        Picks.of(city.buildings(), city.trees(), StreetPlan.of(city)));
  }
}
