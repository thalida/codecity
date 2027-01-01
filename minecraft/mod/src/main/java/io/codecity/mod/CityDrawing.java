package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.pack.Timeline;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityRenderer;
import io.codecity.core.render.Plains;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Packs;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A city as blocks: its streets and ground, and the packs' buildings standing on them.
 *
 * @param top how high what stands on its plaza gets, for its gem to hang over
 * @param gates the ground each street's entrance stands on, by the street's path
 */
record CityDrawing(City city, CityRenderer ground, CityBuildings buildings, CityStreets streets,
    int top, Timeline eras, Map<String, BlockRect> gates) {
  static CityDrawing of(City city, Packs packs, Builder builder, HolderLookup.Provider game) {
    Map<String, BlockRect> gates = CityStreets.gates(city, packs);
    CityBuildings buildings = new CityBuildings(city, packs, builder, gates);
    long plain = city.buildings().stream().filter(b -> !buildings.has(b)).count();
    if (plain > 0)
      CodeCityMod.LOG.warn("{} buildings in {} could not be made: no pack has one that fits",
          plain, city.name());
    CityStreets streets = new CityStreets(city, packs, builder, buildings);
    return new CityDrawing(
        city, ground(city, buildings, SettingsLoader.plains(), game), buildings, streets, CityBuildings.STREET,
        packs.timeline(), gates);
  }

  /**
   * The lobby, where only the map room stands.
   *
   * @param garden what else has to stay level there
   */
  static CityDrawing room(
      City lobby, List<BlockRect> garden, int top, Packs packs, Builder builder, HolderLookup.Provider game) {
    CityBuildings none = new CityBuildings(lobby, packs, builder, Map.of());
    return new CityDrawing(
        lobby, ground(lobby, none, SettingsLoader.lobbyLand().keeping(garden), game), none,
        new CityStreets(lobby, packs, builder, none), top,
        packs.timeline(), Map.of());
  }

  private static CityRenderer ground(
      City city, CityBuildings buildings, Plains.Land land, HolderLookup.Provider game) {
    return new CityRenderer(
        city, SettingsLoader.worldHalo(), land,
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
  }

  List<CityPictures.Of> pictures(int chunkX, int chunkZ) {
    return ground.near(chunkX, chunkZ).stream()
        .flatMap(b -> buildings.pictures(b, chunkX, chunkZ).stream())
        .toList();
  }
}
