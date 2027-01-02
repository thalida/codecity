package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.facts.Person;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AuthorShapesTest {
  private static final int SHAPES = 5;

  private static List<Person> people(int many) {
    List<Person> out = new ArrayList<>();
    for (int i = 0; i < many; i++) out.add(new Person("author " + i, 1000 - i, 0));
    return out;
  }

  @Test
  void nobodySharesAShapeWhileOneIsFree() {
    Map<String, Integer> shapes = AuthorShapes.of(people(SHAPES), SHAPES);
    assertEquals(SHAPES, new HashSet<>(shapes.values()).size());
  }

  @Test
  void inABigRepoEveryShapeIsUsedAsOften() {
    Map<String, Integer> shapes = AuthorShapes.of(people(4 * SHAPES), SHAPES);
    for (int s = 0; s < SHAPES; s++) {
      int shape = s;
      assertEquals(4, shapes.values().stream().filter(o -> o == shape).count());
    }
  }

  @Test
  void whoeverMadeTheMostCommitsKeepsTheirOwnEverywhere() {
    Person most = new Person("most", 5000, 0);
    List<Person> all = people(30);
    all.addFirst(most);
    assertEquals(
        AuthorShapes.of(List.of(most), SHAPES).get("most"),
        AuthorShapes.of(all, SHAPES).get("most"));
  }
}
