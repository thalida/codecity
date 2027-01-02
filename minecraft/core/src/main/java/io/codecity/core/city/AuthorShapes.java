package io.codecity.core.city;

import io.codecity.core.facts.Person;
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
   * every repo, and nobody shares one before all are taken. They pick in this order, those with
   * the most commits first.
   */
  public static Map<String, Integer> of(List<Person> people, int shapes) {
    Map<String, Integer> out = new HashMap<>();
    Set<Integer> taken = new HashSet<>();
    for (Person p : people) {
      if (taken.size() == shapes) taken.clear();
      int shape = own(p.name(), shapes);
      while (!taken.add(shape)) shape = (shape + 1) % shapes;
      out.put(p.name(), shape);
    }
    return out;
  }

  /** The one a name would pick if all were free. */
  private static int own(String name, int shapes) {
    return Math.floorMod(name.hashCode() * 31 + name.length(), shapes);
  }
}
