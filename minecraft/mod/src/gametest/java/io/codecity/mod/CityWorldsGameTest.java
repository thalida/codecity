package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityRenderer;
import io.codecity.core.store.CityStore;
import io.codecity.mod.mixin.MinecraftServerAccessor;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
    City city = TestCities.build("appears", "edge-files");
    CityRenderer renderer = new CityRenderer(city, CityWorlds.PAVING);
    BlockRect area = city.bounds().grow(80);
    int tallest = city.buildings().stream().mapToInt(b -> b.height()).max().orElseThrow();
    int seen = 0;
    BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++) {
      for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++) {
        Map<BlockPos, String> expected = new HashMap<>();
        renderer.renderChunk(cx, cz, (x, y, z, b) -> expected.put(new BlockPos(x, y, z), b));
        ChunkAccess chunk = level.getChunk(cx, cz);
        for (int i = 0; i < 256; i++) {
          for (int y = -10; y <= tallest + 2; y++) {
            pos.set(cx * 16 + i % 16, y, cz * 16 + i / 16);
            Block actual = chunk.getBlockState(pos).getBlock();
            String name = BuiltInRegistries.BLOCK.getKey(actual).toString();
            if (!name.equals(expected.getOrDefault(pos, "minecraft:air"))) {
              helper.fail("At " + pos + ": " + name + ", not " + expected.get(pos));
            }
            if (!name.equals("minecraft:air")) seen++;
          }
        }
      }
    }
    helper.assertTrue(seen > 10_000, "Only " + seen + " blocks");
    helper.succeed();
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
            new CityRenderer(TestCities.build("palette", "edge-files"), CityWorlds.PAVING)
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
  public void iconsReachThePlayersGameWhole(GameTestHelper helper) {
    CityStore.Entry entry = TestCities.save(server(helper), "icons", "edge-files");
    ServerLevel level = worlds(helper).open(entry);
    City city = worlds(helper).city(level.dimension()).orElseThrow();
    CityIcons sent = CityIcons.of(level.dimension(), city);
    helper.assertValueEqual(sent.icons().size(), city.buildings().size(), "icons");
    for (int i = 0; i < sent.icons().size(); i++) {
      CityIcons.Icon icon = sent.icons().get(i);
      BlockPos roof = BlockPos.containing(icon.x(), icon.y() - 1, icon.z());
      helper.assertFalse(level.getBlockState(roof).isAir(), "Nothing under " + icon);
      helper.assertTrue(level.getBlockState(roof.above()).isAir(), "Inside something: " + icon);
      helper.assertValueEqual(icon.name(), city.buildings().get(i).icon(), "icon");
    }
    ByteBuf wire = Unpooled.buffer();
    CityIcons.CODEC.encode(wire, sent);
    helper.assertValueEqual(CityIcons.CODEC.decode(wire), sent, "what arrived");
    helper.assertTrue(worlds(helper).city(Level.OVERWORLD).isEmpty(), "A city in the overworld");
    helper.succeed();
  }
}
