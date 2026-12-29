package io.codecity.mod;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.render.CityRenderer;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Packs;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A city as blocks: its streets and ground, and the packs' buildings standing on them. */
record CityDrawing(City city, CityRenderer ground, CityBuildings buildings, CityStreets streets) {
  private static final Map<String, BlockState> STATES = new ConcurrentHashMap<>();

  static CityDrawing of(City city, Packs packs, Builder builder, HolderLookup.Provider game) {
    CityBuildings buildings = new CityBuildings(city, packs, builder, CityStreets.gates(city, packs));
    long plain = city.buildings().stream().filter(b -> !buildings.has(b)).count();
    if (plain > 0)
      CodeCityMod.LOG.warn("{} buildings in {} could not be made: no pack has one that fits",
          plain, city.name());
    CityRenderer ground =
        new CityRenderer(
            city, SettingsLoader.worldHalo(), SettingsLoader.plains(),
            CityLand.of(game, city.name().hashCode()), SettingsLoader.trees(),
            b -> !buildings.stands(b));
    return new CityDrawing(city, ground, buildings, new CityStreets(city, packs, builder, buildings));
  }

  /** Called for any chunk, from any thread. The last block given for a spot is the one it gets. */
  void draw(int chunkX, int chunkZ, BiConsumer<BlockPos, BlockState> out) {
    ground.renderChunk(
        chunkX, chunkZ, (x, y, z, block) -> out.accept(new BlockPos(x, y, z), state(block)));
    streets.in(chunkX, chunkZ).forEach(s -> out.accept(s.at(), s.state()));
    for (CityBuilding b : ground.near(chunkX, chunkZ))
      buildings.in(b, chunkX, chunkZ).forEach(s -> out.accept(s.at(), s.state()));
  }

  List<CityPictures.Of> pictures(int chunkX, int chunkZ) {
    return ground.near(chunkX, chunkZ).stream()
        .flatMap(b -> buildings.pictures(b, chunkX, chunkZ).stream())
        .toList();
  }

  static BlockState state(String name) {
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
