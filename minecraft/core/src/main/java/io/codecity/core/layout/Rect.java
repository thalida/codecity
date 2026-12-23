package io.codecity.core.layout;

/** A rectangle on the layout plane: x and y are its centre, w and d its full size. */
public record Rect(double x, double y, double w, double d) {
  Rect flip(boolean flipX, boolean flipY) {
    return new Rect(flipX ? -x : x, flipY ? -y : y, w, d);
  }
}
