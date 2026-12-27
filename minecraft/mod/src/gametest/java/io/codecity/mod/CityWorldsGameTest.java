package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.SignPost;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityRenderer;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.CityStore;
import io.codecity.mod.mixin.MinecraftServerAccessor;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;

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
    helper.assertValueEqual(level.getMinY(), -128, "lowest block");
    helper.assertValueEqual(level.getHeight(), 1024, "height");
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

  @GameTest
  public void citiesAreSeparate(GameTestHelper helper) {
    ServerLevel a = worlds(helper).open(TestCities.save(server(helper), "sep-a", "one-file"));
    ServerLevel b = worlds(helper).open(TestCities.save(server(helper), "sep-b", "one-file"));
    BlockPos pos = new BlockPos(-20, 5, 0);
    a.setBlockAndUpdate(pos, Blocks.GOLD_BLOCK.defaultBlockState());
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
        city.buildings().stream().allMatch(b -> b.lot() || drawing.buildings().has(b)),
        "A file has no building");
    BlockRect area = city.bounds();
    double tallest =
        city.buildings().stream().mapToDouble(b -> drawing.buildings().top(b).y).max().orElseThrow();
    int seen = 0;
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++) {
      for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++) {
        Map<BlockPos, Block> expected = new HashMap<>();
        drawing.draw(cx, cz, (at, state) -> expected.put(at, state.getBlock()));
        ChunkAccess chunk = level.getChunk(cx, cz);
        for (int i = 0; i < 256; i++) {
          for (int y = -10; y <= tallest + 2; y++) {
            pos.set(cx * 16 + i % 16, y, cz * 16 + i / 16);
            Block wanted = expected.getOrDefault(pos, Blocks.AIR);
            if (wanted == Blocks.AIR && grew(chunk, pos)) continue;
            Block actual = chunk.getBlockState(pos).getBlock();
            if (actual != wanted) helper.fail("At " + pos + ": " + actual + ", not " + wanted);
            if (actual != Blocks.AIR) seen++;
          }
        }
      }
    }
    helper.assertTrue(seen > 10_000, "Only " + seen + " blocks");
    helper.succeed();
  }

  @GameTest(maxTicks = 1200)
  public void frontDoorsFaceTheStreet(GameTestHelper helper) {
    ServerLevel level = worlds(helper).open(TestCities.save(server(helper), "doors", "edge-files"));
    CityDrawing drawing = worlds(helper).city(level.dimension()).orElseThrow();
    Set<Facing> sides = new HashSet<>();
    for (CityBuilding b : drawing.city().buildings()) {
      if (b.lot()) continue;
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
            .filter(b -> !b.lot())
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
              if (s.isAir() && grew(level, p)) return;
              if (now != s.getBlock()) changed.merge(s.getBlock() + " to " + now, 1, Integer::sum);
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
    before.setBlockAndUpdate(near, Blocks.GOLD_BLOCK.defaultBlockState());
    before.setBlockAndUpdate(far, Blocks.DIAMOND_BLOCK.defaultBlockState());
    close(server, before);
    helper.assertTrue(server.getLevel(before.dimension()) == null, "Still open");

    ServerLevel after = worlds(helper).open(entry);
    helper.assertTrue(after != before, "Never closed");
    helper.assertTrue(after.getBlockState(near).is(Blocks.GOLD_BLOCK), "Lost the near block");
    helper.assertTrue(after.getBlockState(far).is(Blocks.DIAMOND_BLOCK), "Lost the far block");
    helper.succeed();
  }

  @GameTest
  public void savedCitiesOpenAtStartup(GameTestHelper helper) {
    MinecraftServer server = server(helper);
    CityStore.Entry entry = TestCities.save(server, "startup", "one-file");
    close(server, worlds(helper).open(entry));
    worlds(helper).openAll();
    for (CityStore.Entry e : CodeCityMod.services(server).cities().list()) {
      helper.assertTrue(server.getLevel(CityWorlds.key(e.number())) != null, e.name());
    }
    helper.succeed();
  }

  @GameTest
  public void everyPaletteBlockExists(GameTestHelper helper) throws IOException {
    Set<String> names =
        new HashSet<>(
            new CityRenderer(
                    TestCities.build("palette", "edge-files"), 6, SettingsLoader.plains(), b -> true)
                .palette());
    try (var in = CityRenderer.class.getResourceAsStream("/codecity/colour-families.json")) {
      String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      Matcher m = Pattern.compile("minecraft:\\w+").matcher(json);
      while (m.find()) names.add(m.group());
    }
    helper.assertTrue(names.size() > 30, "Only " + names.size() + " names");
    for (String name : names) {
      helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(Identifier.parse(name)), name);
    }
    helper.succeed();
  }

  @GameTest
  public void otherDimensionsUntouched(GameTestHelper helper) {
    ServerLevel overworld = server(helper).overworld();
    helper.assertTrue(
        overworld.dimensionTypeRegistration().is(BuiltinDimensionTypes.OVERWORLD),
        "The overworld's type changed");
    helper.assertValueEqual(overworld.getMinY(), -64, "overworld's lowest block");
    helper.assertFalse(
        overworld.getChunkSource().getGenerator() instanceof CityChunkGenerator,
        "The overworld is a city");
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
    CityIcons sent = CityIcons.of(level.dimension(), drawing);
    helper.assertValueEqual(sent.icons().size(), city.buildings().size(), "icons");
    for (int i = 0; i < sent.icons().size(); i++) {
      CityIcons.Icon icon = sent.icons().get(i);
      BlockRect base = city.buildings().get(i).base();
      int top = (int) icon.y();
      helper.assertTrue(empty(level, base, top), "Inside something: " + icon);
      helper.assertFalse(empty(level, base, top - 1), "Nothing just under " + icon);
      helper.assertValueEqual(icon.name(), city.buildings().get(i).icon(), "icon");
      helper.assertValueEqual(icon.color(), city.buildings().get(i).color(), "color");
      helper.assertTrue(
          city.buildings().get(i).path().endsWith(icon.file()), "Not its name: " + icon);
      if (!city.buildings().get(i).lot())
        helper.assertTrue(byItsDoor(level, base, icon), "No door by " + icon);
      if (!city.buildings().get(i).lot())
        helper.assertTrue(overItsTop(level, base, icon), "Off to the side: " + icon);
    }
    helper.assertValueEqual(sent.streets().size(), city.streets().size(), "street names");
    for (CityIcons.Street s : sent.streets()) {
      BlockPos ground = BlockPos.containing(s.x(), s.y() - 1, s.z());
      helper.assertFalse(level.getBlockState(ground).isAir(), "Nothing under " + s);
      helper.assertTrue(level.getBlockState(ground.above()).isAir(), "Inside something: " + s);
    }
    ByteBuf wire = Unpooled.buffer();
    CityIcons.CODEC.encode(wire, sent);
    helper.assertValueEqual(CityIcons.CODEC.decode(wire), sent, "what arrived");
    helper.assertTrue(worlds(helper).city(Level.OVERWORLD).isEmpty(), "A city in the overworld");
    helper.succeed();
  }

  @GameTest
  public void signPostsNameTheirStreets(GameTestHelper helper) {
    CityStore.Entry entry = TestCities.save(server(helper), "posts", "nested-600");
    ServerLevel level = worlds(helper).open(entry);
    City city = worlds(helper).city(level.dimension()).orElseThrow().city();
    int height = SettingsLoader.signPosts().height();
    List<SignPost> posts = SignPost.of(city);
    helper.assertFalse(posts.isEmpty(), "No posts");
    for (SignPost p : posts)
      for (SignPost.Arm arm : List.of(p.side(), p.main())) {
        BlockPos at = new BlockPos(p.x() + arm.dx(), height, p.z() + arm.dz());
        if (!(level.getBlockEntity(at) instanceof SignBlockEntity sign))
          throw helper.assertionException("No sign for " + arm);
        for (SignTextSlot side : SignTextSlot.values()) {
          String says =
              sign.getText(side).getMessages(false).stream()
                  .map(Component::getString)
                  .collect(Collectors.joining());
          helper.assertValueEqual(says, arm.name(), "sign");
        }
      }
    helper.succeed();
  }

  @GameTest
  public void theMapReachesThePlayersGameWhole(GameTestHelper helper) {
    CityStore.Entry entry = TestCities.save(server(helper), "map", "edge-files");
    ServerLevel level = worlds(helper).open(entry);
    CityMapSent sent =
        CityMaps.of(level.dimension(), worlds(helper).city(level.dimension()).orElseThrow());
    ByteBuf wire = Unpooled.buffer();
    CityMapSent.CODEC.encode(wire, sent);
    helper.assertValueEqual(CityMapSent.CODEC.decode(wire), sent, "what arrived");
    Set<Byte> colors = new HashSet<>();
    for (byte b : CityMaps.picture(sent.map())) colors.add(b);
    helper.assertTrue(colors.size() > 4, "Only has the colors " + colors);
    helper.assertFalse(colors.contains((byte) 0), "Has holes");
    helper.succeed();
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

  private static boolean empty(ServerLevel level, BlockRect r, int y) {
    return BlockPos.betweenClosedStream(r.minX(), y, r.minZ(), r.maxX() - 1, y, r.maxZ() - 1)
        .allMatch(p -> level.getBlockState(p).isAir() || grew(level, p));
  }

  /** Whether grass, a flower or another wild plant has come up here. */
  private static boolean grew(BlockGetter level, BlockPos p) {
    return level.getBlockState(p).getBlock() instanceof VegetationBlock;
  }
}
