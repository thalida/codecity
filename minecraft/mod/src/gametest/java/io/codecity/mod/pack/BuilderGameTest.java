package io.codecity.mod.pack;

import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;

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
  public void aPackCanSayHowBrightALightIs(GameTestHelper t) {
    for (int level = 0; level <= 15; level++) {
      int is =
          Builder.with(Blocks.LIGHT.defaultBlockState(), "light[level=" + level + "]")
              .getLightEmission();
      t.assertTrue(is == level, "asked for " + level + ", got " + is);
    }
    t.succeed();
  }
}
