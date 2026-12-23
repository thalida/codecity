package io.codecity.core.style;

/** What stands where a window could be. */
public enum Pane {
  /** CodeCity never puts a window here. */
  NONE,
  /** Bricked or boarded up. */
  MISSING,
  UNLIT,
  LIT,
  LIT_AMBER;

  public boolean isGlass() {
    return this == UNLIT || isLit();
  }

  public boolean isLit() {
    return this == LIT || this == LIT_AMBER;
  }
}
