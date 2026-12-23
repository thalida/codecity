package io.codecity.mod;

import com.mojang.brigadier.CommandDispatcher;
import io.codecity.core.render.BlockRect;
import io.codecity.core.style.BuildingAssembler;
import io.codecity.core.style.BuildingModel;
import io.codecity.core.style.Condition;
import io.codecity.core.style.Kit;
import io.codecity.core.style.Materials;
import io.codecity.core.style.SampleStreet;
import io.codecity.core.style.SampleStreet.Sample;
import io.codecity.core.style.Style;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.Vec3;

public class SampleGameTest {
  /** Tests tick far faster than chunks load, so this is a few seconds, not half an hour. */
  private static final int LIVE = 40_000;
  private static final Vec3 PLAZA = new Vec3(-51.5, 1, 0.5);

  private static MinecraftServer server(GameTestHelper helper) {
    return helper.getLevel().getServer();
  }

  private static void check(boolean ok, String otherwise) {
    if (!ok) throw new IllegalStateException(otherwise);
  }

  private static TestPlayer visitor(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity sample");
    check(player.level().dimension() == CityWorlds.SAMPLE, "In " + player.level().dimension());
    return player;
  }

  @GameTest(maxTicks = 400)
  public void sampleOpens(GameTestHelper helper) {
    TestPlayer player = visitor(helper);
    helper.assertTrue(player.position().distanceTo(PLAZA) < 0.01, "At " + player.position());
    helper.assertValueEqual(player.getYRot(), -90f, "facing");
    BlockPos below = player.blockPosition().below();
    helper.assertFalse(player.level().getBlockState(below).isAir(), "Nothing underfoot");
    helper.assertTrue(CityWorlds.isCity(CityWorlds.SAMPLE), "Not seen as a city");
    player.leave();
    helper.succeed();
  }

  @GameTest
  public void onlyOperatorsSeeTheSample(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    var dispatcher = new CommandDispatcher<CommandSourceStack>();
    CodeCityCommands.register(dispatcher);
    var command = dispatcher.getRoot().getChild("codecity").getChild("sample");
    var anyone = player.createCommandSourceStack().withPermission(PermissionSet.NO_PERMISSIONS);
    helper.assertFalse(command.canUse(anyone), "Anyone can");
    helper.assertTrue(command.canUse(player.operator()), "Operators can't");
    player.leave();
    helper.succeed();
  }

  /** Checked once live, since that is when blocks join up and any that can't stay put drop. */
  @GameTest(maxTicks = LIVE)
  public void sampleMatchesTheKit(GameTestHelper helper) {
    TestPlayer player = visitor(helper);
    ServerLevel level = player.level();
    var steps = helper.startSequence();
    for (int number : new int[] {1, 13, 40}) {
      Sample sample = SampleStreet.samples().get(number - 1);
      BlockRect base = sample.building().base();
      steps
          .thenExecute(() -> keepLive(level, base.grow(1)))
          .thenWaitUntil(() -> helper.assertTrue(isLive(level, base), "Not live yet"))
          .thenIdle(5)
          .thenExecute(() -> compare(level, sample));
    }
    steps.thenExecute(player::leave).thenSucceed();
  }

  /** The test server's view distance is 0, so nothing round a player goes live by itself. */
  private static void keepLive(ServerLevel level, BlockRect area) {
    for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++) {
      for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++) {
        level.setChunkForced(cx, cz, true);
      }
    }
  }

  private static boolean isLive(ServerLevel level, BlockRect r) {
    return level.isPositionEntityTicking(new BlockPos(r.minX(), 1, r.minZ()))
        && level.isPositionEntityTicking(new BlockPos(r.maxX(), 1, r.maxZ()));
  }

  private static void compare(ServerLevel level, Sample sample) {
    BuildingModel model = BuildingAssembler.build(sample.building(), sample.look());
    BlockRect area = model.area();
    for (int y = 1; y <= sample.building().height(); y++) {
      for (int z = area.minZ(); z < area.maxZ(); z++) {
        for (int x = area.minX(); x < area.maxX(); x++) {
          String expected = model.get(x, y, z);
          expected = expected == null ? "minecraft:air" : expected.replaceAll("\\[.*", "");
          BlockState actual = level.getBlockState(new BlockPos(x, y, z));
          String name = BuiltInRegistries.BLOCK.getKey(actual.getBlock()).toString();
          String where = sample.label() + " at " + x + " " + y + " " + z;
          check(name.equals(expected), where + ": " + name + ", not " + expected);
        }
      }
    }
  }

  @GameTest(maxTicks = LIVE)
  public void panesJoinUp(GameTestHelper helper) {
    TestPlayer player = visitor(helper);
    Sample sample = SampleStreet.samples().getFirst();
    BlockRect base = sample.building().base();
    keepLive(player.level(), base.grow(1));
    helper
        .startSequence()
        .thenWaitUntil(
            () -> {
              int panes = 0;
              for (int x = base.minX() + 1; x < base.maxX() - 1; x++) {
                for (int y = 1; y <= sample.building().height(); y++) {
                  BlockPos pos = new BlockPos(x, y, base.maxZ() - 1);
                  BlockState state = player.level().getBlockState(pos);
                  if (!(state.getBlock() instanceof IronBarsBlock)) continue;
                  if (player.level().getBlockState(pos.west()).isAir()) continue;
                  panes++;
                  helper.assertTrue(state.getValue(CrossCollisionBlock.WEST), state + " at " + pos + " beside " + player.level().getBlockState(pos.west()));
                }
              }
              helper.assertTrue(panes > 0, "No panes to check");
            })
        .thenExecute(player::leave)
        .thenSucceed();
  }

  @GameTest(maxTicks = 400)
  public void everyKitBlockExists(GameTestHelper helper) {
    Set<String> blocks = new HashSet<>();
    for (Style style : Style.values()) {
      for (int seed = 0; seed < 100; seed++) {
        Materials materials = Kit.of(style).materials(seed);
        for (String role : materials.roles()) {
          for (Condition condition : Condition.values()) {
            blocks.add(materials.block(role, condition, seed).replaceAll("\\{\\w+}", "north"));
          }
        }
      }
    }
    for (Sample s : SampleStreet.samples()) {
      blocks.addAll(BuildingAssembler.build(s.building(), s.look()).palette());
    }
    var unknown = blocks.stream().filter(b -> CityChunkGenerator.parse(b).isEmpty()).sorted();
    helper.assertValueEqual(unknown.toList().toString(), "[]", "unknown blocks");
    helper.assertTrue(blocks.size() > 150, "Only " + blocks.size());
    helper.succeed();
  }

  @GameTest(maxTicks = 400)
  public void labelShows(GameTestHelper helper) {
    TestPlayer player = visitor(helper);
    BlockRect base = SampleStreet.samples().get(6).building().base();
    player.teleportTo((base.minX() + base.maxX()) / 2.0, 1, base.maxZ() + 1.5);
    helper
        .startSequence()
        .thenWaitUntil(
            () ->
                helper.assertTrue(
                    player.wasTold("7: Victorian, medium, lived-in"), "Told " + player.told))
        .thenExecute(player::leave)
        .thenSucceed();
  }

  @GameTest(maxTicks = 400)
  public void homeFromTheSample(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    Vec3 before = player.position();
    player.run("codecity sample");
    helper.assertTrue(player.level().dimension() == CityWorlds.SAMPLE, "Didn't go");
    player.run("codecity home");
    helper.assertTrue(player.level() == server(helper).overworld(), "Not in the overworld");
    helper.assertTrue(player.position().distanceTo(before) < 0.01, "At " + player.position());
    player.leave();
    helper.succeed();
  }

  /** On a world of its own: other tests have players standing in this one's sample. */
  @GameTest
  public void freshAfterARestart(GameTestHelper helper) throws IOException {
    Path saves = Files.createTempDirectory("codecity-sample");
    try (var storage = LevelStorageSource.createDefault(saves).createAccess("world")) {
      Path sample = storage.getDimensionPath(CityWorlds.SAMPLE);
      Path city = storage.getDimensionPath(CityWorlds.key(1));
      for (Path world : new Path[] {sample, city}) {
        Files.createDirectories(world.resolve("region"));
        Files.writeString(world.resolve("region/r.0.0.mca"), "blocks");
      }
      CityWorlds.clearSample(storage);
      helper.assertFalse(Files.exists(sample), "The old street is still there");
      helper.assertTrue(Files.exists(city.resolve("region/r.0.0.mca")), "Lost a city");
      CityWorlds.clearSample(storage);
    }
    helper.succeed();
  }
}
