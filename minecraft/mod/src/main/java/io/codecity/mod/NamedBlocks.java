package io.codecity.mod;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Minecraft's blocks by the names that cities and settings have for them. */
public final class NamedBlocks {
  private static final Map<String, BlockState> STATES = new ConcurrentHashMap<>();

  private NamedBlocks() {}

  public static BlockState state(String name) {
    return STATES.computeIfAbsent(
        name,
        n ->
            parse(n)
                // Not every block has the state a tree asks for, such as one that isn't leaves.
                .or(() -> parse(n.replaceAll("\\[.*", "")))
                .orElseGet(
                    () -> {
                      CodeCityMod.LOG.error("No block called {}; using stone", n);
                      return Blocks.STONE.defaultBlockState();
                    }));
  }

  /** Reads names like {@code minecraft:oak_stairs[facing=north]}. */
  private static Optional<BlockState> parse(String name) {
    try {
      return Optional.of(
          BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, name, false).blockState());
    } catch (CommandSyntaxException e) {
      return Optional.empty();
    }
  }
}
