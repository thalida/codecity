package io.codecity.core.layout;

/** The side of a building its door is on. North is towards smaller y. */
public enum Facing {
  NORTH,
  SOUTH,
  EAST,
  WEST;

  Facing flip(boolean flipX, boolean flipY) {
    return switch (this) {
      case NORTH -> flipY ? SOUTH : this;
      case SOUTH -> flipY ? NORTH : this;
      case EAST -> flipX ? WEST : this;
      case WEST -> flipX ? EAST : this;
    };
  }
}
