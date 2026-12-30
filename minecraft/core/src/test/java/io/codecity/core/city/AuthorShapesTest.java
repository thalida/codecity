package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.codecity.core.scan.Author;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AuthorShapesTest {
  private static final int SHAPES = 5;

  private static List<Author> authors(int many) {
    List<Author> out = new ArrayList<>();
    for (int i = 0; i < many; i++) out.add(new Author("author " + i, 1000 - i, 0));
    return out;
  }

  @Test
  void nobodySharesAShapeWhileOneIsFree() {
    Map<String, Integer> shapes = AuthorShapes.of(authors(SHAPES), SHAPES);
    assertEquals(SHAPES, new HashSet<>(shapes.values()).size());
  }

  @Test
  void inABigRepoEveryShapeIsUsedAsOften() {
    Map<String, Integer> shapes = AuthorShapes.of(authors(4 * SHAPES), SHAPES);
    for (int s = 0; s < SHAPES; s++) {
      int shape = s;
      assertEquals(4, shapes.values().stream().filter(o -> o == shape).count());
    }
  }

  @Test
  void whoeverMadeTheMostCommitsKeepsTheirOwnEverywhere() {
    Author most = new Author("most", 5000, 0);
    List<Author> all = authors(30);
    all.add(most);
    assertEquals(
        AuthorShapes.of(List.of(most), SHAPES).get("most"),
        AuthorShapes.of(all, SHAPES).get("most"));
  }
}
