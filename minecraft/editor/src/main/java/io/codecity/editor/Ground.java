package io.codecity.editor;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shows where street level is, to stand and build on. It is a block of the editor's own, so no pack can
 * have it, and it's never taken for part of a building.
 */
final class Ground {
  private static final Identifier ID = Identifier.fromNamespaceAndPath("codecity-editor", "ground");

  static final Block BLOCK =
      new Block(
          BlockBehaviour.Properties.of()
              .setId(ResourceKey.create(Registries.BLOCK, ID))
              .instabreak()
              .noLootTable());

  private Ground() {}

  static void register() {
    Registry.register(BuiltInRegistries.BLOCK, ID, BLOCK);
  }

  /** Whether nobody has built there. */
  static boolean isFree(BlockState b) {
    return b.isAir() || b.is(BLOCK);
  }
}
