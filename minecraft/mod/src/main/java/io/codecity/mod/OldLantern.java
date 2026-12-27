package io.codecity.mod;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** A lantern that has burned low, or out. Minecraft's own are always as bright as can be. */
public final class OldLantern extends LanternBlock {
  public static final IntegerProperty LEVEL = BlockStateProperties.LEVEL;

  private static final ResourceKey<Block> KEY =
      ResourceKey.create(Registries.BLOCK, CodeCityMod.id("old_lantern"));

  /** Named after a pack's way to write it, such as codecity:old_lantern[level=6]. */
  public static final Block BLOCK = new OldLantern();

  private OldLantern() {
    super(
        BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)
            .lightLevel(s -> s.getValue(LEVEL))
            .setId(KEY));
    registerDefaultState(defaultBlockState().setValue(LEVEL, 0));
  }

  static void register() {
    Registry.register(BuiltInRegistries.BLOCK, KEY, BLOCK);
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> all) {
    super.createBlockStateDefinition(all);
    all.add(LEVEL);
  }
}
