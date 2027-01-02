package io.codecity.core.city;

import io.codecity.core.client.RepoAddress;
import io.codecity.core.facts.Facts;
import io.codecity.core.render.BlockRect;
import io.codecity.core.scan.Author;
import io.codecity.core.tree.CityTree;
import java.util.List;

/**
 * Everything needed to draw a city, in blocks from the start of its main street.
 *
 * @param facts what is known about everything that stands in it
 */
public record City(
    String name,
    RepoAddress repo,
    Facts facts,
    List<CityBuilding> buildings,
    List<CityStreet> streets,
    BlockRect plaza,
    BlockRect bounds,
    List<CityTree> trees,
    List<Author> authors) {
  public City {
    // Cities saved before commits had trees are without any.
    if (trees == null) trees = List.of();
    if (authors == null) authors = List.of();
  }

  City with(List<CityTree> planted, List<Author> by) {
    return new City(name, repo, facts, buildings, streets, plaza, bounds, planted, by);
  }

  /** Cities saved before streets had names get them from their folders. */
  public City withStreetNames() {
    if (streets.stream().noneMatch(s -> s.name() == null)) return this;
    List<CityStreet> named =
        streets.stream()
            .map(s -> s.named(s.root() ? name : s.path().substring(s.path().lastIndexOf('/') + 1)))
            .toList();
    return new City(
        name, repo, facts, buildings, named, plaza, bounds, trees, authors);
  }
}
