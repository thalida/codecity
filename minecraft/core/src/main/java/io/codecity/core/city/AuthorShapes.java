package io.codecity.core.city;

import io.codecity.core.scan.Author;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Which shape each author's sparkles have. */
public final class AuthorShapes {
  private AuthorShapes() {}

  /**
   * A shape for everyone, by its place among them. It goes by their name, so it's mostly the same in
   * every repo, and nobody shares one before all are taken. Those with the most commits pick first.
   */
  public static Map<String, Integer> of(Collection<Author> authors, int shapes) {
    Map<String, Integer> out = new HashMap<>();
    Set<Integer> taken = new HashSet<>();
    List<Author> busiest =
        authors.stream()
            .sorted(
                Comparator.comparingInt(Author::commits).reversed().thenComparing(Author::name))
            .toList();
    for (Author a : busiest) {
      if (taken.size() == shapes) taken.clear();
      int shape = own(a.name(), shapes);
      while (!taken.add(shape)) shape = (shape + 1) % shapes;
      out.put(a.name(), shape);
    }
    return out;
  }

  /** The one a name would pick if all were free. */
  public static int own(String name, int shapes) {
    return Math.floorMod(name.hashCode() * 31 + name.length(), shapes);
  }
}
