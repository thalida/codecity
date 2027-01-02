package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.facts.Facts;
import io.codecity.core.render.Benches;
import io.codecity.core.render.BlockRect;
import java.util.List;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * The room a CodeCity world starts in, its garden, and in each city the way back to it and the
 * benches. All are Minecraft structures, so they can be drawn anew without touching any code.
 */
final class MapRoom {
  private static final Identifier ROOM = CodeCityMod.id("lobby/room");
  private static final Identifier GARDEN = CodeCityMod.id("lobby/garden");
  private static final Identifier WAY_BACK = CodeCityMod.id("lobby/way_back");
  /** One drawing for each kind of bench. */
  private static final String BENCHES = "lobby/bench/";
  /** The middle of a bench's seat in its structure, where whoever sits looks south. */
  private static final BlockPos SEAT = new BlockPos(2, 0, 1);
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
        NAME, HOME, Facts.none(NAME), List.of(), List.of(), ground, ground, List.of(), List.of());
  }

  /** What lies in the lobby's land, which has to be level there. */
  static List<BlockRect> paths(MinecraftServer server) {
    BoundingBox all = garden(server, area(server, city(server).plaza(), true));
    // The game only lets go of what is in a structure by saving it.
    return template(server, GARDEN).save(new CompoundTag())
        .getListOrEmpty(StructureTemplate.BLOCKS_TAG)
        .compoundStream()
        .map(b -> b.getListOrEmpty(StructureTemplate.BLOCK_TAG_POS))
        .filter(at -> all.minY() + at.getIntOr(1, 0) == FLOOR)
        .map(at -> new BlockPos(all.minX() + at.getIntOr(0, 0), FLOOR, all.minZ() + at.getIntOr(2, 0)))
        .map(at -> new BlockRect(at.getX(), at.getZ(), at.getX() + 1, at.getZ() + 1))
        .toList();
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

  /** All the room a bench may take up, whichever way it is turned. */
  static BoundingBox space(Benches.Bench b) {
    int side = SEAT.getX();
    return new BoundingBox(
        b.x() - side, b.y(), b.z() - side, b.x() + side, b.y() + 1, b.z() + side);
  }

  /** Puts up the benches in one new chunk, each turned to its view. */
  static void sit(WorldGenRegion region, ChunkPos chunk, List<Benches.Bench> benches) {
    for (Benches.Bench b : benches) {
      if (!within(chunk).intersects(space(b))) continue;
      List<Identifier> kinds = kinds(region.getServer());
      Rotation turn =
          switch (b.facing()) {
            case SOUTH -> Rotation.NONE;
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
          };
      BlockPos seat = new BlockPos(b.x(), b.y(), b.z());
      place(
          region, chunk, kinds.get(RandomSource.create(seat.asLong()).nextInt(kinds.size())), space(b),
          seat.subtract(SEAT),
          new StructurePlaceSettings().setRotation(turn).setRotationPivot(SEAT));
    }
  }

  private static List<Identifier> kinds(MinecraftServer server) {
    return server.getStructureTemplateManager()
        .listTemplates()
        .filter(id -> id.getNamespace().equals(CodeCityMod.ID) && id.getPath().startsWith(BENCHES))
        .distinct()
        .sorted()
        .toList();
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
    BlockPos at = new BlockPos(all.minX(), all.minY(), all.minZ());
    place(region, chunk, which, all, at, new StructurePlaceSettings());
  }

  private static void place(
      WorldGenRegion region, ChunkPos chunk, Identifier which, BoundingBox all, BlockPos at,
      StructurePlaceSettings how) {
    BoundingBox here = within(chunk);
    if (!here.intersects(all)) return;
    template(region.getServer(), which)
        .placeInWorld(
            region, at, at,
            // Working out water reads the chunks next to this one, which may not be there yet.
            how.setBoundingBox(here)
                .setKnownShape(true)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING),
            region.getRandom(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
  }

  private static BoundingBox within(ChunkPos chunk) {
    return new BoundingBox(
        chunk.getMinBlockX(), CityWorlds.MIN_Y, chunk.getMinBlockZ(), chunk.getMaxBlockX(),
        CityWorlds.MIN_Y + CityWorlds.HEIGHT - 1, chunk.getMaxBlockZ());
  }

  /** Keeps what is on the lobby's shelves, which the game lets anyone take. */
  static void register() {
    UseBlockCallback.EVENT.register(
        (player, level, hand, hit) ->
            CityWorlds.isLobby(level) && !player.mayBuild() && isShelf(level, hit.getBlockPos())
                ? InteractionResult.FAIL
                : InteractionResult.PASS);
  }

  private static boolean isShelf(Level level, BlockPos at) {
    Block block = level.getBlockState(at).getBlock();
    return block instanceof ShelfBlock || block instanceof ChiseledBookShelfBlock;
  }

  /** Where the room or the portal back stands: at the edge people arrive at, in its middle. */
  static BoundingBox area(MinecraftServer server, BlockRect plaza, boolean lobby) {
    Vec3i size = template(server, lobby ? ROOM : WAY_BACK).getSize();
    int west = Math.floorDiv(plaza.minX() + plaza.maxX(), 2) - size.getX() / 2;
    int south = plaza.maxZ() - (lobby ? size.getZ() : portal(server, BlockPos.ZERO).maxZ() + 1);
    BlockPos at = new BlockPos(west, lobby ? FLOOR : FLOOR + 1, south);
    return BoundingBox.fromCorners(at, at.offset(size).offset(-1, -1, -1));
  }

  /** What the way back takes up in a city. */
  static BlockRect wayBack(MinecraftServer server, BlockRect plaza) {
    BoundingBox all = area(server, plaza, false);
    return new BlockRect(all.minX(), all.minZ(), all.maxX() + 1, all.maxZ() + 1);
  }

  /** What floats over the atlas in the lobby, and over the way back in a city, each sized to it. */
  static CityIcons.Sign sign(MinecraftServer server, BlockRect plaza, boolean lobby) {
    BoundingBox all = area(server, plaza, lobby);
    BlockPos at = new BlockPos(all.minX(), all.minY(), all.minZ());
    if (!lobby) {
      // The stones around the portal don't make its name any bigger.
      return CityIcons.Sign.over(all, "Lobby", portal(server, at).getXSpan());
    }
    var table =
        template(server, ROOM)
            .filterBlocks(at, new StructurePlaceSettings(), Blocks.ENCHANTING_TABLE)
            .getFirst();
    // The table is one block wide, too little for a name, so it gets the room beside it too.
    BoundingBox around = new BoundingBox(table.pos()).inflatedBy(1, 0, 1);
    return CityIcons.Sign.over(around, Atlas.NAME, around.getXSpan());
  }

  /** The portal in the way back, for when that stands here. */
  private static BoundingBox portal(MinecraftServer server, BlockPos at) {
    return template(server, WAY_BACK)
        .filterBlocks(at, new StructurePlaceSettings(), Blocks.NETHER_PORTAL)
        .stream()
        .map(b -> new BoundingBox(b.pos()))
        .reduce(BoundingBox::encapsulating)
        .orElseThrow();
  }

  /** Whether someone stands in the portal that leads back to the lobby. */
  static boolean isWayBack(ServerPlayer player) {
    return player.level().getBlockState(player.blockPosition()).is(Blocks.NETHER_PORTAL);
  }

  private static StructureTemplate template(MinecraftServer server, Identifier which) {
    return server.getStructureTemplateManager().getOrEmpty(which);
  }
}
