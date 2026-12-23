package io.codecity.core.layout;

import io.codecity.core.scan.FileNode;

/** A file's building; x and y are its centre. An empty file has 0 floors. */
public record PlacedBuilding(
    FileNode file, double x, double y, double w, double d, double h, int floors, Facing door) {

  public Rect rect() {
    return new Rect(x, y, w, d);
  }
}
