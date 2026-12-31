package io.codecity.mod;

import io.codecity.core.render.BlockRect;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.feline.Cat;

/** The two cats of the lobby, which come with its room. The game keeps neither of these for them. */
final class LobbyCats {
  private static final String ASLEEP = "codecity.asleep";
  private static final String AWAKE = "codecity.awake";
  private static final int WALL = 2;

  private LobbyCats() {}

  /** @param room they live in */
  static void loaded(Cat cat, BlockRect room) {
    if (cat.entityTags().contains(ASLEEP)) cat.setLying(true);
    if (!cat.entityTags().contains(AWAKE)) return;
    int half = Math.min(room.maxX() - room.minX(), room.maxZ() - room.minZ()) / 2;
    int x = (room.minX() + room.maxX()) / 2;
    int z = (room.minZ() + room.maxZ()) / 2;
    cat.setHomeTo(new BlockPos(x, cat.getBlockY(), z), half - WALL);
  }
}
