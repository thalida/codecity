package io.codecity.mod;

import com.mojang.brigadier.CommandDispatcher;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.TravelStore;
import io.codecity.mod.mixin.MinecraftServerAccessor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.stats.Stats;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.phys.Vec3;

public class TravelGameTest {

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

  @GameTest(maxTicks = 400)
  public void visitBuildsAndEnters(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity visit test/" + repo("visit"));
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

  private static boolean onMainStreet(TestPlayer player, Vec3 at) {
    return worlds(player).city(player.level().dimension()).orElseThrow().city().streets().stream()
        .anyMatch(
            s -> s.root() && s.base().contains((int) Math.floor(at.x), (int) Math.floor(at.z)));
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

  @GameTest(maxTicks = 400)
  public void aVisitGivesAMapOnlyIfItIsSetTo(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity visit test/" + repo("mapped"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(mapped(player), "No map"))
        .thenExecute(
            () -> {
              int given = SettingsLoader.givesMap() ? 1 : 0;
              check(maps(player) == given, "Has " + maps(player));
              MapId id = CityMaps.id(player.level().dimension());
              CityMaps.give(player, id, "mapped");
              CityMaps.give(player, id, "mapped");
              check(maps(player) == 1, "Has " + maps(player));
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = 400)
  public void aFullInventoryKeepsWhatItHas(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    while (player.getInventory().getFreeSlot() >= 0)
      player.getInventory().add(new ItemStack(Items.DIRT, 64));
    player.run("codecity visit test/" + repo("full"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(mapped(player), "No map"))
        .thenExecute(
            () -> {
              CityMaps.give(player, CityMaps.id(player.level().dimension()), "full");
              check(player.wasTold("No room"), "Not told");
              check(maps(player) == 0, "Got one anyway");
              player.leave();
            })
        .thenSucceed();
  }

  /** The old world goes too, or every visit would leave one behind. */
  @GameTest(maxTicks = 1200)
  public void visitingAgainBuildsTheCityAgain(GameTestHelper helper) {
    String repo = repo("again");
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity visit test/" + repo);
    ServerLevel[] first = new ServerLevel[1];
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              first[0] = player.level();
              player.run("codecity home");
              check(!inCity(player), "Still in the city");
              player.run("codecity visit https://github.com/Test/" + repo + ".git");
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

  @GameTest(maxTicks = 1200)
  public void aCityIsLostOnceEveryoneLeft(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity visit test/" + repo("lost"));
    ServerLevel[] first = new ServerLevel[1];
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(mapped(player), "No map"))
        .thenExecute(
            () -> {
              first[0] = player.level();
              player.run("codecity visit test/" + repo("next"));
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

  @GameTest(maxTicks = 400)
  public void aFriendJoinsTheCityAsItIs(GameTestHelper helper) {
    String repo = repo("friends");
    TestPlayer player = TestPlayer.join(server(helper));
    TestPlayer friend = TestPlayer.join(server(helper));
    player.run("codecity visit test/" + repo);
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(() -> friend.run("codecity visit test/" + repo))
        .thenWaitUntil(() -> helper.assertTrue(inCity(friend), "The friend isn't there"))
        .thenExecute(
            () -> {
              check(friend.level() == player.level(), "Not together");
              check(FakeCodeCity.requests(repo) == 1, "Built it again around them");
              friend.run("codecity rebuild");
            })
        .thenWaitUntil(
            () -> helper.assertTrue(player.wasTold("was built again"), "" + player.told))
        // Whoever asked for it goes in a moment after everyone else.
        .thenWaitUntil(
            () -> helper.assertTrue(friend.level() == player.level(), "Not together after it"))
        .thenExecute(
            () -> {
              check(FakeCodeCity.requests(repo) == 2, "Didn't ask the server again");
              check(fromPlaza(player) < 0.5, "At " + player.position());
              player.leave();
              friend.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = 400)
  public void withoutCodeCityTheSavedCityOpens(GameTestHelper helper) {
    String repo = repo("once");
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity visit test/" + repo);
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              player.run("codecity home");
              player.run("codecity visit test/" + repo);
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

  @GameTest(maxTicks = 400)
  public void aCityLeavesYourOwnGameAsItWas(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.setGameMode(GameType.SURVIVAL);
    var bag = player.getInventory();
    player.getFoodData().setFoodLevel(9);
    player.getFoodData().setSaturation(1.5f);
    player.setHealth(7);
    ItemStack wings = new ItemStack(Items.ELYTRA);
    bag.setItem(0, new ItemStack(Items.BREAD, 5));
    bag.setItem(1, wings);
    player.run("codecity visit test/" + repo("apart"));
    // Given late, as it would run down while the city is built.
    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 5000));
    int[] left = new int[1];
    helper
        .startSequence()
        .thenWaitUntil(
            () -> {
              if (!inCity(player)) left[0] = player.getEffect(MobEffects.NIGHT_VISION).getDuration();
              helper.assertTrue(
                  mapped(player) && player.getAbilities().invulnerable, "Not safe in the city");
            })
        .thenIdle(40)
        .thenExecute(
            () -> {
              check(!player.getAbilities().mayfly, "Can fly on their own");
              ServerLevel city = player.level();
              var harm = city.damageSources();
              for (var how : List.of(harm.fall(), harm.starve(), harm.genericKill()))
                player.hurtServer(city, how, Float.MAX_VALUE);
              check(player.isAlive(), "Died");
              player.causeFoodExhaustion(100);
              var used = bag.getItem(0).use(city, player, InteractionHand.MAIN_HAND);
              check(!used.consumesAction(), "Ate");
              wings.hurtAndBreak(10, city, player, i -> {});
              player.awardStat(Stats.JUMP);
              player.drop(bag.removeItem(0, 2), true, Prediction.SERVER_ONLY);
              check(player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "Another mode");
              check(player.getActiveEffects().isEmpty(), "Still has effects");
              player.getAbilities().flying = true;
              player.run("codecity home");
            })
        .thenIdle(3)
        .thenExecute(
            () -> {
              var has = player.getAbilities();
              check(!has.mayfly && !has.flying && !has.invulnerable, "Kept it at home");
              check(player.getHealth() == 7, "Health " + player.getHealth());
              var food = player.getFoodData();
              check(food.getFoodLevel() == 9, "Food " + food.getFoodLevel());
              check(food.getSaturationLevel() == 1.5f, "Fed " + food.getSaturationLevel());
              int now = player.getEffect(MobEffects.NIGHT_VISION).getDuration();
              check(left[0] - now < 20, "Lost " + (left[0] - now) + " ticks");
              check(bag.countItem(Items.BREAD) == 5, "Bread " + bag.countItem(Items.BREAD));
              check(!wings.isDamaged(), "Worn");
              int jumps = player.getStats().getValue(Stats.CUSTOM.get(Stats.JUMP));
              check(jumps == 0, "Counted " + jumps);
              check(maps(player) == 0, "Kept the map");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = 600)
  public void bigStreetsAreFasterAndOldBuildingsHaveBats(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    CityBats bats = CodeCityMod.services(server(helper)).bats();
    ServerLevel[] city = {null};
    player.run("codecity visit test/" + repo("lively"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              city[0] = player.level();
              CityStreet main =
                  worlds(player).city(city[0].dimension()).orElseThrow().city().streets().stream()
                      .filter(CityStreet::root)
                      .findFirst()
                      .orElseThrow();
              go(player, main.base());
            })
        .thenIdle(5)
        .thenExecute(
            () -> {
              check(pace(player) == 0, "Faster without running");
              player.setSprinting(true);
            })
        .thenWaitUntil(() -> helper.assertTrue(pace(player) > 0, "No faster on the main street"))
        .thenExecute(() -> player.getAbilities().flying = true)
        .thenIdle(5)
        .thenExecute(
            () -> {
              check(pace(player) == 0, "Faster while flying");
              player.getAbilities().flying = false;
            })
        .thenWaitUntil(() -> helper.assertTrue(pace(player) > 0, "No faster after landing"))
        .thenExecute(
            () ->
                go(
                    player,
                    worlds(player).city(city[0].dimension()).orElseThrow().city().buildings()
                        .stream()
                        .filter(b -> !b.lot())
                        .max(Comparator.comparingDouble(CityBuilding::age))
                        .orElseThrow()
                        .base()))
        .thenWaitUntil(() -> helper.assertFalse(bats.homes(city[0]).isEmpty(), "No bats"))
        .thenWaitUntil(() -> helper.assertTrue(pace(player) == 0, "Still faster off the street"))
        .thenExecute(
            () -> {
              for (CityBuilding b : bats.homes(city[0]))
                check(b.age() >= SettingsLoader.batsFrom(), "A bat at " + b);
              CityTravel.goHome(player);
            })
        .thenWaitUntil(() -> helper.assertTrue(bats.homes(city[0]).isEmpty(), "Bats stayed"))
        .thenExecute(
            () -> {
              check(pace(player) == 0, "Faster at home");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = 700)
  public void aGhastWaitsToBeRidden(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.setGameMode(GameType.SURVIVAL);
    CityRides rides = CodeCityMod.services(server(helper)).rides();
    ServerLevel home = player.level();
    ServerLevel[] city = {null};
    HappyGhast[] first = {null};
    Vec3[] from = {null};
    player.run("codecity visit test/" + repo("ridden"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(() -> city[0] = player.level())
        .thenWaitUntil(() -> helper.assertTrue(rides.in(city[0]).size() == 1, "No ghast"))
        .thenExecute(
            () -> {
              HappyGhast ghast = first[0] = rides.in(city[0]).getFirst();
              check(player.distanceTo(ghast) < 16, "Far off at " + ghast.position());
              check(!ghast.getBoundingBox().intersects(player.getBoundingBox()), "In the way");
              check(city[0].noCollision(ghast), "In a wall at " + ghast.position());
              check(Math.abs(ghast.getBbWidth() - 4 * SettingsLoader.rideSize()) < 0.01, "Size");
              from[0] = ghast.position();
            })
        .thenIdle(60)
        .thenExecute(
            () -> {
              HappyGhast ghast = first[0];
              check(ghast.position().distanceTo(from[0]) < 1, "Wandered to " + ghast.position());
              player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
              use(player, ghast);
              check(player.getVehicle() == ghast, "Not on it");
              check(CityRides.isOne(ghast), "Lost its harness");
              check(ghast.getControllingPassenger() == player, "Can't steer it");
              check(CityRides.isAloft(player), "Not up in the air");
              player.stopRiding();
              // Away from the plaza, where another one takes its place.
              ghast.snapTo(from[0].add(0, 30, -30));
              player.teleportTo(city[0], ghast.getX(), 40, ghast.getZ(), Set.of(), 0, 0, true);
              double before = ghast.getZ();
              int ticks = 60;
              double push = 0.98 * 3.9 * ghast.getAttributeValue(Attributes.FLYING_SPEED);
              ghast.setYRot(180);
              for (int i = 0; i < ticks; i++) {
                before = ghast.getZ();
                ghast.travel(new Vec3(0, 0, push));
              }
              double speed = 20 * Math.abs(ghast.getZ() - before);
              check(Math.abs(speed - SettingsLoader.rideSpeed()) < 1, "Flies " + speed);
            })
        .thenWaitUntil(
            () -> helper.assertTrue(rides.in(city[0]).size() == 2, "No other one waits"))
        .thenExecute(
            () -> {
              use(player, first[0]);
              CityTravel.goHome(player);
            })
        .thenIdle(5)
        .thenExecute(
            () -> {
              check(player.level() == home && !player.isPassenger(), "Took it along");
              check(rides.in(home).isEmpty(), "One came home");
              HappyGhast own = EntityTypes.HAPPY_GHAST.create(home, EntitySpawnReason.EVENT);
              check(!CityRides.isOne(own), "Took a normal ghast for one");
              player.leave();
            })
        .thenSucceed();
  }

  /** As the game does when someone uses an animal. */
  private static void use(TestPlayer player, HappyGhast ghast) {
    UseEntityCallback.EVENT
        .invoker()
        .interact(player, player.level(), InteractionHand.MAIN_HAND, ghast, null);
  }

  private static void go(TestPlayer player, BlockRect to) {
    player.teleportTo(
        player.level(), (to.minX() + to.maxX()) / 2.0, 40, (to.minZ() + to.maxZ()) / 2.0, Set.of(),
        0, 0, true);
  }

  /** How much faster the street makes someone, besides what running itself does. */
  private static double pace(TestPlayer player) {
    var more = player.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(StreetPace.ID);
    return more == null ? 0 : more.amount();
  }

  @GameTest
  public void rebuildOutsideACity(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity rebuild");
    helper.assertTrue(player.wasTold("You're not in a city"), "Told " + player.told);
    player.leave();
    helper.succeed();
  }

  @GameTest(maxTicks = 400)
  public void homeIsExact(GameTestHelper helper) {
    ServerLevel nether = server(helper).getLevel(Level.NETHER);
    TestPlayer player = TestPlayer.join(server(helper));
    player.teleportTo(nether, 12.34, 200.5, -56.78, Set.of(), 33.5f, -12.25f, true);
    Vec3 before = player.position();
    player.run("codecity visit test/" + repo("exact"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              player.run("codecity home");
              check(player.level() == nether, "In " + player.level().dimension());
              // They fall a little while the city loads, since nothing is under them.
              check(Math.abs(player.getX() - before.x) < 0.01, "At " + player.position());
              check(Math.abs(player.getZ() - before.z) < 0.01, "At " + player.position());
              check(player.getYRot() == 33.5f && player.getXRot() == -12.25f, "Turned");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = 400)
  public void homeSurvivesCityHops(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    Vec3 before = player.position();
    player.run("codecity visit test/" + repo("hop-a"));
    ServerLevel[] first = new ServerLevel[1];
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              first[0] = player.level();
              player.run("codecity visit test/" + repo("hop-b"));
            })
        .thenWaitUntil(
            () ->
                helper.assertTrue(
                    inCity(player) && player.level() != first[0], "Not in the next city"))
        .thenExecute(
            () -> {
              player.run("codecity home");
              check(player.level() == server(helper).overworld(), "Not in the overworld");
              check(player.position().distanceTo(before) < 2, "At " + player.position());
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest
  public void homeOutsideACity(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    Vec3 before = player.position();
    player.run("codecity home");
    helper.assertTrue(player.wasTold("You're not in a city"), "Told " + player.told);
    helper.assertTrue(player.position().equals(before), "Moved");
    player.leave();
    helper.succeed();
  }

  @GameTest(maxTicks = 400)
  public void fallingReturnsToThePlaza(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity visit test/" + repo("fall"));
    float[] health = new float[1];
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(inCity(player), "Not in a city"))
        .thenExecute(
            () -> {
              health[0] = player.getHealth();
              player.fallDistance = 200;
              player.teleportTo(500, -101, 500);
            })
        .thenIdle(3)
        .thenExecute(
            () -> {
              check(inCity(player), "Left the city");
              check(fromPlaza(player) < 0.5, "At " + player.position());
              check(player.fallDistance < 5, "Still falling");
              check(player.getHealth() == health[0], "Hurt");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = 400)
  public void failedLoadMovesNobody(GameTestHelper helper) {
    String repo = repo("down");
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity visit test/" + repo);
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

  @GameTest(maxTicks = 400)
  public void leftWhileLoading(GameTestHelper helper) {
    String repo = repo("slow");
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity visit test/" + repo);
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

  @GameTest
  public void onlyOperatorsVisitForNow(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    var dispatcher = new CommandDispatcher<CommandSourceStack>();
    CodeCityCommands.register(dispatcher);
    var command = dispatcher.getRoot().getChild("codecity");
    var anyone = player.createCommandSourceStack().withPermission(PermissionSet.NO_PERMISSIONS);
    helper.assertFalse(command.getChild("visit").canUse(anyone), "Anyone can visit");
    helper.assertTrue(command.getChild("visit").canUse(player.operator()), "Operators can't");
    helper.assertFalse(command.getChild("rebuild").canUse(anyone), "Anyone can rebuild");
    helper.assertTrue(command.canUse(anyone), "Nobody can use it");
    helper.assertTrue(command.getChild("home").canUse(anyone), "Can't get home");
    player.leave();
    helper.succeed();
  }

  @GameTest
  public void badAddressSaysSo(GameTestHelper helper) {
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity visit file:///etc/passwd");
    helper.assertTrue(player.wasTold("doesn't look like a repo"), "Told " + player.told);
    player.leave();
    helper.succeed();
  }

  @GameTest(maxTicks = 400)
  public void listNamesCities(GameTestHelper helper) {
    String repo = repo("listed");
    TestCities.save(server(helper), repo, "one-file");
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity list");
    helper.assertTrue(player.wasTold("test/" + repo), "Told " + player.told);
    player.leave();
    helper.succeed();
  }

  /** Minecraft puts a player whose world is missing in the overworld, often inside stone. */
  @GameTest
  public void joiningWithoutTheirCityGoesHome(GameTestHelper helper) {
    UUID id = UUID.randomUUID();
    TravelStore travel = CodeCityMod.services(server(helper)).travel();
    travel.setHome(id, new TravelStore.Place("minecraft:overworld", 321.5, 90, -45.5, 10, 20));
    travel.setInCity(id, true);
    TestPlayer player = TestPlayer.join(server(helper), id);
    helper
        .startSequence()
        .thenIdle(3)
        .thenExecute(
            () -> {
              Vec3 at = player.position();
              check(Math.abs(at.x - 321.5) < 0.1 && Math.abs(at.z + 45.5) < 0.1, "At " + at);
              check(!travel.inCity(id), "Still thought to be in a city");
              check(travel.home(id).isEmpty(), "Home not cleared");
              player.leave();
            })
        .thenSucceed();
  }

  @GameTest(maxTicks = 400)
  public void knowsWhoIsInACityHoweverTheyLeave(GameTestHelper helper) {
    TravelStore travel = CodeCityMod.services(server(helper)).travel();
    TestPlayer player = TestPlayer.join(server(helper));
    player.run("codecity visit test/" + repo("track"));
    helper
        .startSequence()
        .thenWaitUntil(() -> helper.assertTrue(travel.inCity(player.getUUID()), "Not noticed"))
        .thenExecute(
            () ->
                player.teleportTo(
                    server(helper).overworld(), 0, 100, 0, Set.of(), 0, 0, true))
        .thenIdle(3)
        .thenExecute(
            () -> {
              check(!inCity(player), "Didn't leave");
              check(!travel.inCity(player.getUUID()), "Still thought to be in a city");
              player.leave();
            })
        .thenSucceed();
  }
}
