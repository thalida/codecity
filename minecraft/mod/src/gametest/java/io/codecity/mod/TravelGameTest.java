package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.tree.CityTree;
import io.codecity.mod.mixin.MinecraftServerAccessor;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.PlayerSpawnFinder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class TravelGameTest {
  /** The game runs ticks as fast as it can here, while a city loads in its own time. */
  private static final int LOADS = 40_000;

  private static MinecraftServer server(GameTestHelper helper) {
    return helper.getLevel().getServer();
  }

  /** Saved cities outlive a test run, so each needs a name of its own. */
  private static String repo(String kind) {
    return kind + Long.toString(System.nanoTime(), 36);
  }

  private static boolean inCity(TestPlayer player) {
    return CityWorlds.isCity(player.level().dimension());
  }

  private static boolean saved(MinecraftServer server, String repo) {
    RepoAddress address = new RepoAddress("https://github.com/test/" + repo, null);
    return CodeCityMod.services(server).cities().find(address).isPresent();
  }

  /** How far a player is from where people arrive, if that is on the plaza. */
  private static double fromPlaza(TestPlayer player) {
    Vec3 arrival = CityTravel.arrival(player.level()).at();
    BlockRect plaza =
        worlds(player).city(player.level().dimension()).orElseThrow().city().plaza();
    check(plaza.contains((int) Math.floor(arrival.x), (int) Math.floor(arrival.z)), "Off it");
    return player.position().distanceTo(arrival);
  }

  private static CityWorlds worlds(TestPlayer player) {
    return CodeCityMod.services(player.level().getServer()).worlds();
  }

  private static void check(boolean ok, String otherwise) {
    if (!ok) throw new IllegalStateException(otherwise);
  }

  @GameTest(maxTicks = LOADS)
  public void visitBuildsAndEnters(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.visit("test/" + repo("visit"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              check(fromPlaza(player) < 0.01, "At " + player.position());
              // The main street starts where the plaza ends, so it's ahead at the far side.
              Vec3 ahead = player.position().add(player.getLookAngle().scale(30));
              check(onMainStreet(player, ahead), "Looks at " + ahead);
              check(!player.level().getBlockState(player.blockPosition().below()).isAir(), "Air");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void aClickOnTheMapGoesThere(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.visit("test/" + repo("click"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              CityDrawing city = worlds(player).city(player.level().dimension()).orElseThrow();
              for (CityBuilding b : city.city().buildings()) {
                click(player, b.base());
                Vec3 door = city.buildings().door(b);
                check(player.position().distanceTo(door) < 8, b.path() + ": " + player.position());
                check(standsFree(player), "Stuck at " + b.path());
                Vec3 ahead = player.position().add(player.getLookAngle());
                check(ahead.distanceTo(door) < player.position().distanceTo(door), "Looks away");
              }
              for (CityStreets.Entrance e : city.streets().entrances()) {
                BlockRect road = e.street().road();
                click(player, road);
                check(road.grow(6).contains(player.getBlockX(), player.getBlockZ()), "Off a street");
                check(standsFree(player), "Stuck on " + e.street().street().path());
              }
              click(player, city.city().plaza());
              check(fromPlaza(player) < 7, "At " + player.position());
              BlockRect portal = MapRoom.wayBack(player.level().getServer(), city.city().plaza());
              click(player, portal);
              Vec3 middle =
                  new Vec3(
                      (portal.minX() + portal.maxX()) / 2.0, player.getY(),
                      (portal.minZ() + portal.maxZ()) / 2.0);
              check(looksAt(player, middle) && standsFree(player), "Not at the portal");
              check(!MapRoom.isWayBack(player), "Already in the portal");
              check(!city.city().trees().isEmpty(), "No trees");
              for (CityTree t : city.city().trees()) {
                MapTravel.go(player, new MapTravel.Go(t.x(), t.z()));
                Vec3 trunk = new Vec3(t.x() + 0.5, player.getY(), t.z() + 0.5);
                double far = player.position().distanceTo(trunk);
                check(far > t.width() / 2 && far < t.width() + t.height() + 10, "Far off: " + far);
                check(looksAt(player, trunk) && standsFree(player), "Stuck at " + t);
              }
              Vec3 was = player.position();
              MapTravel.go(player, new MapTravel.Go(1_000_000, 1_000_000));
              check(player.position().equals(was), "Went where nothing is");
              player.leave();
            })
        .thenSucceed();
  }

  private static void click(TestPlayer player, BlockRect at) {
    MapTravel.go(
        player,
        new MapTravel.Go((at.minX() + at.maxX()) / 2, (at.minZ() + at.maxZ()) / 2));
  }

  private static boolean looksAt(TestPlayer player, Vec3 at) {
    Vec3 to = at.subtract(player.position()).normalize();
    return player.getLookAngle().multiply(1, 0, 1).normalize().dot(to) > 0.9;
  }

  private static boolean standsFree(TestPlayer player) {
    return player.level().noCollision(player.getBoundingBox());
  }

  private static boolean onMainStreet(TestPlayer player, Vec3 at) {
    City city = worlds(player).city(player.level().dimension()).orElseThrow().city();
    return city.streets().stream()
        .anyMatch(
            s ->
                city.folder(s).isRepo()
                    && s.base().contains((int) Math.floor(at.x), (int) Math.floor(at.z)));
  }

  private static int maps(TestPlayer player) {
    int maps = 0;
    for (ItemStack s : player.getInventory())
      if (s.has(DataComponents.MAP_ID)) maps += s.getCount();
    return maps;
  }

  /** Until the city has drawn its map, there is nothing to give. */
  private static boolean mapped(TestPlayer player) {
    return inCity(player)
        && player.level().getMapData(CityMaps.id(player.level().dimension())) != null;
  }

  /** The old world goes too, or every visit would leave one behind. */
  @GameTest(maxTicks = LOADS)
  public void visitingAgainBuildsTheCityAgain(GameTestHelper helper) {
    String repo = repo("again");
    TestPlayer player = TestPlayer.join(server(helper));
    player.visit("test/" + repo);
    ServerLevel[] first = new ServerLevel[1];
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              first[0] = player.level();
              CityTravel.goBack(player);
              check(!inCity(player), "Still in the city");
              player.visit("https://github.com/Test/" + repo + ".git");
            })
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not back in the city"))
        .thenExecute(
            () -> {
              check(FakeCodeCity.requests(repo) == 2, "Didn't ask the server again");
              check(player.level() != first[0], "In the old world");
              check(
                  CityMaps.id(player.level().dimension()).equals(CityMaps.id(first[0].dimension())),
                  "Another map");
              player.leave();
            })
        .thenWaitUntil(
            () ->
                helper.assertTrue(
                    server(helper).getLevel(first[0].dimension()) == null
                        && !Files.exists(folder(helper, first[0])),
                    "The old world is still there"))
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void aCityIsLostOnceEveryoneLeft(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.visit("test/" + repo("lost"));
    ServerLevel[] first = new ServerLevel[1];
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(mapped(player), "No map"))
        .thenExecute(
            () -> {
              first[0] = player.level();
              player.visit("test/" + repo("next"));
            })
        .thenWaitUntil(
            () ->
                helper.assertTrue(
                    inCity(player) && player.level() != first[0] && mapped(player), "Not there"))
        .thenExecute(() -> check(maps(player) == 1, "Has " + maps(player)))
        .thenWaitUntil(
            () ->
                helper.assertTrue(
                    server(helper).getLevel(first[0].dimension()) == null
                        && !Files.exists(folder(helper, first[0])),
                    "The first city is still there"))
        .thenExecute(
            () -> {
              check(server(helper).getLevel(player.level().dimension()) != null, "Lost this one");
              player.leave();
            })
        .thenSucceed();
  }

  private static Path folder(GameTestHelper helper, ServerLevel level) {
    return ((MinecraftServerAccessor) server(helper))
        .codecity$storage()
        .getDimensionPath(level.dimension());
  }

  @GameTest(maxTicks = LOADS)
  public void aFriendJoinsTheCityAsItIs(GameTestHelper helper) {
    String repo = repo("friends");
    TestPlayer player = TestPlayer.join(server(helper));
    TestPlayer friend = TestPlayer.join(server(helper));
    player.visit("test/" + repo);
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(() -> friend.visit("test/" + repo))
        .thenWaitUntil(() -> helper.assertTrue(inCity(friend), "The friend isn't there"))
        .thenExecute(
            () -> {
              check(friend.level() == player.level(), "Not together");
              check(FakeCodeCity.requests(repo) == 1, "Built it again around them");
              player.leave();
              friend.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void withoutCodeCityTheSavedCityOpens(GameTestHelper helper) {
    String repo = repo("once");
    TestPlayer player = TestPlayer.join(server(helper));
    player.visit("test/" + repo);
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              CityTravel.goBack(player);
              player.visit("test/" + repo);
            })
        .thenWaitUntil(
            () -> helper.assertTrue(player.wasTold("as it was last built"), "" + player.told))
        .thenExecute(
            () -> {
              check(inCity(player), "Not back in the city");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void oldBuildingsHaveBats(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    CityBats bats = CodeCityMod.services(server(helper)).bats();
    ServerLevel[] city = {null};
    player.visit("test/" + repo("lively"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              city[0] = player.level();
            })
        .thenExecute(
            () -> {
              City here = worlds(player).city(city[0].dimension()).orElseThrow().city();
              go(
                  player,
                  here.buildings().stream()
                      .filter(b -> CityBats.many(here.file(b)) > 1)
                      .max(Comparator.comparingDouble(b -> here.file(b).work().wear()))
                      .orElseThrow()
                      .base());
            })
        .thenWaitUntil(() -> helper.assertFalse(bats.homes(city[0]).isEmpty(), "No bats"))
        .thenExecute(
            () -> {
              City here = worlds(player).city(city[0].dimension()).orElseThrow().city();
              List<CityBuilding> homes = bats.homes(city[0]);
              for (CityBuilding b : homes)
                check(
                    Collections.frequency(homes, b) <= CityBats.many(here.file(b)),
                    "Too many bats at " + b);
              check(homes.size() > homes.stream().distinct().count(), "Never more than one bat");
              CityTravel.goBack(player);
            })
        .thenWaitUntil(() -> helper.assertTrue(bats.homes(city[0]).isEmpty(), "Bats stayed"))
        .thenExecute(
            () -> {
              player.leave();
            })
        .thenSucceed();
  }

  private static void go(TestPlayer player, BlockRect to) {
    player.teleportTo(
        player.level(), (to.minX() + to.maxX()) / 2.0, 40, (to.minZ() + to.maxZ()) / 2.0, Set.of(),
        0, 0, true);
  }

  @GameTest(maxTicks = LOADS)
  public void failedLoadMovesNobody(GameTestHelper helper) {
    String repo = repo("down");
    TestPlayer player = TestPlayer.join(server(helper));
    player.visit("test/" + repo);
    helper
        .startSequence()
        .thenWaitUntil(
            () -> helper.assertTrue(player.wasTold("Can't reach CodeCity"), "" + player.told))
        .thenExecute(
            () -> {
              check(!inCity(player), "Moved");
              check(!saved(server(helper), repo), "Saved a city");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void leftWhileLoading(GameTestHelper helper) {
    String repo = repo("slow");
    TestPlayer player = TestPlayer.join(server(helper));
    player.visit("test/" + repo);
    helper
        .startSequence()
        .thenWaitUntil(
            () -> helper.assertTrue(FakeCodeCity.requests(repo) == 1, "Hasn't asked yet"))
        .thenExecute(
            () -> {
              player.leave();
              FakeCodeCity.release(repo);
            })
        .thenWaitUntil(() -> helper.assertTrue(saved(server(helper), repo), "Not saved"))
        .thenIdle(5)
        .thenExecute(() -> check(!inCity(player), "Moved a player who left"))
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void theLastCityPickedIsTheOneTheyComeTo(GameTestHelper helper) {
    String first = repo("slow");
    String last = repo("last");
    TestPlayer player = TestPlayer.join(server(helper));
    TestPlayer friend = TestPlayer.join(server(helper));
    player.visit("test/" + first);
    friend.visit("test/" + first);
    ServerLevel[] there = {null};
    helper
        .startSequence()
        .thenWaitUntil(
            () -> helper.assertTrue(FakeCodeCity.requests(first) == 1, "Hasn't asked yet"))
        .thenExecute(() -> player.visit("test/" + last))
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              there[0] = player.level();
              check(name(player).equals("test/" + last), "In " + name(player));
              check(!inCity(friend), "The friend came along");
              FakeCodeCity.release(first);
            })
        .thenWaitUntil(() -> helper.assertTrue(inCity(friend), "The friend's load stopped"))
        .thenIdle(5)
        .thenExecute(
            () -> {
              check(name(friend).equals("test/" + first), "In " + name(friend));
              check(player.level() == there[0], "Moved on to the first city");
              player.leave();
              friend.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void nobodyIsTakenAnywhereAfterClosingTheAtlas(GameTestHelper helper) {
    String repo = repo("slow");
    TestPlayer player = TestPlayer.join(server(helper));
    TestPlayer friend = TestPlayer.join(server(helper));
    player.visit("test/" + repo);
    friend.visit("test/" + repo);
    helper
        .startSequence()
        .thenWaitUntil(
            () -> helper.assertTrue(FakeCodeCity.requests(repo) == 1, "Hasn't asked yet"))
        .thenExecute(
            () -> {
              CityTravel.stay(player);
              FakeCodeCity.release(repo);
            })
        .thenWaitUntil(() -> helper.assertTrue(inCity(friend), "The friend's load stopped"))
        .thenIdle(10)
        .thenExecute(
            () -> {
              check(!inCity(player), "Taken there anyway");
              player.leave();
              friend.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void aCityNobodyWaitsForIsNotLoaded(GameTestHelper helper) {
    String first = repo("slow");
    TestPlayer player = TestPlayer.join(server(helper));
    player.visit("test/" + first);
    helper
        .startSequence()
        .thenWaitUntil(
            () -> helper.assertTrue(FakeCodeCity.requests(first) == 1, "Hasn't asked yet"))
        .thenExecute(
            () -> {
              player.visit("test/" + repo("last"));
              FakeCodeCity.release(first);
            })
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenIdle(10)
        .thenExecute(
            () -> {
              check(!saved(server(helper), first), "Loaded it anyway");
              player.leave();
            })
        .thenSucceed();
  }

  private static String name(TestPlayer player) {
    return worlds(player).city(player.level().dimension()).orElseThrow().city().name();
  }

  /** The book has a city's map even if the one that was kept can't be read. */
  @GameTest(maxTicks = LOADS)
  public void aBrokenMapIsDrawnAgain(GameTestHelper helper) {
    MinecraftServer server = server(helper);
    TestPlayer player = TestPlayer.join(server);
    player.visit("test/" + repo("drawn"));
    var cities = CodeCityMod.services(server).cities();
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(mapped(player), "No map"))
        .thenExecute(
            () -> {
              int number = CityWorlds.number(player.level().dimension());
              CityMap before = Atlas.map(server, number).orElseThrow();
              try {
                cities.saveMap(number, new byte[] {1, 2, 3});
              } catch (IOException e) {
                throw new UncheckedIOException(e);
              }
              check(Atlas.kept(cities, number).isEmpty(), "Read a broken map");
              CityMap again = Atlas.map(server, number).orElseThrow();
              check(again.houses().equals(before.houses()), "Another city");
              check(Atlas.kept(cities, number).isPresent(), "Didn't keep it");
              player.leave();
            })
        .thenSucceed();
  }

  private static ServerLevel lobby(GameTestHelper helper) {
    return CityWorlds.home(server(helper));
  }

  private static CityDrawing drawn(ServerLevel level) {
    return CodeCityMod.services(level.getServer()).worlds().city(level.dimension()).orElseThrow();
  }

  private static long has(TestPlayer player, Item what) {
    int all = 0;
    for (ItemStack s : player.getInventory()) if (s.is(what)) all += s.getCount();
    return all;
  }

  private static void start(TestPlayer player) {
    Vec3 at = CityTravel.arrival(player.level()).at();
    player.teleportTo(player.level(), at.x, at.y, at.z, Set.of(), 180, 0, true);
  }

  @GameTest
  public void aNewWorldIsSetUpOnce(GameTestHelper helper) {
    ServerLevel lobby = lobby(helper);
    helper.assertTrue(CityWorlds.isLobby(lobby), "Not a lobby");
    helper.assertFalse(lobby.dimensionType().hasFixedTime(), "No day and night");
    helper.assertTrue(server(helper).findRespawnDimension() == lobby, "Starts somewhere else");
    for (var normal : List.of(Level.OVERWORLD, Level.NETHER, Level.END)) {
      ServerLevel level = server(helper).getLevel(normal);
      helper.assertTrue(level != null, "No " + normal.identifier());
      helper.assertFalse(CityWorlds.isOurs(level), "Ours: " + normal.identifier());
    }
    var rules = server(helper).getGameRules();
    helper.assertTrue(rules.get(GameRules.ADVANCE_WEATHER), "No weather");
    helper.assertFalse(rules.get(GameRules.SPAWN_PHANTOMS), "Phantoms");
    helper.assertTrue(rules.get(GameRules.KEEP_INVENTORY), "Loses things");
    Vec3 at = CityTravel.arrival(lobby).at();
    helper.assertFalse(
        lobby.getBlockState(BlockPos.containing(at).below()).isAir(), "Nothing to stand on");
    Vec3 starts = PlayerSpawnFinder.findSpawn(lobby, BlockPos.containing(at)).getNow(Vec3.ZERO);
    helper.assertTrue(starts.distanceTo(at) < 1, "Starts at " + starts + ", not " + at);
    helper.succeed();
  }

  @GameTest(maxTicks = 60)
  public void weatherMovesOnOncePerTickForAllWorlds(GameTestHelper helper) {
    var weather = server(helper).getWeatherData();
    weather.setClearWeatherTime(0);
    weather.setRainTime(10_000);
    helper.runAfterDelay(
        40,
        () -> {
          int gone = 10_000 - weather.getRainTime();
          helper.assertTrue(gone >= 38 && gone <= 42, "Moved on " + gone + " in 40 ticks");
          helper.succeed();
        });
  }

  @GameTest(maxTicks = 60)
  public void timeMovesOnInCities(GameTestHelper helper) {
    var clocks = server(helper).registryAccess().lookupOrThrow(Registries.WORLD_CLOCK);
    var clock = server(helper).clockManager().getInstance(clocks.getOrThrow(CityWorlds.CLOCK));
    long before = clock.totalTicks();
    double rate = 20 / SettingsLoader.skyDay().minutes();
    helper.runAfterDelay(
        40,
        () -> {
          long gone = clock.totalTicks() - before;
          helper.assertTrue(Math.abs(gone - 40 * rate) <= 3, "Moved on " + gone);
          helper.succeed();
        });
  }

  private static BlockPos portal(TestPlayer player) {
    var plaza = worlds(player).city(player.level().dimension()).orElseThrow().city().plaza();
    BlockPos at = MapRoom.area(player.level().getServer(), plaza, false).getCenter().atY(1);
    for (BlockPos b : BlockPos.withinManhattan(at, 3))
      if (player.level().getBlockState(b).is(Blocks.NETHER_PORTAL)) return b.immutable();
    throw new IllegalStateException("No portal");
  }

  private static BlockPos atlas(ServerLevel lobby) {
    BlockRect room = drawn(lobby).city().plaza();
    int top = MapRoom.top(lobby.getServer());
    for (BlockPos at :
        BlockPos.betweenClosed(
            room.minX(), CityBuildings.STREET, room.minZ(), room.maxX() - 1, top, room.maxZ() - 1))
      if (Atlas.isOne(lobby, at)) return at.immutable();
    throw new IllegalStateException("No atlas");
  }

  /** The atlas adds a repo and leads there. The portal there leads back, and then it's listed. */
  @GameTest(maxTicks = LOADS)
  public void theAtlasLeadsThereAndAPortalBack(GameTestHelper helper) {
    String repo = "test/" + repo("atlas");
    TestPlayer player = TestPlayer.join(server(helper));
    BlockPos at = atlas(lobby(helper));
    var used =
        UseBlockCallback.EVENT
            .invoker()
            .interact(
                player, player.level(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    check(used == InteractionResult.SUCCESS, "The atlas did nothing");
    Atlas.type(player, "nonsense");
    Atlas.type(player, repo);
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(mapped(player), "Not in the city"))
        .thenExecute(
            () -> {
              check(maps(player) == 1, "Lent " + maps(player));
              BlockPos back = portal(player);
              var portal = (Portal) Blocks.NETHER_PORTAL;
              check(
                  portal.getPortalDestination(player.level(), player, back) == null,
                  "The game's own way through the portal leads somewhere");
              player.teleportTo(back.getX() + 0.5, back.getY(), back.getZ() + 0.5);
            })
        .thenWaitUntil(() -> helper.assertTrue(!inCity(player), "The portal leads nowhere"))
        .thenIdle(3)
        .thenExecute(() -> check(maps(player) == 0, "Kept what was lent"))
        .thenWaitUntil(
            () -> {
              Atlas.City city =
                  Atlas.cities(player).stream()
                      .filter(c -> c.name().equals(repo)).findFirst().orElseThrow();
              var cities = CodeCityMod.services(server(helper)).cities();
              helper.assertTrue(Atlas.kept(cities, city.number()).isPresent(), "No map");
            })
        .thenExecute(
            () ->
                Atlas.choose(
                    player,
                    Atlas.cities(player).stream()
                        .filter(c -> c.name().equals(repo)).findFirst().orElseThrow().number()))
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not there again"))
        .thenExecute(player::leave)
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void whoFallsOffAnIslandIsBackInTheLobby(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.visit("test/" + repo("fall"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenWaitUntil(
            () ->
                helper.assertTrue(
                    player.level().getWorldBorder().getSize() < 10_000, "No wall around it"))
        .thenExecute(
            () -> {
              BlockRect land = drawn(player.level()).ground().land();
              var wall = player.level().getWorldBorder();
              check(wall.getMinX() < land.minX() && wall.getMaxX() > land.maxX(), "Too near");
              player.hasLoaded();
              player.setGameMode(GameType.ADVENTURE);
              var hurts = player.damageSources();
              for (var by : List.of(hurts.flyIntoWall(), hurts.fall(), hurts.lava()))
                check(!player.hurtServer(player.level(), by, 5), by + " hurts");
              player.teleportTo(land.minX() - 5, CityWorlds.MIN_Y - 5, land.minZ() - 5);
            })
        .thenWaitUntil(() -> helper.assertTrue(!inCity(player), "Still falling"))
        .thenIdle(3)
        .thenExecute(
            () -> {
              Vec3 start = CityTravel.arrival(lobby(helper)).at();
              check(player.position().distanceTo(start) < 1, "At " + player.position());
              check(player.getHealth() == player.getMaxHealth(), "Hurt");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void theLobbyGivesBackWhatIsMissing(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.setGameMode(GameType.SURVIVAL);
    ItemStack bread = new ItemStack(Items.BREAD, 5);
    MapId[] there = {null};
    helper
        .startSequence()
        .thenWaitUntil(
            () -> helper.assertTrue(has(player, Items.FIREWORK_ROCKET) == 1, "No rocket"))
        .thenExecute(
            () -> {
              check(maps(player) == 0, "Has a map of nothing");
              check(player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA), "No wings on");
              var found = server(helper).getAdvancements()
                  .get(Identifier.withDefaultNamespace("end/elytra"));
              check(!player.getAdvancements().getOrStartProgress(found).isDone(), "Praised for it");
              player.getInventory().add(bread);
              player.visit("test/" + repo("gifts"));
            })
        .thenWaitUntil(() -> helper.assertTrue(mapped(player), "No map"))
        .thenExecute(
            () -> {
              check(maps(player) == 1, "Has " + maps(player));
              check(CityMaps.isOne(player.getOffhandItem()), "Map not in the other hand");
              there[0] = CityMaps.id(player.level().dimension());
              check(carries(player, there[0]), "Another city's map");
              for (int i = 0; i < player.getInventory().getContainerSize(); i++)
                if (!player.getInventory().getItem(i).is(Items.BREAD))
                  player.getInventory().setItem(i, ItemStack.EMPTY);
              CityTravel.goBack(player);
            })
        .thenIdle(3)
        .thenExecute(
            () -> {
              check(has(player, Items.ELYTRA) == 1, "No new wings");
              check(has(player, Items.FIREWORK_ROCKET) == 1, "No new rocket");
              check(has(player, Items.BREAD) == 5, "Lost their own things");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void whoLeftInACityThatIsGoneStartsInTheLobby(GameTestHelper helper) {
    MinecraftServer server = server(helper);
    TestPlayer player = TestPlayer.join(server);
    TestPlayer[] again = {null};
    player.visit("test/" + repo("gone"));
    ServerLevel[] city = {null};
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenIdle(3)
        .thenExecute(
            () -> {
              city[0] = player.level();
              player.snapTo(300, -20, 300);
              player.leave();
            })
        .thenWaitUntil(
            () ->
                helper.assertTrue(
                    server.getLevel(city[0].dimension()) == null, "The city is still there"))
        .thenExecute(() -> again[0] = TestPlayer.join(server, player.getUUID()))
        .thenIdle(3)
        .thenExecute(
            () -> {
              Vec3 at = again[0].position();
              check(at.distanceTo(CityTravel.arrival(lobby(helper)).at()) < 1, "At " + at);
              again[0].leave();
            })
        .thenSucceed();
  }

  private static boolean carries(TestPlayer player, MapId id) {
    return player.getInventory().contains(i -> id.equals(i.get(DataComponents.MAP_ID)));
  }

  @GameTest(maxTicks = 200)
  public void theRocketNeverRunsOutAndNobodyGetsHungry(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.setGameMode(GameType.SURVIVAL);
    helper
        .startSequence()
        .thenWaitUntil(
            () -> helper.assertTrue(has(player, Items.FIREWORK_ROCKET) == 1, "No rocket"))
        .thenExecute(
            () -> {
              int slot = 0;
              while (!player.getInventory().getItem(slot).is(Items.FIREWORK_ROCKET)) slot++;
              player.getInventory().setSelectedSlot(slot);
              player.getFoodData().setFoodLevel(3);
              player.startFallFlying();
              for (int i = 0; i < 3; i++) {
                ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
                var used = player.gameMode.useItem(
                    player, player.level(), held, InteractionHand.MAIN_HAND);
                check(used.consumesAction(), "Didn't fire");
              }
            })
        .thenIdle(3)
        .thenExecute(
            () -> {
              check(has(player, Items.FIREWORK_ROCKET) == 1, "Has " + has(player, Items.FIREWORK_ROCKET));
              check(player.getFoodData().getFoodLevel() == 20, "Hungry");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = LOADS)
  public void whoDiesInACityStartsOverInTheLobby(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.setGameMode(GameType.SURVIVAL);
    player.getInventory().add(new ItemStack(Items.BREAD));
    ServerPlayer[] again = {null};
    player.visit("test/" + repo("death"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(mapped(player), "No map"))
        .thenExecute(
            () -> {
              player.hasLoaded();
              player.hurtServer(
                  player.level(), player.damageSources().genericKill(), Float.MAX_VALUE);
              check(!player.isAlive(), "Can't die");
              ServerPlayer now =
                  server(helper).getPlayerList()
                      .respawn(player, false, Entity.RemovalReason.KILLED);
              check(CityWorlds.isLobby(now.level()), "In " + now.level().dimension());
              check(now.getInventory().contains(i -> i.is(Items.BREAD)), "Lost their things");
              again[0] = now;
            })
        .thenIdle(3)
        .thenExecute(
            () -> {
              check(again[0].gameMode() == GameType.ADVENTURE, "In " + again[0].gameMode());
              server(helper).getPlayerList().remove(again[0]);
            })
        .thenSucceed();
  }

  /** Cities are for looking around: doors open, but nothing is built or broken. */
  @GameTest(maxTicks = LOADS)
  public void nobodyInSurvivalChangesAnything(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.setGameMode(GameType.SURVIVAL);
    player.visit("test/" + repo("explore"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenIdle(3)
        .thenExecute(
            () -> {
              check(player.gameMode() == GameType.ADVENTURE, "In " + player.gameMode());
              ServerLevel city = player.level();
              BlockPos ground = player.blockPosition().below().north(2);
              click(player, ground, new ItemStack(Items.STONE));
              check(city.getBlockState(ground.above()).isAir(), "Built in a city");
              player.gameMode.destroyBlock(ground);
              check(!city.getBlockState(ground).isAir(), "Broke a city");
              BlockPos door = ground.above();
              city.setBlock(door, Blocks.OAK_FENCE_GATE.defaultBlockState(), Block.UPDATE_ALL);
              click(player, door, ItemStack.EMPTY);
              check(
                  city.getBlockState(door).getValue(BlockStateProperties.OPEN), "Can't open things");
              CityTravel.goBack(player);
            })
        .thenIdle(3)
        .thenExecute(
            () -> {
              check(player.gameMode() == GameType.ADVENTURE, "In " + player.gameMode());
              player.leave();
            })
        .thenSucceed();
  }

  private static void click(TestPlayer player, BlockPos at, ItemStack with) {
    player.setItemInHand(InteractionHand.MAIN_HAND, with);
    player.gameMode.useItemOn(
        player, player.level(), with, InteractionHand.MAIN_HAND,
        new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
  }

  @GameTest
  public void aMistypedRepoLeadsNowhere(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    Atlas.type(player, "file:///etc/passwd");
    var going = CodeCityMod.services(server(helper)).going();
    check(!going.containsKey(player.getUUID()), "On the way to it");
    player.leave();
    helper.succeed();
  }
}
