package io.codecity.core.layout;

/** The way a street runs on the layout plane. */
public enum Axis {
  X,
  Y;

  public Axis other() {
    return this == X ? Y : X;
  }
}
