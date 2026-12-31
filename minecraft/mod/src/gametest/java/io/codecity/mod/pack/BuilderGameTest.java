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

  /** A gap in a thin leg stays closed, or the whole arch over it would be gone too. */
  @GameTest
  public void whatHoldsSomethingUpNeverWearsAway(GameTestHelper t) {
    var stone = Blocks.STONE.defaultBlockState();
    var air = Blocks.AIR.defaultBlockState();
    var whole = new LinkedHashMap<BlockPos, BlockState>();
    for (int y = 0; y < 6; y++) whole.put(new BlockPos(0, y, 0), stone);
    whole.put(new BlockPos(1, 5, 0), stone);
    whole.put(new BlockPos(1, 0, 0), stone);
    var worn = new LinkedHashMap<>(whole);
    for (BlockPos gap : List.of(new BlockPos(0, 2, 0), new BlockPos(0, 3, 0), new BlockPos(1, 0, 0)))
      worn.put(gap, air);
    Held.keep(worn, whole, Set.of());
    Held.drop(worn, Set.of());
    for (int y = 0; y < 6; y++)
      t.assertTrue(worn.get(new BlockPos(0, y, 0)) == stone, "nothing at " + y);
    t.assertTrue(worn.get(new BlockPos(1, 5, 0)) == stone, "the arch is gone");
    t.assertTrue(worn.get(new BlockPos(1, 0, 0)) == air, "closed a gap that nothing rests on");
    t.succeed();
  }

  /** One of two legs would still hold the beam, but the rest of the other would dangle from it. */
  @GameTest
  public void noLegDanglesOverAGap(GameTestHelper t) {
    var stone = Blocks.STONE.defaultBlockState();
    var air = Blocks.AIR.defaultBlockState();
    var whole = new LinkedHashMap<BlockPos, BlockState>();
    for (int y = 0; y < 5; y++)
      for (int x : new int[] {0, 4, 5}) whole.put(new BlockPos(x, y, 0), stone);
    for (int x = 0; x < 6; x++) whole.put(new BlockPos(x, 5, 0), stone);
    whole.put(new BlockPos(2, 4, 0), stone);
    var worn = new LinkedHashMap<>(whole);
    BlockPos thin = new BlockPos(0, 1, 0);
    BlockPos chip = new BlockPos(4, 2, 0);
    BlockPos hangs = new BlockPos(2, 4, 0);
    for (BlockPos gap : List.of(thin, chip, hangs)) worn.put(gap, air);
    Held.keep(worn, whole, Set.of());
    t.assertTrue(worn.get(thin) == stone, "a gap right through a leg");
    t.assertTrue(worn.get(chip) == air, "closed a gap in only a part of a leg");
    t.assertTrue(worn.get(hangs) == air, "put back what only hung there");
    t.succeed();
  }
}
