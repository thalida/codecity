package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.Lobby;
import io.codecity.core.pack.Timeline;
import io.codecity.core.render.CityRenderer;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Packs;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.block.state.BlockState;

/** A city as blocks: its streets and ground, and the packs' buildings standing on them. */
record CityDrawing(City city, CityRenderer ground, CityBuildings buildings, CityStreets streets,
    Portals portals, Timeline eras) {
  static CityDrawing of(City city, Packs packs, Builder builder, HolderLookup.Provider game) {
    CityBuildings buildings = new CityBuildings(city, packs, builder, CityStreets.gates(city, packs));
    long plain = city.buildings().stream().filter(b -> !buildings.has(b)).count();
    if (plain > 0)
      CodeCityMod.LOG.warn("{} buildings in {} could not be made: no pack has one that fits",
          plain, city.name());
    CityStreets streets = new CityStreets(city, packs, builder, buildings);
    return new CityDrawing(
        city, ground(city, buildings, game), buildings, streets, Portals.back(city.plaza()),
        packs.timeline());
  }

  static CityDrawing of(Lobby lobby, Packs packs, Builder builder, HolderLookup.Provider game) {
    City city = lobby.city();
    CityBuildings none = new CityBuildings(city, packs, builder, Map.of());
    CityStreets streets = new CityStreets(lobby, packs, builder, none);
    return new CityDrawing(
        city, ground(city, none, game), none, streets, Portals.gates(streets), packs.timeline());
  }

  private static CityRenderer ground(
      City city, CityBuildings buildings, HolderLookup.Provider game) {
    return new CityRenderer(
        city, SettingsLoader.worldHalo(), SettingsLoader.plains(),
        CityLand.of(game, city.name().hashCode()), SettingsLoader.trees(),
        b -> !buildings.stands(b));
  }

  /** Called for any chunk, from any thread. The last block given for a spot is the one it gets. */
  void draw(int chunkX, int chunkZ, BiConsumer<BlockPos, BlockState> out) {
    ground.renderChunk(
        chunkX, chunkZ, (x, y, z, block) ->
            out.accept(new BlockPos(x, y, z), NamedBlocks.state(block)));
    streets.in(chunkX, chunkZ).forEach(s -> out.accept(s.at(), s.state()));
    for (CityBuilding b : ground.near(chunkX, chunkZ))
      buildings.in(b, chunkX, chunkZ).forEach(s -> out.accept(s.at(), s.state()));
    portals.in(chunkX, chunkZ).forEach(s -> out.accept(s.at(), s.state()));
  }

  List<CityPictures.Of> pictures(int chunkX, int chunkZ) {
    return ground.near(chunkX, chunkZ).stream()
        .flatMap(b -> buildings.pictures(b, chunkX, chunkZ).stream())
        .toList();
  }
}
