package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.render.BlockRect;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * The room a CodeCity world starts in, its garden, and the way back to it in each city. All are Minecraft
 * structures, so they can be drawn anew without touching any code.
 */
final class MapRoom {
  private static final Identifier ROOM = CodeCityMod.id("lobby/room");
  private static final Identifier GARDEN = CodeCityMod.id("lobby/garden");
  private static final Identifier WAY_BACK = CodeCityMod.id("lobby/way_back");
  private static final String NAME = "CodeCity";
  private static final RepoAddress HOME = new RepoAddress("https://codecity.io", null);
  /** The room's lowest blocks are its floor, and the way back stands on a city's. */
  private static final int FLOOR = CityBuildings.STREET - 1;

  private MapRoom() {}

  /** The lobby as a city with nothing but a plaza, so what works in a city works there. */
  static City city(MinecraftServer server) {
    Vec3i size = template(server, ROOM).getSize();
    int west = -size.getX() / 2;
    BlockRect ground = new BlockRect(west, 0, west + size.getX(), size.getZ());
    return new City(
        NAME, HOME, "", List.of(), List.of(), ground, ground, List.of(), List.of());
  }

  /** How high the room gets. */
  static int top(MinecraftServer server) {
    return FLOOR + template(server, ROOM).getSize().getY();
  }

  /** Puts up as much as stands in one new chunk. */
  static void place(WorldGenRegion region, ChunkPos chunk, BlockRect plaza, boolean lobby) {
    MinecraftServer server = region.getServer();
    BoundingBox all = area(server, plaza, lobby);
    if (lobby) place(region, chunk, GARDEN, garden(server, all));
    place(region, chunk, lobby ? ROOM : WAY_BACK, all);
  }

  /** The garden and what floats around it, which have the middle of the room's floor as theirs. */
  private static BoundingBox garden(MinecraftServer server, BoundingBox room) {
    Vec3i size = template(server, GARDEN).getSize();
    BlockPos middle = room.getCenter().atY(FLOOR);
    BlockPos at = middle.offset(-size.getX() / 2, -size.getY() / 2, -size.getZ() / 2);
    return BoundingBox.fromCorners(at, at.offset(size).offset(-1, -1, -1));
  }

  private static void place(
      WorldGenRegion region, ChunkPos chunk, Identifier which, BoundingBox all) {
    BoundingBox here =
        new BoundingBox(
            chunk.getMinBlockX(), CityWorlds.MIN_Y, chunk.getMinBlockZ(), chunk.getMaxBlockX(),
            CityWorlds.MIN_Y + CityWorlds.HEIGHT - 1, chunk.getMaxBlockZ());
    if (!here.intersects(all)) return;
    BlockPos at = new BlockPos(all.minX(), all.minY(), all.minZ());
    template(region.getServer(), which)
        .placeInWorld(
            region, at, at,
            // Working out water reads the chunks next to this one, which may not be there yet.
            new StructurePlaceSettings()
                .setBoundingBox(here)
                .setKnownShape(true)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING),
            region.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
  }

  /** Where the room or the way back stands: at the edge people arrive at, in its middle. */
  static BoundingBox area(MinecraftServer server, BlockRect plaza, boolean lobby) {
    Vec3i size = template(server, lobby ? ROOM : WAY_BACK).getSize();
    int west = Math.floorDiv(plaza.minX() + plaza.maxX(), 2) - size.getX() / 2;
    BlockPos at = new BlockPos(west, lobby ? FLOOR : FLOOR + 1, plaza.maxZ() - size.getZ());
    return BoundingBox.fromCorners(at, at.offset(size).offset(-1, -1, -1));
  }

  /** Whether someone stands in the portal that leads back to the lobby. */
  static boolean isWayBack(ServerPlayer player) {
    return player.level().getBlockState(player.blockPosition()).is(Blocks.NETHER_PORTAL);
  }

  private static StructureTemplate template(MinecraftServer server, Identifier which) {
    return server.getStructureTemplateManager().getOrEmpty(which);
  }
}
