package io.codecity.core.style;

import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;

/** Places blocks as seen by someone facing one side of a rectangle: along, up and out. */
record Canvas(BuildingModel model, BlockRect rect, Facing side) {
  int width() {
    return side == Facing.NORTH || side == Facing.SOUTH
        ? rect.maxX() - rect.minX()
        : rect.maxZ() - rect.minZ();
  }

  private int x(int along, int out) {
    return switch (side) {
      case NORTH -> rect.maxX() - 1 - along;
      case SOUTH -> rect.minX() + along;
      case EAST -> rect.maxX() - 1 + out;
      case WEST -> rect.minX() - out;
    };
  }

  private int z(int along, int out) {
    return switch (side) {
      case NORTH -> rect.minZ() - out;
      case SOUTH -> rect.maxZ() - 1 + out;
      case EAST -> rect.maxZ() - 1 - along;
      case WEST -> rect.minZ() + along;
    };
  }

  String get(int along, int y, int out) {
    return model.get(x(along, out), y, z(along, out));
  }

  void set(int along, int y, int out, String block) {
    model.set(x(along, out), y, z(along, out), block == null ? null : turned(block));
  }

  private String turned(String block) {
    if (block.indexOf('{') < 0) return block;
    String[] names =
        switch (side) {
          case NORTH -> new String[] {"north", "south", "east", "west"};
          case SOUTH -> new String[] {"south", "north", "west", "east"};
          case EAST -> new String[] {"east", "west", "south", "north"};
          case WEST -> new String[] {"west", "east", "north", "south"};
        };
    return block
        .replace("{out}", names[0])
        .replace("{in}", names[1])
        .replace("{left}", names[2])
        .replace("{right}", names[3]);
  }
}
