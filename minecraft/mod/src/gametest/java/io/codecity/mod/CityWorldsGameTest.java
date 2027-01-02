package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.Benches;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityRenderer;
import io.codecity.core.render.Plains;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.CityStore;
import io.codecity.mod.mixin.MinecraftServerAccessor;
import io.codecity.mod.pack.Held;
import io.codecity.mod.pack.Turned;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class CityWorldsGameTest {
  private static MinecraftServer server(GameTestHelper helper) {
    return helper.getLevel().getServer();
  }

  private static CityWorlds worlds(GameTestHelper helper) {
    return CodeCityMod.services(server(helper)).worlds();
  }

  /** Forgets a world as a restart would, leaving only what was saved. */
  private static void close(MinecraftServer server, ServerLevel level) {
    level.save(null, true, false);
    MinecraftServerAccessor access = (MinecraftServerAccessor) server;
    var others = new LinkedHashMap<>(access.codecity$levels());
    others.remove(level.dimension());
    access.codecity$setLevels(others);
    try {
      level.close();
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  @GameTest
  public void cityWorldOpensWhileRunning(GameTestHelper helper) {
    CityStore.Entry entry = TestCities.save(server(helper), "opens", "one-file");
    ServerLevel level = worlds(helper).open(entry);
    helper.assertValueEqual(level.getMinY(), CityWorlds.MIN_Y, "lowest block");
    helper.assertValueEqual(level.getHeight(), CityWorlds.HEIGHT, "height");
    helper.assertTrue(
        server(helper).getLevel(level.dimension()) == level, "The server doesn't know the world");
    helper.assertValueEqual(
        level.dimension().identifier().toString(), "codecity:city/" + entry.number(), "name");
    helper.assertTrue(CityWorlds.isCity(level.dimension()), "Not seen as a city");
    helper.assertFalse(CityWorlds.isCity(Level.OVERWORLD), "The overworld isn't a city");
    helper.succeed();
  }

  @GameTest
  public void openingTwiceGivesTheSameWorld(GameTestHelper helper) {
    CityStore.Entry entry = TestCities.save(server(helper), "twice", "one-file");
    helper.assertTrue(
        worlds(helper).open(entry) == worlds(helper).open(entry), "Two worlds for one city");
    helper.succeed();
  }

  /** Past the city's own refusal to change. */
  private static void put(ServerLevel level, BlockPos at, Block block) {
    level.getChunkAt(at).setBlockState(at, block.defaultBlockState(), Block.UPDATE_CLIENTS);
  }

  /** The game joins these to their neighbors once a chunk is live. */
  @GameTest(maxTicks = 1200)
  public void fencesWallsAndPanesJoinInACity(GameTestHelper helper) {
    ServerLevel city = worlds(helper).open(TestCities.save(server(helper), "joins", "one-file"));
    BlockPos at = new BlockPos(-20, 5, 0);
    for (Block block :
        List.of(
            Blocks.SPRUCE_FENCE, Blocks.COBBLESTONE_WALL, Blocks.GLASS_PANE, Blocks.IRON_BARS)) {
      put(city, at, block);
      put(city, at.east(), block);
      BlockState alone = city.getBlockState(at);
      Block.updateOrDestroy(
          alone, Block.updateFromNeighbourShapes(alone, city, at), city, at, Block.UPDATE_ALL);
      helper.assertFalse(city.getBlockState(at) == alone, block + " stands alone");
    }
    helper.succeed();
  }

  private static void use(TestPlayer player, ServerLevel level, BlockPos at) {
    player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 2.5, Set.of(), 180, 0, true);
    player.gameMode.useItemOn(
        player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
        new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
  }

  @GameTest
  public void citiesAreSeparate(GameTestHelper helper) {
    ServerLevel a = worlds(helper).open(TestCities.save(server(helper), "sep-a", "one-file"));
    ServerLevel b = worlds(helper).open(TestCities.save(server(helper), "sep-b", "one-file"));
    BlockPos pos = new BlockPos(-20, 5, 0);
    put(a, pos, Blocks.GOLD_BLOCK);
    helper.assertTrue(b.getBlockState(pos).isAir(), "One city changed another");
    helper.succeed();
  }

  @GameTest(maxTicks = 1200)
  public void cityAppearsInItsWorld(GameTestHelper helper) {
    ServerLevel level =
        worlds(helper).open(TestCities.save(server(helper), "appears", "edge-files"));
    CityDrawing drawing = worlds(helper).city(level.dimension()).orElseThrow();
    City city = drawing.city();
    helper.assertTrue(
        city.buildings().stream()
            .allMatch(b -> city.file(b).isEmpty() || drawing.buildings().has(b)),
        "A file has no building");
    BlockRect area = city.bounds();
    double tallest =
        city.buildings().stream().mapToDouble(b -> drawing.buildings().top(b).y).max().orElseThrow();
    int seen = 0;
    var wayBack = MapRoom.area(server(helper), city.plaza(), false);
    List<Benches.Bench> benches = drawing.ground().benches();
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++) {
      for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++) {
        Map<BlockPos, Block> expected = new HashMap<>();
        drawing.draw(cx, cz, (at, state) -> expected.put(at, state.getBlock()));
        ChunkAccess chunk = level.getChunk(cx, cz);
        for (int i = 0; i < 256; i++) {
          for (int y = -10; y <= tallest + 2; y++) {
            pos.set(cx * 16 + i % 16, y, cz * 16 + i / 16);
            if (wayBack.isInside(pos)) continue;
            if (benches.stream().anyMatch(b -> MapRoom.space(b).isInside(pos))) continue;
            Block wanted = expected.getOrDefault(pos, Blocks.AIR);
            if (mayGrow(wanted, chunk, pos) && grew(chunk, pos)) continue;
            Block actual = chunk.getBlockState(pos).getBlock();
            // The land's own glades change what is on top of it.
            if (wanted == Blocks.GRASS_BLOCK && actual != Blocks.AIR) continue;
            if (isBoulder(drawing, chunk, pos)) continue;
            if (actual != wanted) helper.fail("At " + pos + ": " + actual + ", not " + wanted);
            if (actual != Blocks.AIR) seen++;
          }
        }
      }
    }
    helper.assertTrue(seen > 10_000, "Only " + seen + " blocks");
    helper.assertTrue(!benches.isEmpty(), "Nowhere to sit");
    for (Benches.Bench b : benches) {
      Direction ahead = Direction.byName(b.facing().name().toLowerCase(Locale.ROOT));
      BlockPos seat = new BlockPos(b.x(), b.y(), b.z());
      helper.assertTrue(
          level.getBlockState(seat).getBlock() instanceof SlabBlock
              && level.getBlockState(seat.relative(ahead.getOpposite())).getBlock()
                  instanceof TrapDoorBlock,
          "No bench at " + b);
    }
    helper.succeed();
  }

  @GameTest(maxTicks = 1200)
  public void frontDoorsFaceTheStreet(GameTestHelper helper) {
    ServerLevel level = worlds(helper).open(TestCities.save(server(helper), "doors", "edge-files"));
    CityDrawing drawing = worlds(helper).city(level.dimension()).orElseThrow();
    Set<Facing> sides = new HashSet<>();
    for (CityBuilding b : drawing.city().buildings()) {
      if (drawing.city().file(b).isEmpty()) continue;
      BlockRect r = b.base();
      // How far a spot is from the plot's edge on the street's side.
      ToIntFunction<BlockPos> in =
          p ->
              switch (b.door()) {
                case NORTH -> p.getZ() - r.minZ();
                case SOUTH -> r.maxZ() - 1 - p.getZ();
                case WEST -> p.getX() - r.minX();
                case EAST -> r.maxX() - 1 - p.getX();
              };
      int nearest = Integer.MAX_VALUE;
      for (int cx = r.minX() >> 4; cx <= (r.maxX() - 1) >> 4; cx++)
        for (int cz = r.minZ() >> 4; cz <= (r.maxZ() - 1) >> 4; cz++)
          for (var spot : drawing.buildings().in(b, cx, cz)) {
            helper.assertTrue(r.contains(spot.at().getX(), spot.at().getZ()), "Off its plot");
            if (spot.state().getBlock() instanceof DoorBlock)
              nearest = Math.min(nearest, in.applyAsInt(spot.at()));
          }
      // A ruin may have lost its door.
      if (nearest == Integer.MAX_VALUE) continue;
      sides.add(b.door());
      int plot = r.maxX() - r.minX();
      helper.assertTrue(nearest < plot / 2, b.path() + "'s door is " + nearest + " in");
    }
    helper.assertTrue(sides.size() > 1, "Only looked at doors facing " + sides);
    helper.succeed();
  }

  /** Blocks join up, and any that can't stay put drop, once a chunk is live. */
  @GameTest(maxTicks = 40_000)
  public void nothingDropsOnceTheCityIsLive(GameTestHelper helper) {
    ServerLevel level = worlds(helper).open(TestCities.save(server(helper), "live", "edge-files"));
    CityDrawing drawing = worlds(helper).city(level.dimension()).orElseThrow();
    BlockRect area =
        drawing.city().buildings().stream()
            .filter(b -> !drawing.city().file(b).isEmpty())
            .limit(6)
            .map(CityBuilding::base)
            .reduce(BlockRect::union)
            .orElseThrow();
    for (int cx = (area.minX() >> 4) - 1; cx <= (area.maxX() >> 4) + 1; cx++)
      for (int cz = (area.minZ() >> 4) - 1; cz <= (area.maxZ() >> 4) + 1; cz++)
        level.setChunkForced(cx, cz, true);
    helper
        .startSequence()
        .thenWaitUntil(
            () -> {
              for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++)
                for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++)
                  helper.assertTrue(
                      level.isPositionEntityTicking(new BlockPos(cx * 16, 1, cz * 16)), "Not live");
            })
        .thenIdle(40)
        .thenExecute(() -> checkStayed(helper, level, drawing, area))
        .thenSucceed();
  }

  private static void checkStayed(
      GameTestHelper helper, ServerLevel level, CityDrawing drawing, BlockRect area) {
    Map<String, Integer> changed = new TreeMap<>();
    for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++)
      for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++) {
        Map<BlockPos, BlockState> expected = new HashMap<>();
        drawing.draw(cx, cz, expected::put);
        for (BlockEntity live : level.getChunk(cx, cz).getBlockEntities().values())
          if (live instanceof SignBlockEntity s && !s.getText(SignTextSlot.FRONT).hasMessage(false))
            changed.merge("a blank sign is live", 1, Integer::sum);
        expected.forEach(
            (p, s) -> {
              Block now = level.getBlockState(p).getBlock();
              if (mayGrow(s.getBlock(), level, p) && grew(level, p)) return;
              if (s.is(Blocks.GRASS_BLOCK) && !level.getBlockState(p).isAir()) return;
              if (isBoulder(drawing, level, p)) return;
              if (now != s.getBlock())
                changed.merge(
                    s.getBlock()
                        + " to "
                        + now
                        + " over "
                        + level.getBlockState(p.below()).getBlock()
                        + ", lit "
                        + level.getBrightness(LightLayer.BLOCK, p),
                    1,
                    Integer::sum);
              else if (s.hasBlockEntity()
                  && !(s.getBlock() instanceof SignBlock)
                  && level.getBlockEntity(p) == null)
                changed.merge(s.getBlock() + " has nothing in it", 1, Integer::sum);
            });
      }
    helper.assertTrue(changed.isEmpty(), "Changed: " + changed);
  }

  @GameTest
  public void changesSurviveReopening(GameTestHelper helper) {
    MinecraftServer server = server(helper);
    CityStore.Entry entry = TestCities.save(server, "reopens", "one-file");
    ServerLevel before = worlds(helper).open(entry);
    BlockPos near = new BlockPos(-20, 5, 0);
    BlockPos far = new BlockPos(20_000_000, 5, -20_000_000);
    put(before, near, Blocks.GOLD_BLOCK);
    put(before, far, Blocks.DIAMOND_BLOCK);
    close(server, before);
    helper.assertTrue(server.getLevel(before.dimension()) == null, "Still open");

    ServerLevel after = worlds(helper).open(entry);
    helper.assertTrue(after != before, "Never closed");
    helper.assertTrue(after.getBlockState(near).is(Blocks.GOLD_BLOCK), "Lost the near block");
    helper.assertTrue(after.getBlockState(far).is(Blocks.DIAMOND_BLOCK), "Lost the far block");
    helper.succeed();
  }

  @GameTest
  public void citiesSomeoneWasInOpenAtStartup(GameTestHelper helper) throws IOException {
    MinecraftServer server = server(helper);
    CityStore.Entry entry = TestCities.save(server, "startup", "one-file");
    var storage = ((MinecraftServerAccessor) server).codecity$storage();
    Path lost = storage.getDimensionPath(CityWorlds.key(entry)).resolveSibling("9999999-1");
    close(server, worlds(helper).open(entry));
    Files.createDirectories(lost.resolve("data"));
    worlds(helper).openLeft();
    helper.assertTrue(server.getLevel(CityWorlds.key(entry)) != null, "Not open");
    helper.assertTrue(!Files.exists(lost), "Kept the world of no city");
    helper.succeed();
  }

  @GameTest
  public void everyPaletteBlockExists(GameTestHelper helper) throws IOException {
    City city = TestCities.build("palette", "edge-files");
    CityRenderer drawn =
        new CityRenderer(
            city, 6, SettingsLoader.plains(), Plains.Shape.FLAT, SettingsLoader.trees(), b -> true);
    BlockRect all = drawn.land();
    Set<String> names = new HashSet<>();
    for (int x = all.minX() >> 4; x <= all.maxX() >> 4; x++)
      for (int z = all.minZ() >> 4; z <= all.maxZ() >> 4; z++)
        drawn.renderChunk(x, z, (a, b, c, block) -> names.add(block));
    try (var in = CityRenderer.class.getResourceAsStream("/codecity/colour-families.json")) {
      String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      Matcher m = Pattern.compile("minecraft:\\w+").matcher(json);
      while (m.find()) names.add(m.group());
    }
    helper.assertTrue(names.size() > 30, "Only " + names.size() + " names");
    for (String name : names) {
      Identifier block = Identifier.parse(name.replaceAll("\\[.*", ""));
      helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(block), name);
    }
    helper.succeed();
  }

  @GameTest
  public void inCreativePeopleCanBuildInACity(GameTestHelper helper) {
    MinecraftServer server = server(helper);
    ServerLevel city = worlds(helper).open(TestCities.save(server, "built", "one-file"));
    BlockPos ground = BlockPos.containing(CityTravel.arrival(city).at()).below();
    TestPlayer player = TestPlayer.join(server);
    player.setGameMode(GameType.CREATIVE);
    player.teleportTo(
        city, ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5, Set.of(), 0, 0, true);
    BlockPos next = ground.east(2);
    BlockHitResult top = new BlockHitResult(Vec3.atCenterOf(next), Direction.UP, next, false);
    player.gameMode.useItemOn(
        player, city, new ItemStack(Items.STONE), InteractionHand.MAIN_HAND, top);
    helper.assertTrue(city.getBlockState(next.above()).is(Blocks.STONE), "Can't build");
    player.gameMode.destroyBlock(next.above());
    helper.assertTrue(city.getBlockState(next.above()).isAir(), "Can't break");
    put(city, next.above(), Blocks.OAK_FENCE_GATE);
    use(player, city, next.above());
    helper.assertTrue(
        city.getBlockState(next.above()).getValue(BlockStateProperties.OPEN), "Can't open");
    player.leave();
    helper.succeed();
  }

  @GameTest
  public void noMobsSpawnInACity(GameTestHelper helper) {
    ServerLevel level = worlds(helper).open(TestCities.save(server(helper), "mobs", "edge-files"));
    var generator = level.getChunkSource().getGenerator();
    for (MobCategory kind : MobCategory.values()) {
      var mobs = generator.getMobsAt(level, level.structureManager(), kind, BlockPos.ZERO);
      helper.assertTrue(mobs.isEmpty(), "Spawns " + kind);
    }
    helper.succeed();
  }

  @GameTest
  public void iconsReachThePlayersGameWhole(GameTestHelper helper) {
    CityStore.Entry entry = TestCities.save(server(helper), "icons", "edge-files");
    ServerLevel level = worlds(helper).open(entry);
    CityDrawing drawing = worlds(helper).city(level.dimension()).orElseThrow();
    City city = drawing.city();
    CityIcons sent = CityIcons.of(level, drawing);
    helper.assertValueEqual(sent.icons().size(), city.buildings().size(), "icons");
    for (int i = 0; i < sent.icons().size(); i++) {
      CityIcons.Icon icon = sent.icons().get(i);
      BlockRect base = city.buildings().get(i).base();
      int top = (int) icon.y();
      helper.assertTrue(
          at(base, top).allMatch(p -> level.getBlockState(p).isAir() || grew(level, p)),
          "Inside something: " + icon);
      // A ruin may have lost its tip.
      helper.assertTrue(
          IntStream.rangeClosed(1, 3)
              .mapToObj(down -> at(base, top - down))
              .anyMatch(row -> row.anyMatch(p -> !level.getBlockState(p).isAir())),
          "Nothing just under " + icon);
      helper.assertValueEqual(icon.base(), base, "plot");
      helper.assertValueEqual(icon.facts(), city.file(city.buildings().get(i)), "facts");
      if (!icon.facts().isEmpty())
        helper.assertTrue(byItsDoor(level, base, icon), "No door by " + icon);
      if (!icon.facts().isEmpty())
        helper.assertTrue(overItsTop(level, base, icon), "Off to the side: " + icon);
    }
    helper.assertValueEqual(sent.streets().size(), city.streets().size(), "street names");
    for (CityIcons.Street s : sent.streets()) {
      BlockPos top = BlockPos.containing(s.x(), s.y(), s.z());
      helper.assertTrue(level.getBlockState(top).isAir(), "Inside something: " + s);
      helper.assertTrue(
          sent.streets().stream().anyMatch(o -> o.name().equals(s.out())),
          "Doesn't come out on a street: " + s);
      // Everything of it for whoever stands there, not for their feet alone.
      for (BlockRect r : s.grounds().parts())
        for (double up : new double[] {0, Player.DEFAULT_EYE_HEIGHT})
          helper.assertValueEqual(
              s.near(
                  new Vec3(
                      (r.minX() + r.maxX()) / 2.0, s.ground() + up, (r.minZ() + r.maxZ()) / 2.0)),
              1.0, "how much someone in its middle is on " + s);
    }
    ByteBuf wire = Unpooled.buffer();
    CityIcons.CODEC.encode(wire, sent);
    helper.assertValueEqual(CityIcons.CODEC.decode(wire), sent, "what arrived");
    helper.succeed();
  }

  @GameTest
  public void youCanWalkIntoEveryStreetAndUpToEveryDoor(GameTestHelper helper) {
    CityStore.Entry entry = TestCities.save(server(helper), "walk", "nested-600");
    ServerLevel level = worlds(helper).open(entry);
    CityDrawing drawing = worlds(helper).city(level.dimension()).orElseThrow();
    for (StreetPlan p : StreetPlan.of(drawing.city())) {
      Turned road = new Turned(p.road(), p.entrance());
      for (int in = -2; in < Math.min(40, road.deep()); in++) {
        if (p.from() == null && in < 0) continue;
        Vec3 at = road.place(road.wide() / 2.0, 1, road.deep() - in - 0.5);
        for (int x = 0; x < road.wide(); x++) {
          BlockPos ground = BlockPos.containing(road.place(x + 0.5, 0, road.deep() - in - 0.5));
          helper.assertFalse(
              level.getBlockState(ground).isAir(),
              "A hole at " + ground.toShortString() + " in " + p.street());
        }
        // Further in there may be something in the middle to walk around.
        if (in >= 8) continue;
        for (double aside : new double[] {-1, 0, 1})
          assertClear(
              helper, level, road.place(road.wide() / 2.0 + aside, 1, road.deep() - in - 0.5),
              p.street().path() + " " + at);
      }
    }
    for (CityBuilding b : drawing.city().buildings()) {
      if (drawing.city().file(b).isEmpty()) continue;
      Vec3 out = Vec3.atLowerCornerOf(turnedOut(b));
      Vec3 door = drawing.buildings().door(b);
      for (double far : new double[] {0.5, 1.5})
        assertClear(helper, level, door.add(out.scale(far)), "door " + door + " of " + b);
    }
    helper.succeed();
  }

  /** Whatever world a repo's city is in, and another repo has others. */
  @GameTest
  public void wildPlantsGoByTheRepo(GameTestHelper helper) {
    ServerLevel one = worlds(helper).open(TestCities.save(server(helper), "wild-1", "one-file"));
    ServerLevel two = worlds(helper).open(TestCities.save(server(helper), "wild-2", "one-file"));
    List<BlockPos> here = wild(one, 1);
    helper.assertFalse(here.isEmpty(), "Nothing grows");
    helper.assertTrue(here.equals(wild(one, 2)), "The world decides what grows where");
    helper.assertFalse(here.equals(wild(two, 1)), "Two repos have the same plants");
    helper.succeed();
  }

  /** Where one kind grows around a city's middle, in a world with this number. */
  private static List<BlockPos> wild(ServerLevel city, long world) {
    WildPlants plants = new WildPlants("FLOWERS", 40, 14, 1, 0, 0, 1, -1);
    PlacementContext in =
        new PlacementContext(city, city.getChunkSource().getGenerator(), Optional.empty());
    RandomSource random = RandomSource.create(world);
    List<BlockPos> out = new ArrayList<>();
    for (int x = -4; x < 4; x++)
      for (int z = -4; z < 4; z++)
        plants.modify(in, random, new BlockPos(x * 16, 0, z * 16), out::add);
    // What comes up there goes by this too.
    out.add(BlockPos.of(random.nextLong()));
    return out;
  }

  /** Such as a street's flowers where a stone path to a door covers their soil. */
  @GameTest
  public void plantsOnAStreetHaveSoil(GameTestHelper helper) {
    ServerLevel level = worlds(helper).open(TestCities.save(server(helper), "soil", "nested-600"));
    CityDrawing drawing = worlds(helper).city(level.dimension()).orElseThrow();
    Map<BlockPos, BlockState> blocks = new HashMap<>();
    drawing.streets().all().forEach(s -> blocks.put(s.at(), s.state()));
    Map<List<BlockState>, BlockPos> kinds = new HashMap<>();
    blocks.forEach(
        (p, s) -> {
          BlockState soil = blocks.get(p.below());
          if (s.getBlock() instanceof VegetationBlock && soil != null && !s.is(Blocks.LEAF_LITTER))
            kinds.put(List.of(s, soil), p);
        });
    BlockPos on = helper.absolutePos(BlockPos.ZERO);
    Map<List<BlockState>, BlockPos> without = new HashMap<>(kinds);
    without
        .keySet()
        .removeIf(
            k -> {
              helper.getLevel().setBlock(on, k.getLast(), Block.UPDATE_NONE);
              return k.getFirst().canSurvive(helper.getLevel(), on.above());
            });
    helper.assertTrue(kinds.size() > 10, "Only " + kinds.size() + " kinds of plants");
    helper.assertTrue(without.isEmpty(), "Without soil: " + without);
    helper.succeed();
  }

  @GameTest
  public void nothingFloatsOnAStreet(GameTestHelper helper) {
    CityStore.Entry entry = TestCities.save(server(helper), "held", "nested-600");
    ServerLevel level = worlds(helper).open(entry);
    CityDrawing drawing = worlds(helper).city(level.dimension()).orElseThrow();
    Map<BlockPos, BlockState> blocks = new HashMap<>();
    drawing.streets().all().forEach(s -> blocks.put(s.at(), s.state()));
    BlockRect main =
        StreetPlan.of(drawing.city()).stream()
            .filter(p -> p.from() == null).findFirst().orElseThrow().road();
    Set<BlockPos> held = new HashSet<>();
    int before;
    do {
      before = held.size();
      Set<BlockPos> so = Set.copyOf(held);
      held.addAll(
          Held.up(
              blocks,
              p -> p.getY() < CityBuildings.STREET
                  || p.getY() == CityBuildings.STREET && Held.stands(blocks.get(p))
                  || isIn(main, p) && meetsAtAnEdge(p, so)));
    } while (held.size() > before);
    Map<Block, List<BlockPos>> loose = new HashMap<>();
    blocks.forEach(
        (p, s) -> {
          if (Held.solid(s) && !held.contains(p))
            loose.computeIfAbsent(s.getBlock(), k -> new ArrayList<>()).add(p);
        });
    StringBuilder what = new StringBuilder();
    loose.forEach((b, at) -> what.append(at.size()).append(" ").append(b).append(" ")
        .append(at.getFirst()).append("; "));
    helper.assertTrue(loose.isEmpty(), "Floating: " + what);
    helper.succeed();
  }

  private static boolean isIn(BlockRect r, BlockPos p) {
    return p.getX() >= r.minX() && p.getX() < r.maxX() && p.getZ() >= r.minZ() && p.getZ() < r.maxZ();
  }

  /** The round frame of the main gate goes up in steps, whose blocks only share an edge. */
  private static boolean meetsAtAnEdge(BlockPos p, Set<BlockPos> held) {
    return BlockPos.betweenClosedStream(p.offset(-1, -1, -1), p.offset(1, 1, 1))
        .anyMatch(o -> o.distManhattan(p) == 2 && held.contains(o));
  }

  private static Vec3i turnedOut(CityBuilding b) {
    return switch (b.door()) {
      case NORTH -> new Vec3i(0, 0, -1);
      case SOUTH -> new Vec3i(0, 0, 1);
      case WEST -> new Vec3i(-1, 0, 0);
      case EAST -> new Vec3i(1, 0, 0);
    };
  }

  private static void assertClear(
      GameTestHelper helper, ServerLevel level, Vec3 at, String what) {
    BlockPos foot = BlockPos.containing(at);
    for (BlockPos p : List.of(foot, foot.above())) {
      var shape = level.getBlockState(p).getCollisionShape(level, p);
      // Moss is something to step on, not to climb.
      helper.assertTrue(
          shape.isEmpty() || shape.max(Direction.Axis.Y) < 0.1,
          "In the way at " + what + ": " + level.getBlockState(p) + " under "
              + level.getBlockState(p.above()) + " " + p);
    }
    helper.assertFalse(
        level.getBlockState(foot.below()).getCollisionShape(level, foot.below()).isEmpty(),
        "Nothing to walk on at " + what);
  }

  @GameTest
  public void theMapReachesThePlayersGameWhole(GameTestHelper helper) {
    CityStore.Entry entry = TestCities.save(server(helper), "map", "edge-files");
    ServerLevel level = worlds(helper).open(entry);
    CityMapSent sent =
        CityMaps.of(
            server(helper), level.dimension(),
            worlds(helper).city(level.dimension()).orElseThrow());
    ByteBuf wire = Unpooled.buffer();
    CityMapSent.CODEC.encode(wire, sent);
    helper.assertValueEqual(CityMapSent.CODEC.decode(wire), sent, "what arrived");
    Set<Byte> colors = new HashSet<>();
    byte[] dots = CityMaps.picture(sent.map());
    for (byte b : dots) colors.add(b);
    helper.assertTrue(colors.size() > 4, "Only has the colors " + colors);
    helper.assertFalse(hasHoles(dots), "Has holes");
    helper.succeed();
  }

  /** Whether anything is empty that the space around the island doesn't reach. */
  private static boolean hasHoles(byte[] dots) {
    int size = (int) Math.sqrt(dots.length);
    boolean[] around = new boolean[dots.length];
    ArrayDeque<Integer> next = new ArrayDeque<>();
    for (int i = 0; i < size; i++)
      next.addAll(List.of(i, dots.length - 1 - i, i * size, i * size + size - 1));
    while (!next.isEmpty()) {
      int at = next.pop();
      if (around[at] || dots[at] != 0) continue;
      around[at] = true;
      if (at % size > 0) next.add(at - 1);
      if (at % size < size - 1) next.add(at + 1);
      if (at >= size) next.add(at - size);
      if (at < dots.length - size) next.add(at + size);
    }
    for (int i = 0; i < dots.length; i++) if (dots[i] == 0 && !around[i]) return true;
    return false;
  }

  /** Whether the building's upper part reaches to every side of the spot under its icon. */
  private static boolean overItsTop(ServerLevel level, BlockRect r, CityIcons.Icon icon) {
    int top = (int) icon.y() - 1;
    boolean west = false;
    boolean east = false;
    boolean north = false;
    boolean south = false;
    for (BlockPos p :
        BlockPos.betweenClosed(
            r.minX(), top - top / 3, r.minZ(), r.maxX() - 1, top, r.maxZ() - 1)) {
      if (level.getBlockState(p).isAir()) continue;
      west |= p.getX() <= icon.x();
      east |= p.getX() + 1 >= icon.x();
      north |= p.getZ() <= icon.z();
      south |= p.getZ() + 1 >= icon.z();
    }
    return west && east && north && south;
  }

  /** Whether a building's own door is straight in from its label, and nothing nearer the street. */
  private static boolean byItsDoor(ServerLevel level, BlockRect r, CityIcons.Icon icon) {
    BlockPos nearest = null;
    double least = Double.MAX_VALUE;
    boolean across = icon.doorX() > r.minX() && icon.doorX() < r.maxX();
    for (BlockPos p :
        BlockPos.betweenClosed(r.minX(), 1, r.minZ(), r.maxX() - 1, 12, r.maxZ() - 1)) {
      if (!(level.getBlockState(p).getBlock() instanceof DoorBlock)) continue;
      double in =
          Math.abs(across ? p.getZ() + 0.5 - icon.doorZ() : p.getX() + 0.5 - icon.doorX());
      if (in < least) {
        least = in;
        nearest = p.immutable();
      }
    }
    if (nearest == null) return false;
    double off = across ? nearest.getX() + 0.5 - icon.doorX() : nearest.getZ() + 0.5 - icon.doorZ();
    return Math.abs(off) <= 2;
  }

  private static Stream<BlockPos> at(BlockRect r, int y) {
    return BlockPos.betweenClosedStream(r.minX(), y, r.minZ(), r.maxX() - 1, y, r.maxZ() - 1);
  }

  /** Plants come up in the open, and in still water that stays water. */
  private static boolean mayGrow(Block wanted, BlockGetter level, BlockPos p) {
    return wanted == Blocks.AIR
        || wanted == Blocks.WATER && level.getFluidState(p).isSourceOfType(Fluids.WATER);
  }

  private static final Set<Block> LIES =
      Set.of(
          Blocks.MOSSY_COBBLESTONE, Blocks.SPRUCE_LOG, Blocks.SHELF_MUSHROOM);

  /** Whether this is a boulder, which sinks into open land but never into anything built. */
  private static boolean isBoulder(CityDrawing drawing, BlockGetter level, BlockPos p) {
    return level.getBlockState(p).is(Blocks.MOSSY_COBBLESTONE)
        && drawing.ground().built(p.getX() >> 4, p.getZ() >> 4, 1).stream()
            .allMatch(r -> r.distance(p.getX(), p.getZ()) > 0);
  }

  /** Whether grass, a flower, a mossy stone or another wild thing is here. */
  private static boolean grew(BlockGetter level, BlockPos p) {
    var shape = level.getBlockState(p).getCollisionShape(level, p);
    return shape.isEmpty()
        || shape.max(Direction.Axis.Y) < 0.1
        || level.getBlockState(p).getBlock() instanceof VegetationBlock
        || level.getBlockState(p).getBlock() instanceof AmethystClusterBlock
        || LIES.contains(level.getBlockState(p).getBlock());
  }
}
