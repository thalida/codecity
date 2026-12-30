package io.codecity.core.pack;

/**
 * What a card says about the era of a building or street.
 *
 * @param icon the game's name for the item next to it, or empty for none
 * @param color of its mark, like #d0504a, or empty for that of the bar
 * @param at how many eras come before it
 */
public record Badge(String era, String icon, String color, int at) {
  public Badge {
    if (!color.matches("(#[0-9a-fA-F]{6})?"))
      throw new IllegalArgumentException("A color looks like #d0504a, not " + color);
  }

  /** For what no pack built. */
  public static final Badge NONE = new Badge("", "", "", 0);
}
