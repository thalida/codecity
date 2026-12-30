package io.codecity.core.pack;

/**
 * What a card says about the era of a building or street.
 *
 * @param icon the game's name for the item next to it, or empty for none
 */
public record Badge(String era, String icon) {
  /** For what no pack built. */
  public static final Badge NONE = new Badge("", "");
}
