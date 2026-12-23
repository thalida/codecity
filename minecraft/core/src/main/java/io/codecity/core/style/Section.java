package io.codecity.core.style;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One floor of one bay of wall, drawn 4 wide. Narrower bays leave out columns. */
public final class Section {
  static final String WALL = "wall";
  static final String VIVID = "vivid";
  static final String PANE = "pane";
  static final Set<String> FROM_BUILDING = Set.of(WALL, VIVID, PANE);
  static final int HEIGHT = 4;
  private static final int WIDTH = 4;

  private final SectionKind kind;
  private final List<String> wall;
  private final List<String> outside;
  private final Map<Character, String> keys;

  Section(SectionKind kind, List<String> wall, List<String> outside, Map<Character, String> keys) {
    int width = kind == SectionKind.CORNER ? 1 : WIDTH;
    for (List<String> layer : List.of(wall, outside)) {
      if (layer.size() != HEIGHT || layer.stream().anyMatch(row -> row.length() != width)) {
        throw new IllegalArgumentException("A " + kind + " must be " + width + " wide: " + layer);
      }
    }
    this.kind = kind;
    this.wall = wall;
    this.outside = outside;
    this.keys = keys;
  }

  SectionKind kind() {
    return kind;
  }

  /** What goes at a spot: {@code out} is 0 for the wall and 1 for what sticks out. Null is air. */
  String role(int along, int up, int out, int width) {
    if (out < 0 || out > 1) return null;
    List<String> layer = out == 0 ? wall : outside;
    char key = layer.get(HEIGHT - 1 - up).charAt(kind == SectionKind.CORNER ? 0 : column(along, width));
    if (key == ' ') return null;
    String role = keys.get(key);
    if (role == null) throw new IllegalStateException("No key for '" + key + "'");
    return role;
  }

  private int column(int along, int width) {
    if (width == 3) return along == 2 ? 3 : along;
    // Two wide keeps a pier and a pane, or only panes where there are no piers to keep.
    if (width == 2 && kind == SectionKind.NARROW) return along + 1;
    return along;
  }

  Set<String> roles() {
    Set<String> used = new HashSet<>();
    for (List<String> layer : List.of(wall, outside)) {
      for (String row : layer) {
        for (char c : row.toCharArray()) if (c != ' ') used.add(keys.get(c));
      }
    }
    return used;
  }

  @Override
  public String toString() {
    return kind + " " + wall;
  }
}
