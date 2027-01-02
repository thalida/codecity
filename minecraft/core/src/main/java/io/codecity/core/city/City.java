package io.codecity.core.city;

import io.codecity.core.client.RepoAddress;
import io.codecity.core.facts.CommitFacts;
import io.codecity.core.facts.Facts;
import io.codecity.core.facts.FileFacts;
import io.codecity.core.facts.FolderFacts;
import io.codecity.core.render.BlockRect;
import io.codecity.core.tree.CityTree;
import java.util.List;

/**
 * Where everything in a city is, in blocks from the start of its main street.
 *
 * @param facts what is known about it. Everything that stands somewhere only says what it is of
 */
public record City(
    RepoAddress repo,
    Facts facts,
    List<CityBuilding> buildings,
    List<CityStreet> streets,
    BlockRect plaza,
    BlockRect bounds,
    List<CityTree> trees) {
  City with(List<CityTree> planted) {
    return new City(repo, facts, buildings, streets, plaza, bounds, planted);
  }

  public String name() {
    return facts.repo();
  }

  /** What everything by chance in it goes by, so a repo always gets the same city. */
  public long seed() {
    return name().hashCode();
  }

  public FileFacts file(CityBuilding b) {
    return facts.files().get(b.path());
  }

  public FolderFacts folder(CityStreet s) {
    return facts.folders().get(s.path());
  }

  public CommitFacts commit(CityTree t) {
    return facts.commits().get(t.commit());
  }
}
