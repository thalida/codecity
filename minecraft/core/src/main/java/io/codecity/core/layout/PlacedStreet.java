package io.codecity.core.layout;

import io.codecity.core.scan.DirNode;

/** A folder's street; x and y are its centre, and its length runs along the axis. */
public record PlacedStreet(
    DirNode dir,
    double x,
    double y,
    double length,
    double width,
    Axis axis,
    boolean root,
    JoinEnd join) {

  /** Which end meets the parent street. The main street has none. */
  public enum JoinEnd {
    LOW,
    HIGH,
    NONE
  }

  public Rect rect() {
    return axis == Axis.X ? new Rect(x, y, length, width) : new Rect(x, y, width, length);
  }
}
