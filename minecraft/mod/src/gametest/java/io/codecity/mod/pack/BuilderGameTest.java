package io.codecity.mod.pack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;

public class BuilderGameTest {
  @GameTest
  public void everySlabStairAndWallKeepsItsForm(GameTestHelper t) {
    for (Class<? extends Block> form : List.of(SlabBlock.class, StairBlock.class, WallBlock.class))
      for (Block to : List.of(Blocks.ANDESITE, Blocks.SMOOTH_STONE)) {
        String lost =
            BuiltInRegistries.BLOCK.stream()
                .filter(form::isInstance)
                .filter(b -> !form.isInstance(Builder.like(b.defaultBlockState(), to).getBlock()))
                .map(b -> BuiltInRegistries.BLOCK.getKey(b).getPath())
                .collect(Collectors.joining(", "));
        t.assertTrue(lost.isEmpty(), "no longer a " + form.getSimpleName() + ": " + lost);
      }
    Block slab = Builder.like(Blocks.OAK_SLAB.defaultBlockState(), Blocks.SMOOTH_STONE).getBlock();
    t.assertTrue(slab == Blocks.SMOOTH_STONE_SLAB, "smooth stone has a slab of its own");
    t.succeed();
  }

  @GameTest
  public void slimPostsCanTakeEachOthersPlace(GameTestHelper t) {
    List<Block> slim = List.of(Blocks.STONE_BRICK_WALL, Blocks.DARK_OAK_FENCE, Blocks.IRON_BARS);
    for (Block from : slim)
      for (Block to : slim) {
        Block is = Builder.like(from.defaultBlockState(), to).getBlock();
        t.assertTrue(is == to, "asked for " + to + " instead of " + from + ", got " + is);
      }
    t.succeed();
  }

  @GameTest
  public void aPackCanSayHowBrightALightIs(GameTestHelper t) {
    for (int level = 0; level <= 15; level++) {
      int is =
          Builder.with(Blocks.LIGHT.defaultBlockState(), "light[level=" + level + "]")
              .getLightEmission();
      t.assertTrue(is == level, "asked for " + level + ", got " + is);
    }
    t.succeed();
  }

  /** Measured while a city is made, where a failure takes the whole game down. */
  @GameTest
  public void aBuildingWithABlockPastItsEdgeStillLoads(GameTestHelper t) throws IOException {
    BlockPos in = new BlockPos(0, 0, 0);
    var stone = Blocks.STONE.defaultBlockState();
    var drawn = new LinkedHashMap<BlockPos, BlockState>();
    for (BlockPos p : List.of(in, in.west(), in.north(), in.above(2), in.east(2)))
      drawn.put(p, stone);
    Path file = Files.createTempFile("building", ".nbt");
    new Building(new Vec3i(2, 2, 2), 0, drawn, Map.of(), new CompoundTag()).write(file);
    var all = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    Building read = Building.read(file, all);
    Files.delete(file);
    t.assertTrue(read.blocks().keySet().equals(Set.of(in)), "kept " + read.blocks().keySet());
    t.assertTrue(read.bulk().across()[0][0] == 1, "measured wrong");
    t.succeed();
  }
}
