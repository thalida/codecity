package io.codecity.core.city;

/** How bright a building is painted, from how worn it looks. */
public enum ColorStep {
  VIVID,
  MUTED,
  FADED;

  public static ColorStep of(WearWords worn) {
    return switch (worn) {
      case FRESH, LIGHT -> VIVID;
      case WORN -> MUTED;
      case OLD -> FADED;
    };
  }
}
