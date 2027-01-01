package io.codecity.core.tree;

/** A spot in the world, or a way from one to another, in blocks. */
public record Place(double x, double y, double z) {
  /** This one and so many times another, added up. */
  public Place plus(Place o, double times) {
    return new Place(x + o.x * times, y + o.y * times, z + o.z * times);
  }

  public Place times(double by) {
    return new Place(x * by, y * by, z * by);
  }

  public Place minus(Place o) {
    return plus(o, -1);
  }

  public double dot(Place o) {
    return x * o.x + y * o.y + z * o.z;
  }

  public double length() {
    return Math.sqrt(dot(this));
  }

  /** How alike two directions are, from -1 to 1. */
  double along(Place o) {
    double both = length() * o.length();
    return both == 0 ? 0 : dot(o) / both;
  }

  Place towards(Place o, double by) {
    return plus(o.minus(this), by);
  }
}
