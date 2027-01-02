package io.codecity.mod;

import com.mojang.blaze3d.platform.InputConstants;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.city.StreetPlan;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.facts.Eras;
import io.codecity.core.facts.Facts;
import io.codecity.core.facts.FileFacts;
import io.codecity.core.facts.Kind;
import io.codecity.core.facts.RepoPath;
import io.codecity.core.facts.Says;
import io.codecity.core.facts.Work;
import io.codecity.core.layout.Facing;
import io.codecity.core.pack.Air;
import io.codecity.core.render.Benches;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.CityRenderer;
import io.codecity.core.render.MapView;
import io.codecity.core.render.Plains;
import io.codecity.core.render.Trees;
import io.codecity.core.amount.Amount;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.settings.WorldSettings;
import io.codecity.core.tree.CityTree;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Building.Use;
import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.BuildingPack.Ground;
import io.codecity.mod.pack.BuildingPack;
import io.codecity.mod.pack.Held;
import io.codecity.mod.pack.Hung;
import io.codecity.mod.pack.Packs;
import io.codecity.mod.pack.Turned;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldBuilder;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.SharedConstants;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Visits a real repo's city in the real game and takes pictures of it, for a person to look at. Run
 * with `just mc-look owner/repo`, or `just mc-look owner/repo map` for only the city's map.
 */
public final class LookAround implements FabricClientGameTest {
  private static final double HALFWAY = Amount.MIDDLE.share();
  private static final int WAIT_TICKS = 20 * 180;
  /** What the game's own slider calls Unlimited. */
  private static final int UNLIMITED = 260;
  /** Where the arches stand, clear of the hills. */
  private static final int HIGH = 150;
  /** How far they stand apart. */
  private static final int GAP = 4;
  /** When each picture was drawn. Only touched by the game's own thread. */
  private static final List<Long> drawn = new ArrayList<>();
  /** What to do before each picture, also only touched there. */
  private static Runnable eachPicture = () -> {};

  private static ServerPlayer player(MinecraftServer server) {
    return server.getPlayerList().getPlayers().getFirst();
  }

  private static boolean inCity(MinecraftServer server) {
    return CityWorlds.isCity(player(server).level().dimension());
  }

  /** Makes sure nothing of a city shows or sounds in the player's own world. */
  private static void untouched(ClientGameTestContext game, String when) {
    List<String> found =
        game.computeOnClient(
            mc -> {
              List<String> out = new ArrayList<>();
              if (mc.getConnection().getWaypointManager().hasWaypoints()) out.add("landmarks");
              if (IconRenderer.here() != null) out.add("a gem, names and icons");
              if (Looking.at() != null) out.add("a card");
              if (StreetSounds.isHeard()) out.add("a hum");
              if (CityTitle.isShown()) out.add("a title");
              if (Hover.isLit()) out.add("a glow");
              if (Allays.isShown()) out.add("allays");
              if (GroundNameRenderer.shown() != null) out.add("a name on the ground");
              if (ArchSounds.isPlaying()) out.add("an arch's notes");
              if (GrassColor.isShown()) out.add("the grass");
              if (CitySky.isOver(mc.level)) out.add("the sky and fog");
              if (ArrivalShimmer.isShown()) out.add("light on the screen");
              if (!Friends.here().isEmpty()) out.add("friends on a map");
              for (var e : mc.level.entitiesForRendering())
              if (mc.player.getAttributeValue(Attributes.MOVEMENT_SPEED)
                  != mc.player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED))
                out.add("a faster walk");
              return out;
            });
    if (!found.isEmpty()) throw new AssertionError("In the normal world " + when + ": " + found);
    CodeCityMod.LOG.info("LOOK nothing of a city in the normal world {}", when);
  }

  private static RepoAddress repo(String typed) {
    try {
      return RepoAddress.parse(typed, null);
    } catch (LoadException e) {
      throw new IllegalArgumentException(e.getMessage(), e);
    }
  }

  @Override
  public void runTest(ClientGameTestContext game) {
    boolean brief =
        Set.of("allays", "map", "streets", "roads", "gem", "names", "land", "mist", "under",
                    "grown", "life", "pictures", "wear", "wear-streets", "wear-early", "wear-early-streets", "blend", "chimneys",
                    "empty", "extras", "ends", "lobby", "text", "flight", "plaza", "plaza-sizes",
                    "arch-sizes", "trees", "arrive", "atlas", "lobby-land",
                    "benches")
                .contains(System.getProperty("codecity.look.only", ""))
            || System.getProperty("codecity.look.only", "").startsWith("arches");
    RepoAddress repo = repo(System.getProperty("codecity.look", "thalida/codecity"));
    LevelRenderEvents.COLLECT_SUBMITS.register(
        frame -> {
          drawn.add(System.nanoTime());
          eachPicture.run();
        });
    game.runOnClient(mc -> mc.options.renderDistance().set(brief ? 8 : 24));
    // Clicking on another window would open the game menu over the pictures.
    game.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
    if (System.getProperty("codecity.look.only", "").equals("start")) {
      start(game);
      return;
    }
    if (System.getProperty("codecity.look.only", "").equals("lobby")) {
      lobby(game, System.getProperty("codecity.look", "thalida/codecity"));
      return;
    }
    if (System.getProperty("codecity.look.only", "").equals("lobby-land")) {
      try (TestSingleplayerContext world = codeCity(game).create()) {
        land(game, world, "lobby-land");
      }
      return;
    }
    if (System.getProperty("codecity.look.only", "").equals("atlas")) {
      atlas(game, repo);
      return;
    }
    TestWorldSave save;
    try (TestSingleplayerContext world = game.worldBuilder().create()) {
      if (System.getProperty("codecity.look.only", "").startsWith("gates")) {
        gates(game, world);
        return;
      }
      game.waitTicks(40);
      untouched(game, "before a visit");
      long start = System.nanoTime();
      world.getServer().runOnServer(s -> CityTravel.visit(player(s), repo));
      world.getServer().waitFor(LookAround::inCity, WAIT_TICKS);
      CodeCityMod.LOG.info("LOOK arrived in {} ms", (System.nanoTime() - start) / 1_000_000);
      // Every picture is of the night, unless a tour asks for more.
      hour(game, MIDNIGHT, 0);
      if (System.getProperty("codecity.look.only", "").equals("day")) {
        days(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("labels")) {
        labels(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").startsWith("arches")) {
        arches(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("arch-sizes")) {
        sizes(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("roads")) {
        roads(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("gem")) {
        gem(game, world);
        world.getServer().runOnServer(s -> leave(player(s)));
        world.getServer().waitFor(s -> !inCity(s));
        game.waitTicks(40);
        untouched(game, "after a visit");
        shoot(game, "gem-home");
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("arrive")) {
        arrive(game);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("text")) {
        text(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("names")) {
        names(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("small")
          || System.getProperty("codecity.look.only", "").equals("houses")) {
        houses(game, world, System.getProperty("codecity.look.only", "").equals("small"));
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("windows")) {
        windows(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("forest")) {
        forest(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("sky")) {
        sky(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("bar")) {
        bar(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("slide")) {
        slide(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("point")) {
        point(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("trees")) {
        trees(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("chimneys")) {
        chimneys(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("blend")) {
        blend(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").startsWith("wear")) {
        wear(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("grown")) {
        grown(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("extras")) {
        extras(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("ends")) {
        ends(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("land")) {
        land(game, world, "land");
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("mist")) {
        mist(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("under")) {
        under(game, world, "under");
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("benches")) {
        benches(game, world, "city", ground(world));
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("life")) {
        life(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("pictures")) {
        pictures(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("empty")) {
        empty(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").startsWith("plaza")) {
        plazas(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("flight")) {
        flight(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").startsWith("audit")) {
        audit(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("map")) {
        maps(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("allays")) {
        allays(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("drag")) {
        dragging(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("trails")) {
        trails(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").equals("card")) {
        cards(game, world);
        return;
      }
      if (System.getProperty("codecity.look.only", "").startsWith("speed")) {
        speed(game, world);
        return;
      }
      shoot(game, "1-plaza");
      if (!brief) walk(game);

      Seen seen = world.getServer().computeOnServer(LookAround::seen);
      City city = seen.city;
      BlockRect b = city.bounds();
      CodeCityMod.LOG.info(
          "LOOK {} buildings, {} streets, {}", city.buildings().size(), city.streets().size(), b);
      int icons = game.computeOnClient(mc -> IconRenderer.inCity().size());
      if (icons != city.buildings().size())
        throw new AssertionError(icons + " icons for " + city.buildings().size() + " buildings");
      double midX = (b.minX() + b.maxX()) / 2.0;
      double midZ = (b.minZ() + b.maxZ()) / 2.0;
      double wide = Math.max(b.maxX() - b.minX(), b.maxZ() - b.minZ());
      double up = Math.min(wide * 0.75, 250);

      fly(game, world, 0.5, 22, 40, 180, 15);
      shoot(game, "2-main-street");
      fly(game, world, midX, up, midZ, -90, 90);
      shoot(game, "3-from-above");
      for (int i = 0; i < seen.fronts.size(); i++) front(game, world, seen.fronts.get(i), i + 1);

      // At a big crossing, looking down the side street from across its parent.
      road(game, world, crossing(city), "crossing", -36, 0, 3, 0);
      if (brief) return;

      double slowest = 0;
      for (int i = 0; i <= 40; i++) {
        fly(game, world, b.minX() + (b.maxX() - b.minX()) * i / 40.0, 60, midZ, -90, 20);
        slowest =
            Math.max(
                slowest,
                world.getServer().computeOnServer(s -> s.getAverageTickTimeNanos() / 1e6));
      }
      CodeCityMod.LOG.info("LOOK slowest average tick while flying: {} ms", slowest);

      world.getServer().runOnServer(s -> leave(player(s)));
      world.getServer().waitFor(s -> !inCity(s));
      world.getServer().runOnServer(s -> CityTravel.visit(player(s), repo));
      world.getServer().waitFor(LookAround::inCity, WAIT_TICKS);
      save = world.getWorldSave();
    }
    reopen(save);
  }

  /**
   * @param fronts one building of each style, oldest first
   */
  private record Seen(City city, List<CityBuilding> fronts) {}

  private static City city(MinecraftServer server) {
    return CodeCityMod.services(server)
        .worlds()
        .city(player(server).level().dimension())
        .orElseThrow()
        .city();
  }

  /** Where the widest street off the main one leaves it. */
  private static StreetPlan crossing(City city) {
    return StreetPlan.of(city).stream()
        .filter(p -> city.folder(p.street()).depth() == 1)
        .max(Comparator.comparingInt(p -> p.street().width()))
        .orElseThrow();
  }

  private static Seen seen(MinecraftServer server) {
    City city = city(server);
    var blocks = server.registryAccess().lookupOrThrow(Registries.BLOCK);
    Packs packs = Packs.read(server.getResourceManager(), blocks);
    List<CityBuilding> files =
        city.buildings().stream().filter(b -> !city.file(b).isEmpty()).toList();
    Eras eras = packs.eras();
    var byStyle =
        files.stream()
            .collect(Collectors.groupingBy(b -> city.file(b).work().style(), TreeMap::new,
                Collectors.toList()));
    byStyle.forEach((k, v) -> CodeCityMod.LOG.info("LOOK style {} has {} files", k, v.size()));

    CityDrawing fresh =
        CityDrawing.of(city, packs, new Builder(blocks), server.registryAccess());
    long start = System.nanoTime();
    List<CityBuilding> some = files.subList(0, Math.min(60, files.size()));
    for (CityBuilding b : some) fresh.buildings().in(b, 0, 0);
    long each = (System.nanoTime() - start) / 1_000_000 / Math.max(1, some.size());
    CodeCityMod.LOG.info("LOOK a building takes {} ms to make", each);
    return new Seen(
        city,
        byStyle.values().stream()
            .map(v -> v.stream().min(Comparator.comparingInt(b -> Math.abs(b.height() - 24))))
            .map(Optional::orElseThrow)
            .toList());
  }

  /** The side its door is on. */
  private static void front(
      ClientGameTestContext game, TestSingleplayerContext world, CityBuilding b, int number) {
    stand(game, world, b);
    shoot(game, "front-" + number);
  }

  private static void stand(
      ClientGameTestContext game, TestSingleplayerContext world, CityBuilding b) {
    // From down the street at eye height, since there's another building right across it.
    BlockRect r = b.base();
    CityIcons.Icon i =
        game.computeOnClient(
            mc ->
                IconRenderer.inCity().stream()
                    .filter(n -> r.contains((int) Math.floor(n.x()), (int) Math.floor(n.z())))
                    .findFirst()
                    .orElseThrow());
    int out = b.door() == Facing.SOUTH || b.door() == Facing.EAST ? 1 : -1;
    boolean across = b.door() == Facing.NORTH || b.door() == Facing.SOUTH;
    double x = i.doorX() + (across ? 14 : 5 * out);
    double z = i.doorZ() + (across ? 5 * out : 14);
    double yaw = Math.toDegrees(Math.atan2(x - i.doorX(), i.doorZ() - z));
    fly(game, world, x, 2, z, (int) yaw, -12);
  }

  private static double room(CityBuilding b, List<CityBuilding> all) {
    int x = (b.base().minX() + b.base().maxX()) / 2;
    int z = (b.base().minZ() + b.base().maxZ()) / 2;
    int half = (b.base().maxX() - b.base().minX()) / 2;
    return all.stream().filter(o -> o != b).mapToDouble(o -> o.base().distance(x, z)).min().orElse(0)
        - half;
  }

  /** The card about a file, seen from the front, one side and the back of its building. */
  private static void cards(ClientGameTestContext game, TestSingleplayerContext world) {
    game.waitFor(mc -> !IconRenderer.inCity().isEmpty(), WAIT_TICKS);
    // What someone looks at under the city's name has no card until they look away.
    game.waitFor(mc -> CityTitle.isShown(), WAIT_TICKS);
    game.waitFor(mc -> !CityTitle.isShown(), WAIT_TICKS);
    // The one with the most room around it, or others would be in the way.
    City city = world.getServer().computeOnServer(LookAround::city);
    List<CityBuilding> all = city.buildings();
    CityIcons here = game.computeOnClient(mc -> IconRenderer.here());
    CityBuilding b =
        all.stream()
            .filter(o -> !city.file(o).isEmpty())
            .filter(o -> !here.finds(o.path()).isEmpty())
            // Any higher and its middle is too far away for a card.
            .filter(o -> o.height() < SettingsLoader.lookDistance(false))
            .max(Comparator.comparingDouble(o -> room(o, all)))
            .orElseThrow();
    CityIcons.Icon file =
        game.computeOnClient(
            mc ->
                IconRenderer.inCity().stream()
                    .filter(i -> i.facts().path().equals(b.path()))
                    .findFirst()
                    .orElseThrow());
    BlockRect r = b.base();
    double midX = (r.minX() + r.maxX()) / 2.0;
    double midZ = (r.minZ() + r.maxZ()) / 2.0;
    double far = (r.maxX() - r.minX()) / 2.0 + 12;
    double front = Math.toDegrees(Math.atan2(file.doorZ() - midZ, file.doorX() - midX));
    // Cards go by the size of the window, which a picture's own size doesn't change.
    int[][] windows = {{1000, 586}, {854, 1000}, {1800, 1055}};
    game.runOnClient(mc -> mc.options.guiScale().set(2));
    String[] from = {"front", "side", "back"};
    for (int i = 0; i < from.length; i++) {
      double way = Math.toRadians(front + 90 * i);
      double x = midX + far * Math.cos(way);
      double z = midZ + far * Math.sin(way);
      int yaw = (int) Math.round(Math.toDegrees(Math.atan2(x - midX, midZ - z)));
      double up = b.height() / 2.0 + 6;
      fly(game, world, x, b.height() + 6, z, yaw, (float) Math.toDegrees(Math.atan2(up, far)));
      // Standing in the air, as the way to the front isn't there for someone flying.
      world
          .getServer()
          .runOnServer(
              s -> {
                player(s).setNoGravity(true);
                player(s).setGameMode(GameType.ADVENTURE);
              });
      for (int[] window : windows) {
        game.getInput().resizeWindow(window[0], window[1]);
        game.waitTicks(20);
        game.takeScreenshot("look-card-" + from[i] + "-" + window[0]);
      }
      CityIcons.Icon seen = game.computeOnClient(mc -> Looking.file());
      String path = seen == null ? "nothing" : seen.facts().path();
      CodeCityMod.LOG.info("LOOK card from the {}: {}", from[i], path);
      // A tree or a neighbor that stands in between has a card of its own. Only its front is free.
      if (i == 0 && seen != null && !path.equals(b.path()))
        throw new AssertionError("Not a card for " + b.path());
      if (seen == null) continue;
      turnOff(game, Set.of("FILE_CARD SHOWN"));
      game.waitTicks(20);
      game.takeScreenshot("look-card-" + from[i] + "-off");
      if (game.computeOnClient(mc -> Hover.of(seen)) < 1)
        throw new AssertionError("Without cards nothing lights up " + path);
      turnOff(game, Set.of());
    }
    for (int up : new int[] {40, 90}) {
      fly(game, world, midX, b.height() + up, midZ, 0, 90);
      shoot(game, "card-up-" + up);
    }
  }

  /** How long pictures take, standing at the front of each style and then flying up the street. */
  private static void speed(ClientGameTestContext game, TestSingleplayerContext world) {
    game.runOnClient(
        mc -> {
          mc.options.renderDistance().set(16);
          mc.options.enableVsync().set(false);
          mc.options.framerateLimit().set(UNLIMITED);
          mc.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
        });
    game.waitFor(mc -> !IconRenderer.inCity().isEmpty(), WAIT_TICKS);
    List<CityBuilding> fronts = world.getServer().computeOnServer(LookAround::seen).fronts;
    for (CityBuilding b : fronts) {
      stand(game, world, b);
      game.waitTicks(200);
      timed(game, world, b.path(), () -> game.waitTicks(100));
    }
    if (System.getProperty("codecity.look.only", "").endsWith("parts")) {
      without(game, world, "nothing", Set.of());
      for (String part : PARTS) without(game, world, part, Set.of(part));
      without(game, world, "all of them", PARTS);
      without(game, world, "nothing again", Set.of());
    }
    Runnable flight =
        () -> {
          for (int i = 0; i < 100; i++) fly(game, world, 0.5, 12, 20 - 4 * i, 180, 10);
        };
    timed(game, world, "the main street for the first time", flight);
    // The first flight also waits for the city to load, so only these compare.
    Set<String> reactions = Set.of("STREET_LIFE TOUCH_REACH");
    for (int i = 0; i < 2; i++) {
      timed(game, world, "the main street again", flight);
      turnOff(game, reactions);
      timed(game, world, "the main street without lights waking and chimes", flight);
      turnOff(game, Set.of());
    }
  }

  /** What a city shows besides its blocks, by the setting that turns it off. */
  private static final Set<String> PARTS =
      new LinkedHashSet<>(
          List.of(
              "STREET_LIFE PARTICLES", "STREET_LIFE FOG", "FILE_ICONS SHOWN", "DOOR_LABELS SHOWN",
              "STREET_NAMES SHOWN", "FILE_CARD SHOWN", "LANDMARKS SHOWN", "START_GEM BEAM",
              "SCENE AURORA_ENABLED", "SCENE STARS_ENABLED"));

  /** The same place with some of it off, to see what each part costs. */
  private static void without(
      ClientGameTestContext game, TestSingleplayerContext world, String what, Set<String> parts) {
    turnOff(game, parts);
    game.waitTicks(100);
    timed(game, world, "without " + what, () -> game.waitTicks(200));
    turnOff(game, Set.of());
  }

  private static void turnOff(ClientGameTestContext game, Set<String> parts) {
    WorldSettings some = WorldSettings.shipped();
    for (String part : parts) {
      var f = new WorldSettings.Field(part.split(" ")[0], part.split(" ")[1]);
      if (some.value(f).getAsJsonPrimitive().isBoolean()) some.set(f, false);
      else some.set(f, 0);
    }
    game.runOnClient(mc -> some.use());
  }

  private static void timed(
      ClientGameTestContext game, TestSingleplayerContext world, String what, Runnable doing) {
    game.runOnClient(mc -> drawn.clear());
    doing.run();
    long[] at = game.computeOnClient(mc -> drawn.stream().mapToLong(n -> n).toArray());
    double[] each =
        IntStream.range(1, at.length).mapToDouble(i -> (at[i] - at[i - 1]) / 1e6).sorted().toArray();
    double step = world.getServer().computeOnServer(s -> s.getAverageTickTimeNanos() / 1e6);
    CodeCityMod.LOG.info(
        "LOOK speed {}: a picture takes {} ms, 1 in 100 over {} ms, the longest {} ms; a step {} ms",
        what, tenths(each[each.length / 2]), tenths(each[each.length * 99 / 100]),
        tenths(each[each.length - 1]), tenths(step));
  }

  private static void stillOpen(ClientGameTestContext game, String after) {
    if (!game.computeOnClient(mc -> mc.gui.screen() instanceof MapScreen))
      throw new AssertionError(after + " went somewhere");
  }

  /**
   * How long every picture takes around the start of a drag, in a window that waits for the screen
   * like most do, and how long it takes the map to go along once the mouse moves.
   */
  private static void dragStarts(ClientGameTestContext game) {
    game.runOnClient(
        mc -> {
          mc.options.enableVsync().set(true);
          mc.options.framerateLimit().set(120);
          mc.options.renderDistance().set(16);
        });
    for (int n = 0; n < 4; n++) {
      game.getInput().pressKey(InputConstants.KEY_M);
      game.waitFor(mc -> mc.gui.screen() instanceof MapScreen);
      game.waitTicks(30);
      List<String> each = new ArrayList<>();
      long[] last = {0, 0};
      int[] count = {0};
      MapView[] was = {null};
      game.runOnClient(
          mc -> {
            var window = mc.getWindow();
            double x = window.getScreenWidth() / 2.0;
            double y = window.getScreenHeight() / 2.0;
            CityMap city = MapDrawer.city(mc.level.dimension());
            MapScreen map = (MapScreen) mc.gui.screen();
            eachPicture =
                () -> {
                  long now = System.nanoTime();
                  int i = count[0]++;
                  boolean moved = was[0] != null && !map.view(city).equals(was[0]);
                  was[0] = map.view(city);
                  if (i > 6 && i < 50)
                    each.add((i == 11 ? "press " : "") + tenths((now - last[0]) / 1e6) + (moved ? "*" : ""));
                  last[0] = now;
                  if (i == 10) {
                    last[1] = now;
                    mc.mouseHandler.onButton(
                        window.handle(), new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0),
                        InputConstants.PRESS);
                  }
                  // The hand rests for a moment before it moves.
                  double since = (now - last[1]) / 1e9 - 0.1;
                  if (i > 10 && since > 0)
                    mc.mouseHandler.onMove(window.handle(), x + 300 * since, y + 100 * since, 0, 0);
                };
          });
      game.waitTicks(40);
      String size =
          game.computeOnClient(
              mc -> {
                eachPicture = () -> {};
                return mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight();
              });
      game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
      CodeCityMod.LOG.info("LOOK start {} in {}: {}", n, size, String.join(" ", each));
      game.waitTicks(5);
      game.getInput().pressKey(InputConstants.KEY_M);
      game.waitTicks(5);
    }
  }

  /** How long a picture takes while the big map lies still, and while it is dragged, at each zoom. */
  private static void dragging(ClientGameTestContext game, TestSingleplayerContext world) {
    game.runOnClient(
        mc -> {
          mc.options.guiScale().set(3);
          mc.options.enableVsync().set(false);
          mc.options.framerateLimit().set(260);
        });
    game.getInput().resizeWindow(1800, 1055);
    game.waitFor(mc -> MapDrawer.city(mc.level.dimension()) != null, WAIT_TICKS);
    game.waitTicks(200);
    timed(game, world, "without a map", () -> game.waitTicks(60));
    dragStarts(game);
    game.runOnClient(mc -> mc.options.enableVsync().set(false));
    game.runOnClient(mc -> mc.options.framerateLimit().set(260));
    game.getInput().pressKey(InputConstants.KEY_M);
    game.waitFor(mc -> mc.gui.screen() instanceof MapScreen);
    double[] middle =
        game.computeOnClient(
            mc -> new double[] {
              mc.getWindow().getScreenWidth() / 2.0, mc.getWindow().getScreenHeight() / 2.0});
    game.getInput().setCursorPos(middle[0], middle[1]);
    for (int zoom = 0; zoom < 4; zoom++) {
      game.waitTicks(20);
      timed(game, world, "map " + zoom + " still", () -> game.waitTicks(60));
      timed(
          game, world, "map " + zoom + " pressed",
          () -> {
            game.waitTicks(5);
            game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
            game.getInput().moveCursor(9, 0);
            game.waitTicks(5);
            game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
            game.waitTicks(5);
          });
      game.getInput().setCursorPos(middle[0], middle[1]);
      game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.waitTick();
      long from = System.nanoTime();
      game.runOnClient(
          mc ->
              eachPicture =
                  () -> {
                    double turn = (System.nanoTime() - from) / 1e9 * 2;
                    mc.mouseHandler.onMove(
                        mc.getWindow().handle(), middle[0] + 200 * Math.sin(turn),
                        middle[1] + 150 * Math.sin(2 * turn), 0, 0);
                  });
      timed(game, world, "map " + zoom + " dragged", () -> game.waitTicks(100));
      if (zoom > 0) picture(game, "drag-" + zoom);
      game.runOnClient(mc -> eachPicture = () -> {});
      game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.getInput().setCursorPos(middle[0], middle[1]);
      for (int i = 0; i < 3; i++) game.getInput().scroll(1);
    }
  }

  private static double tenths(double n) {
    return Math.round(n * 10) / 10.0;
  }

  /** The entrances of every size side by side, for each style and age, high above the city. */
  private static void arches(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    List<String> sizes = List.of("lane", "street", "main_street", "high_street", "avenue");
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    String one = System.getProperty("codecity.look.only", "").replaceAll("\\D", "");
    for (int style = 0; style < styles; style++) {
      if (!one.isEmpty() && style != Integer.parseInt(one)) continue;
      for (int age : new int[] {0, 50, 100}) {
        int row = style;
        int back = 40;
        int[] ends = world.getServer().computeOnServer(s -> stand(s, row, sizes, age, back, 0));
        String name = "arches-" + style + (age == 0 ? "-new" : age == 50 ? "-worn" : "-old");
        fly(game, world, ends[4] / 2.0, HIGH + 9, back + 40, 180, 2);
        shoot(game, name + "-all");
        if (one.isEmpty()) continue;
        for (int i = 0; i < ends.length; i++) {
          // From the front and a little to one side, further off for a bigger one.
          int wide = i == 0 ? ends[0] : ends[i] - ends[i - 1] - GAP;
          double off = 4 + wide;
          double middle = ends[i] - wide / 2.0;
          fly(game, world, middle + off * 0.55, HIGH + 2 + wide / 5.0, back + off, 152, -10);
          shoot(game, name + "-" + (i + 1));
        }
      }
    }
  }

  /** What a street of each width gets with few and with many buildings on it, for each style. */
  private static void sizes(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    world.getServer().runCommand("effect give @a night_vision infinite 0 true");
    int[][] each = {{5, 0}, {5, 100}, {7, 0}, {7, 100}, {9, 0}, {9, 100}, {11, 0}, {11, 100}, {15, 0}, {15, 100}};
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    for (int style = 0; style < styles; style++) {
      int row = style;
      int wide = world.getServer().computeOnServer(s -> sized(s, row, each));
      fly(game, world, wide * 0.24, HIGH + 7, 28, 180, 2);
      shoot(game, "arch-sizes-" + style + "-few");
      fly(game, world, wide * 0.72, HIGH + 9, 44, 180, 2);
      shoot(game, "arch-sizes-" + style + "-many");
    }
    // Then the three widest at every quarter between the lowest and the highest.
    int[][] between = new int[15][];
    for (int i = 0; i < 15; i++)
      between[i] = new int[] {new int[] {9, 11, 15}[i / 5], 25 * (i % 5)};
    for (int style = 0; style < styles; style++) {
      int row = style;
      int wide = world.getServer().computeOnServer(s -> sized(s, row, between));
      for (int part = 0; part < 3; part++) {
        fly(game, world, wide * (0.12 + 0.32 * part), HIGH + 9, 44, 180, 2);
        shoot(game, "arch-between-" + style + "-" + part);
      }
    }
  }

  private static int sized(MinecraftServer server, int style, int[][] each) {
    ServerLevel level = player(server).level();
    Builder builder = new Builder(server.registryAccess().lookupOrThrow(Registries.BLOCK));
    BuildingPack pack = packs(server).styles().get(style).getFirst();
    Map<BlockPos, BlockState> all = new HashMap<>();
    int x = 0;
    for (int[] road : each) {
      Ground ground = new Ground(road[0], 24, 0.2, road[1], new Amount(road[1] / 100.0));
      BlockPos corner = new BlockPos(x, HIGH + 1, -24);
      pack.lay(pack.piece(Use.STREET, ground).orElseThrow(), ground, pack.palette(ground.seed(), HALFWAY), builder)
          .blocks()
          .forEach((p, s) -> all.put(p.offset(corner), s));
      x += road[0] + 3;
    }
    show(level, all, new BlockPos(-12, HIGH, -36), new BlockPos(x + 12, HIGH + 40, 12));
    return x;
  }

  /** By day: four streets of each size side by side, new, worn and old, to see how they vary. */
  private static void gates(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    world.getServer().runCommand("time set noon");
    int style =
        Integer.parseInt(System.getProperty("codecity.look.only", "").replaceAll("\\D", ""));
    int back = 40;
    List<List<String>> bySize =
        world.getServer()
            .computeOnServer(
                s ->
                    packs(s).styles().get(style).getFirst().buildings().entrySet().stream()
                        .filter(e -> e.getValue().use() == Use.STREET)
                        .collect(
                            Collectors.groupingBy(
                                e -> e.getValue().size().getX(),
                                TreeMap::new,
                                Collectors.mapping(Map.Entry::getKey, Collectors.toList())))
                        .values().stream().map(names -> names.stream().sorted().toList()).toList());
    for (int size = 0; size < bySize.size(); size++) {
      List<String> names = bySize.get(size);
      List<String> four =
          IntStream.range(0, 4).mapToObj(i -> names.get(i % names.size())).toList();
      for (int age : new int[] {0, 50, 100}) {
        int[] ends = world.getServer().computeOnServer(s -> stand(s, style, four, age, back, 0));
        fly(game, world, ends[3] / 2.0, HIGH + 4 + size, back + ends[3] * 0.5, 180, -3);
        shoot(game, "gates-" + style + "-" + (size + 1) + "-" + age);
      }
    }
  }

  /** Every building of each era side by side: for the smallest files, or for all other sizes. */
  private static void houses(
      ClientGameTestContext game, TestSingleplayerContext world, boolean small) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    world.getServer().runCommand("effect give @a night_vision infinite 0 true");
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    int[][] sizes =
        small
            ? new int[][] {{9, 1}, {9, 2}, {11, 1}, {11, 2}, {13, 1}, {13, 2}}
            : new int[][] {{15, 1}, {15, 3}, {21, 5}, {29, 10}};
    for (int[] size : sizes)
      for (int style = 0; style < styles; style++) {
        int row = style;
        int all =
            world.getServer().computeOnServer(s -> houses(s, row, size[0], size[1], "yellow", 5));
        if (all == 0) continue;
        double back = Math.max(all * 0.62, size[1] * 4 + 14);
        fly(game, world, all / 2.0, HIGH + 6 + size[1], size[0] + back, 180, 5);
        shoot(game, "houses-%02d-%02d-%d".formatted(size[0], size[1], style));
      }
  }

  /** A few styles up close in the city's own light, as their windows go from new to worn. */
  private static void windows(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    List<String> colors = List.of("yellow", "blue", "pink");
    for (int n = 0; n < colors.size(); n++)
      for (int age : new int[] {0, 30, 60}) {
        int style = n * (styles - 1) / (colors.size() - 1);
        String color = colors.get(n);
        int all = world.getServer().computeOnServer(s -> houses(s, style, 15, 3, color, age));
        if (all == 0) continue;
        fly(game, world, Math.min(all, 36) / 2.0, HIGH + 8, 38, 180, 0);
        shoot(game, "windows-%d-%03d".formatted(style, age));
      }
  }

  /** @return how wide the row is, or 0 with none */
  private static int houses(
      MinecraftServer server, int style, int plot, int floors, String color, int age) {
    BuildingPack pack = packs(server).styles().get(style).getFirst();
    Builder builder = new Builder(server.registryAccess().lookupOrThrow(Registries.BLOCK));
    Map<BlockPos, BlockState> all = new HashMap<>();
    int x = 0;
    var any = new BuildingPack.Wanted(plot, floors, color, age / 100.0, 1);
    for (String name : pack.fitting(any)) {
      CodeCityMod.LOG.info("LOOK house {}-{}-{}: {}", plot, floors, style, name);
      BlockPos corner = new BlockPos(x, HIGH + 1, 0);
      pack.make(any, name, pack.palette(x, HALFWAY), builder)
          .blocks()
          .forEach((p, b) -> all.put(p.offset(corner), b));
      x += plot + 3;
    }
    if (x > 0)
      show(
          player(server).level(), all, new BlockPos(-12, HIGH, -8),
          new BlockPos(Math.max(x, 330), HIGH + 70, 34));
    return x;
  }

  /** Which of the four seasons its commit was made in, where winter is 0 and starts in December. */
  private static int season(CityTree t) {
    return ((int) t.when() + 1) % 12 / 3;
  }

  /** A real repo's commits as trees around its city, one season after the other. */
  private static void forest(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    City city = world.getServer().computeOnServer(LookAround::city);
    game.runOnClient(mc -> mc.options.renderDistance().set(12));
    // Enough to draw a plan of it.
    for (var s : city.streets())
      CodeCityMod.LOG.info("LOOK street {} at {}", s.path(), s.base());
    for (CityTree t : city.trees())
      CodeCityMod.LOG.info(
          "LOOK tree {} {} {} {} in {}", t.x(), t.z(), t.width(), t.grown(),
          city.commit(t).folder());
    for (int season = 0; season < 4; season++) {
      int which = season;
      List<CityTree> some = city.trees().stream().filter(t -> season(t) == which).toList();
      CodeCityMod.LOG.info(
          "LOOK season {}: {} of {} trees", season, some.size(), city.trees().size());
      if (some.isEmpty()) continue;
      CityTree t = some.get(some.size() / 2);
      game.runOnClient(mc -> fog(true));
      Vec3 from = clearing(city, t);
      look(game, world, new Vec3(from.x, 20, from.z), new Vec3(t.x(), 11, t.z()));
      game.waitTicks(80);
      double ground =
          world
              .getServer()
              .computeOnServer(
                  s -> (double) ground(player(s).level(), Mth.floor(from.x), Mth.floor(from.z)));
      look(game, world, new Vec3(from.x, ground + 1, from.z), new Vec3(t.x(), ground + 11, t.z()));
      game.waitTicks(20);
      shoot(game, "forest-" + season + "-walk");
      look(game, world, new Vec3(from.x, ground + 1, from.z), new Vec3(t.x() + 0.5, ground + 3, t.z() + 0.5));
      game.waitTicks(60);
      game.getInput().pressKey(InputConstants.KEY_F1);
      shoot(game, "forest-" + season + "-card");
      game.getInput().pressKey(InputConstants.KEY_F1);
      CityForest.Standing seen = game.computeOnClient(mc -> Looking.tree());
      CodeCityMod.LOG.info("LOOK a card for {}", seen == null ? "nothing" : seen.commit());
      game.runOnClient(mc -> fog(false));
      look(game, world, new Vec3(t.x() + 70, 75, t.z() + 90), new Vec3(t.x(), 0, t.z()));
      game.waitTicks(100);
      shoot(game, "forest-" + season + "-over");
    }
  }

  /** How many cobwebs the buildings near the player have, by the years since their last edit. */
  private static void webs(ClientGameTestContext game) {
    game.runOnClient(
        mc -> {
          Map<Long, List<Integer>> found = new TreeMap<>();
          for (CityIcons.Icon i : IconRenderer.inCity()) {
            BlockRect r = i.base();
            var chunks = mc.level.getChunkSource();
            if (i.facts().work().edited() == null || !chunks.hasChunk(r.minX() >> 4, r.minZ() >> 4))
              continue;
            int webs = 0;
            for (BlockPos at :
                BlockPos.betweenClosed(
                    r.minX(), (int) Math.floor(i.doorY()), r.minZ(), r.maxX(), (int) Math.ceil(i.y()), r.maxZ()))
              if (mc.level.getBlockState(at).is(Blocks.COBWEB)) webs++;
            long years = (LocalDate.now().toEpochDay() - i.facts().work().edited()) / 365;
            found.computeIfAbsent(years, y -> new ArrayList<>()).add(webs);
          }
          found.forEach(
              (years, all) -> CodeCityMod.LOG.info("LOOK webs after {} years: {}", years, all));
        });
  }

  /** The sky all around, as it usually is and at its brightest. */
  private static void sky(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().resizeWindow(1800, 1055);
    for (double bright : new double[] {1, 1.6}) {
      WorldSettings s = WorldSettings.shipped();
      s.set(new WorldSettings.Field("SKY_CHANGE", "AMOUNT"), 0);
      s.set(
          new WorldSettings.Field("SCENE", "AURORA_INTENSITY"),
          SettingsLoader.worldSky().aurora() * bright);
      s.use();
      for (int way = 20; way < 360; way += 90) {
        fly(game, world, 0.5, 60, 40, way, -30);
        game.waitTicks(40);
        shoot(game, "sky-%s-%03d".formatted(bright == 1 ? "usual" : "bright", way));
      }
      fly(game, world, 0.5, 45, 120, 180, -8);
      game.waitTicks(80);
      shoot(game, "sky-%s-city".formatted(bright == 1 ? "usual" : "bright"));
    }
    WorldSettings.shipped().use();
  }

  /** Who made the commit of a tree. */
  private static List<String> people(City city, CityTree t) {
    return city.commit(t).people();
  }

  private static double wear(City city, StreetPlan p) {
    return city.folder(p.street()).work().wear();
  }

  /** A city's trees, those that most people made first. */
  private static List<CityTree> byAuthors(City city) {
    List<CityTree> trees = new ArrayList<>(city.trees());
    trees.sort(Comparator.comparingInt(t -> -people(city, t).size()));
    return trees;
  }

  /** Looks at a tree from the ground, and says where its middle is. */
  private static Vec3 byTree(
      ClientGameTestContext game, TestSingleplayerContext world, City city, CityTree t) {
    Vec3 from = clearing(city, t);
    look(game, world, new Vec3(from.x, 30, from.z), new Vec3(t.x() + 0.5, 6, t.z() + 0.5));
    game.waitTicks(100);
    int foot =
        world.getServer().computeOnServer(s -> ground(player(s).level(), (int) from.x, (int) from.z));
    Vec3 middle = new Vec3(t.x() + 0.5, foot + t.height() / 2.0, t.z() + 0.5);
    look(game, world, new Vec3(from.x, foot + 1, from.z), middle.subtract(0, 1.6, 0));
    return middle;
  }

  /** Trails of a small, a middling and a big allay, an arch pointed at, and the map. */
  private static void trails(ClientGameTestContext game, TestSingleplayerContext world) {
    game.runOnClient(mc -> mc.options.guiScale().set(3));
    game.getInput().resizeWindow(1800, 1055);
    City city = world.getServer().computeOnServer(LookAround::city);
    game.waitFor(mc -> Allays.isShown(), WAIT_TICKS);
    List<CityTree> alone =
        city.trees().stream()
            .filter(t -> people(city, t).size() == 1)
            .sorted(Comparator.comparingDouble(t -> Allays.amount(people(city, t).getFirst()).share()))
            .toList();
    for (int i : new int[] {0, alone.size() / 3, alone.size() - 1}) {
      byTree(game, world, city, alone.get(i));
      String who = people(city, alone.get(i)).getFirst();
      CodeCityMod.LOG.info("LOOK trail {} of {}: {} commits", i, alone.size(), Allays.commits(who));
      pointed(game, "trail-" + i, Looking::tree);
    }
    CityIcons.Street s =
        game.computeOnClient(
            mc ->
                IconRenderer.streets().stream()
                    .filter(o -> !o.isMain())
                    .max(Comparator.comparingDouble(CityIcons.Street::width)).orElseThrow());
    Vec3 out = new Vec3(Math.sin(s.way()), 0, Math.cos(s.way()));
    Vec3 gate = new Vec3(s.x(), s.ground(), s.z());
    look(game, world, gate.add(out.scale(12)), new Vec3(gate.x, s.y() - 2, gate.z));
    pointed(game, "arch", Looking::street);
    maps(game, world);
  }

  /** Says how many allays someone who just arrived could see from there. */
  private static void flying(ClientGameTestContext game, City city, int when) {
    List<String> everyone =
        city.trees().stream().flatMap(t -> people(city, t).stream()).distinct().toList();
    game.runOnClient(
        mc -> {
          Vec3 eye = mc.player.getEyePosition(1);
          List<Vec3> there =
              everyone.stream().map(Allays::place).filter(Objects::nonNull).toList();
          for (int within : new int[] {24, 48, 96})
            CodeCityMod.LOG.info(
                "LOOK arrive {}: {} allays of {} people with trees within {} blocks, {} of them in front",
                when, there.stream().filter(a -> a.distanceTo(eye) < within).count(),
                city.trees().stream()
                    .filter(t -> Math.hypot(t.x() - eye.x, t.z() - eye.z) < within)
                    .flatMap(t -> people(city, t).stream())
                    .distinct()
                    .count(),
                within,
                there.stream()
                    .filter(a -> a.distanceTo(eye) < within)
                    .filter(
                        a -> a.subtract(eye).normalize().dot(mc.player.getViewVector(1)) > 0.6)
                    .count());
        });
  }

  private static int longer(BlockRect at) {
    return Math.max(at.maxX() - at.minX(), at.maxZ() - at.minZ());
  }

  /** How many allays stay around someone who walks down the two longest streets. */
  private static void walk(ClientGameTestContext game, TestSingleplayerContext world, City city) {
    double y = game.computeOnClient(mc -> mc.player.getY()) + 1;
    List<CityStreet> longest =
        city.streets().stream()
            .sorted(Comparator.comparingInt(t -> -longer(t.base())))
            .limit(2).toList();
    for (CityStreet street : longest) {
      BlockRect at = street.base();
      boolean along = at.maxX() - at.minX() > at.maxZ() - at.minZ();
      int far = Math.min(120, longer(at));
      for (int n = 0; n <= far * 4; n++) {
        double to = n / 4.0;
        double x = along ? at.minX() + to : (at.minX() + at.maxX()) / 2.0;
        double z = along ? (at.minZ() + at.maxZ()) / 2.0 : at.minZ() + to;
        if (n == 0) fly(game, world, x, y, z, along ? -90 : 0, -5);
        else game.runOnClient(mc -> mc.player.setPos(x, y, z));
        game.waitTick();
        if (n % 60 == 59) flying(game, city, n / 60);
        if (n % 160 == 159) game.takeScreenshot("look-allay-walk-" + longest.indexOf(street) + "-" + n / 160);
      }
    }
  }

  /** One allay as it comes to a tree someone looks at, and on its way from there to the next. */
  private static void allays(ClientGameTestContext game, TestSingleplayerContext world) {
    game.runOnClient(mc -> mc.options.guiScale().set(3));
    game.getInput().resizeWindow(1800, 1055);
    City city = world.getServer().computeOnServer(LookAround::city);
    game.waitFor(mc -> Allays.isShown(), WAIT_TICKS);
    for (int i = 0; i < 6; i++) {
      flying(game, city, i);
      game.takeScreenshot("look-allay-arrive-" + i);
      game.waitTicks(60);
    }
    walk(game, world, city);
    CityTree t = byAuthors(city).getFirst();
    String who = people(city, t).getFirst();
    byTree(game, world, city, t);
    pointed(game, "allay-warm", Looking::tree);
    float at = game.computeOnClient(mc -> mc.player.getXRot());
    game.runOnClient(mc -> mc.player.setXRot(60));
    game.waitTicks(400);
    game.takeScreenshot("look-allay-0-elsewhere");
    game.runOnClient(mc -> mc.player.setXRot(at));
    for (int i = 0; i < 8; i++) {
      game.waitTicks(3);
      game.takeScreenshot("look-allay-1-comes-" + i);
    }
    for (int i = 0; i < 40; i++) {
      game.waitTicks(30);
      Vec3 now = game.computeOnClient(mc -> Allays.place(who));
      CodeCityMod.LOG.info("LOOK allay {} at {}", i, now);
      game.runOnClient(mc -> mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, now));
      if (i % 4 == 0) game.takeScreenshot("look-allay-2-goes-" + i / 4);
    }
  }

  /** The cards on their way in, as slowly as they can go. */
  private static void slide(ClientGameTestContext game, TestSingleplayerContext world) {
    game.runOnClient(mc -> mc.options.guiScale().set(3));
    game.getInput().resizeWindow(1800, 1055);
    City city = world.getServer().computeOnServer(LookAround::city);
    byTree(game, world, city, byAuthors(city).getFirst());
    float tilt = game.computeOnClient(mc -> mc.player.getXRot());
    game.runOnClient(
        mc -> {
          WorldSettings all = WorldSettings.shipped();
          all.set(new WorldSettings.Field("FILE_CARD", "SLIDE"), 2);
          all.set(new WorldSettings.Field("FILE_CARD", "DROP"), 2);
          all.use();
          mc.player.setXRot(-90);
        });
    game.waitTicks(100);
    game.runOnClient(mc -> mc.player.setXRot(tilt));
    for (int i = 0; i < 12; i++) {
      game.waitTicks(4);
      picture(game, "point-slide-" + i);
    }
  }


  /** What pointing at a tree, a road and a small building shows, in a window the size of a screen. */
  private static void point(ClientGameTestContext game, TestSingleplayerContext world) {
    slide(game, world);
    game.runOnClient(mc -> WorldSettings.shipped().use());
    game.runOnClient(mc -> mc.options.guiScale().set(3));
    game.getInput().resizeWindow(1800, 1055);
    City city = world.getServer().computeOnServer(LookAround::city);
    List<CityTree> trees = byAuthors(city);
    Vec3 middle = byTree(game, world, city, trees.getFirst());
    double foot = middle.y - trees.getFirst().height() / 2.0;
    pointed(game, "tree-ground", Looking::tree);
    for (int far : new int[] {60, 110}) {
      look(game, world, middle.add(far * 0.7, far * 0.7, 0), middle.subtract(0, 1.6, 0));
      pointed(game, "tree-air-" + far, Looking::tree);
    }
    game.runOnClient(
        mc -> {
          mc.options.enableVsync().set(false);
          mc.options.framerateLimit().set(260);
        });
    for (double above : new double[] {0, 4}) {
      game.runOnClient(
          mc -> {
            WorldSettings all = WorldSettings.shipped();
            all.set(new WorldSettings.Field("ALLAYS", "SEEN_ABOVE"), above);
            all.use();
          });
      game.waitTicks(20);
      game.runOnClient(mc -> drawn.clear());
      game.waitTicks(60);
      int frames = game.computeOnClient(mc -> drawn.size());
      CodeCityMod.LOG.info(
          "LOOK {} ms a frame, seen {} farther for each block up", 3000.0 / frames, above);
    }
    CityTree least = trees.stream().min(Comparator.comparingDouble(CityTree::width)).orElseThrow();
    Vec3 young = new Vec3(least.x() + 0.5, foot + least.height() / 2.0, least.z() + 0.5);
    look(game, world, young.add(4, 1.5, 4), young.add(0, 2, 0));
    for (int i = 0; i < 4; i++) {
      game.waitTicks(i == 0 ? 80 : 50);
      shoot(game, "point-allay-" + i);
    }
    StreetPlan wide =
        StreetPlan.of(city).stream()
            .filter(p -> p.from() != null && length(p) > 40)
            .max(Comparator.comparingInt(p -> p.street().width()))
            .orElseThrow();
    BlockRect road = wide.road();
    double roadX = (road.minX() + road.maxX()) / 2.0;
    double roadZ = (road.minZ() + road.maxZ()) / 2.0;
    look(game, world, new Vec3(roadX + 30, 70, roadZ + 30), new Vec3(roadX, -1.6, roadZ));
    pointed(game, "road-air", Looking::street);
    look(game, world, new Vec3(roadX, 1, roadZ), new Vec3(roadX + 1.5, -1, roadZ + 1.5));
    pointed(game, "looking-down", Looking::street);
    look(game, world, new Vec3(roadX, 1, roadZ), new Vec3(roadX, 40, roadZ + 30));
    pointed(game, "looking-up", Looking::street);
    webs(game);
    CityBuilding small =
        city.buildings().stream()
            .filter(b -> !city.file(b).isEmpty())
            .min(Comparator.comparingInt(CityBuilding::height))
            .orElseThrow();
    double x = (small.base().minX() + small.base().maxX()) / 2.0;
    double z = (small.base().minZ() + small.base().maxZ()) / 2.0;
    for (int up : new int[] {40, 90}) {
      fly(game, world, x, up, z, 0, 90);
      pointed(game, "small-above-" + up, Looking::file);
    }
    fly(game, world, 0.5, 60, 40, 20, -35);
    pointed(game, "sky", () -> "the sky");
    fly(game, world, 0.5, 60, 40, 200, -60);
    pointed(game, "sky-high", () -> "the sky");
    String widest = wide.street().path();
    CityIcons.Street street =
        game.computeOnClient(
            mc ->
                IconRenderer.streets().stream()
                    .filter(o -> o.path().equals(widest)).findFirst().orElseThrow());
    Vec3 out = new Vec3(Math.sin(street.way()), 0, Math.cos(street.way()));
    Vec3 gate = new Vec3(street.x(), street.ground(), street.z());
    look(game, world, gate.add(out.scale(16)), new Vec3(gate.x, street.y() - 2, gate.z));
    pointed(game, "street-ground", Looking::street);
    CityIcons.Icon tall =
        game.computeOnClient(
            mc ->
                IconRenderer.inCity().stream()
                    .max(Comparator.comparingDouble(CityIcons.Icon::y)).orElseThrow());
    Vec3 door = new Vec3(tall.doorX(), tall.doorY(), tall.doorZ());
    Vec3 inside =
        new Vec3(
            (tall.base().minX() + tall.base().maxX()) / 2.0, tall.doorY() + 4,
            (tall.base().minZ() + tall.base().maxZ()) / 2.0);
    Vec3 away = door.subtract(inside).multiply(1, 0, 1).normalize();
    look(game, world, door.add(away.scale(4)).add(away.yRot(1.57f).scale(12)), inside);
    pointed(game, "building-ground", Looking::file);
    look(game, world, inside.add(away.scale(90)).add(30, 60, 30), inside.add(0, 8, 0));
    pointed(game, "building-air", Looking::file);
    // One of each era, each as worn as they come.
    int eras = game.computeOnClient(mc -> IconRenderer.here().eras().badges().size());
    for (int i = 0; i < eras; i++) {
      int era = i;
      CityIcons.Icon one =
          game.computeOnClient(
              mc ->
                  IconRenderer.inCity().stream()
                      .filter(o -> o.badge().at() == era && !o.badge().era().isEmpty())
                      .max(Comparator.comparingDouble(o -> o.facts().work().wear()))
                      .orElse(null));
      if (one == null) continue;
      Vec3 way = new Vec3(one.doorX(), one.doorY(), one.doorZ());
      Vec3 in =
          new Vec3(
              (one.base().minX() + one.base().maxX()) / 2.0, one.doorY() + 2,
              (one.base().minZ() + one.base().maxZ()) / 2.0);
      look(game, world, way.add(way.subtract(in).multiply(1, 0, 1).normalize().scale(4)), in);
      CodeCityMod.LOG.info("LOOK era {}: {} edits, {} worn", i, one.facts().work().weeks(),
          one.facts().work().wear());
      pointed(game, "era-" + i, Looking::file);
    }
    for (int turn = 0; turn < 3; turn++) {
      Vec3 to = gate.subtract(out.yRot(turn * 0.5f).scale(-10));
      Vec3 stands = gate.add(out.scale(-30));
      look(game, world, stands, stands.add(to.subtract(gate)));
      pointed(game, "way-out-" + turn, () -> "the bar");
    }
    CityIcons.Street main =
        game.computeOnClient(
            mc ->
                IconRenderer.streets().stream()
                    .filter(CityIcons.Street::isMain).findFirst().orElseThrow());
    CityIcons.Gem gem = game.computeOnClient(mc -> IconRenderer.here().gem());
    Vec3 back = new Vec3(Math.sin(main.way()), 0, Math.cos(main.way()));
    double wideMain = gem.street();
    Vec3 hangs = new Vec3(gem.x(), gem.y() + wideMain * 0.5, gem.z());
    look(game, world, new Vec3(gem.x(), gem.y(), gem.z()).add(back.scale(3 * wideMain)), hangs);
    pointed(game, "gem", Looking::street);
    Vec3 inMain = new Vec3(gem.x(), 1, gem.z()).add(back.scale(-40));
    look(game, world, inMain, inMain.add(back.scale(-2)).subtract(0, 2, 0));
    pointed(game, "main-down", Looking::street);
    look(game, world, inMain, inMain.add(back.scale(20)));
    pointed(game, "main-to-gem", () -> "the way back");
    CityIcons.Icon deepest =
        game.computeOnClient(
            mc ->
                IconRenderer.inCity().stream()
                    .max(Comparator.comparingInt(i -> i.facts().path().length())).orElseThrow());
    Vec3 deepDoor = new Vec3(deepest.doorX(), deepest.doorY(), deepest.doorZ());
    Vec3 deepMiddle =
        new Vec3(
            (deepest.base().minX() + deepest.base().maxX()) / 2.0, deepest.doorY() + 2,
            (deepest.base().minZ() + deepest.base().maxZ()) / 2.0);
    look(
        game, world,
        deepDoor.add(deepDoor.subtract(deepMiddle).multiply(1, 0, 1).normalize().scale(4)),
        deepMiddle);
    pointed(game, "longest-path", Looking::file);
    List<CityIcons.Icon> oldest =
        game.computeOnClient(
            mc ->
                IconRenderer.inCity().stream()
                    .filter(i -> i.facts().work().edited() != null)
                    .filter(i -> i.base().area() > 200 && i.y() < 40)
                    .sorted(Comparator.comparingLong(i -> i.facts().work().edited()))
                    .limit(2).toList());
    for (int i = 0; i < oldest.size(); i++) {
      CityIcons.Icon old = oldest.get(i);
      BlockRect plot = old.base();
      Vec3 mid =
          new Vec3((plot.minX() + plot.maxX()) / 2.0, old.doorY() + 4, (plot.minZ() + plot.maxZ()) / 2.0);
      double aside = (plot.maxX() - plot.minX()) / 2.0 + 14;
      look(game, world, new Vec3(mid.x + aside, old.y() + 14, mid.z + aside), mid);
      pointed(game, "old-air-" + i, Looking::file);
      // Bare ground on its plot, which is not the building.
      Vec3 bare =
          game.computeOnClient(
              mc -> {
                int low = (int) Math.floor(old.doorY());
                for (int px = plot.minX(); px < plot.maxX(); px++)
                  for (int pz = plot.minZ(); pz < plot.maxZ(); pz++)
                    if (mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, px, pz) <= low)
                      return new Vec3(px + 0.5, low, pz + 0.5);
                return null;
              });
      if (bare == null) continue;
      look(game, world, bare.add(1, 12, 1), bare.subtract(0, 1.6, 0));
      pointed(game, "old-bare-" + i, Looking::file);
    }
    city.buildings().stream()
        .filter(b -> city.file(b).isEmpty())
        .findFirst()
        .ifPresent(
            lot -> {
              double lotX = (lot.base().minX() + lot.base().maxX()) / 2.0;
              double lotZ = (lot.base().minZ() + lot.base().maxZ()) / 2.0;
              look(game, world, new Vec3(lotX + 8, 12, lotZ + 8), new Vec3(lot.base().minX() + 0.5, -1.1, lotZ));
              pointed(game, "empty-lot", Looking::file);
            });
    int[][] windows = {{1800, 1055}, {960, 720}};
    for (int[] window : windows) {
      game.getInput().resizeWindow(window[0], window[1]);
    }
  }

  /** What the locator bar says at many spots, next to what someone comes to by walking on. */
  private static void bar(ClientGameTestContext game, TestSingleplayerContext world) {
    game.waitFor(mc -> !IconRenderer.streets().isEmpty(), WAIT_TICKS);
    fly(game, world, 0, 1, 0, 0, 0);
    WorldSettings quick = WorldSettings.shipped();
    quick.set(new WorldSettings.Field("HOVER", "DELAY"), 0);
    quick.set(new WorldSettings.Field("LANDMARKS", "FADE"), 0);
    quick.set(new WorldSettings.Field("LANDMARKS", "SLIDE"), 0);
    game.runOnClient(mc -> quick.use());
    List<CityIcons.Street> all = game.computeOnClient(mc -> IconRenderer.streets());
    SplittableRandom luck = new SplittableRandom(3);
    int spots = 0;
    int named = 0;
    int deepest = 0;
    List<String> wrong = new ArrayList<>();
    int every = Math.max(1, all.size() / 150);
    for (int n = 0; n < all.size(); n += every) {
      CityIcons.Street s = all.get(n);
      BlockRect r = s.road();
      deepest = Math.max(deepest, (int) s.path().chars().filter(c -> c == '/').count() + 1);
      double midX = (r.minX() + r.maxX()) / 2.0;
      double midZ = (r.minZ() + r.maxZ()) / 2.0;
      double inX = Math.sin(s.way());
      double inZ = Math.cos(s.way());
      double half = length(s) / 2;
      // Before its entrance, right past it, in the middle, at the far end and beside it.
      double[][] at = {
        {s.x() + 6 * inX, s.z() + 6 * inZ}, {s.x() - 4 * inX, s.z() - 4 * inZ}, {midX, midZ},
        {midX - (half - 2) * inX, midZ - (half - 2) * inZ},
        {midX + (s.width() + 12) * inZ, midZ + (s.width() + 12) * inX}
      };
      double out = Math.toDegrees(-s.way());
      for (double[] spot : at)
        for (double yaw : new double[] {out, out + 180, out + 90, luck.nextDouble(360)}) {
          String said =
              game.computeOnClient(
                  mc -> {
                    // Nobody stands exactly on the edge of a street.
                    mc.player.snapTo(
                        spot[0] + 0.13, s.ground() + 0.5, spot[1] + 0.17, (float) yaw, 0);
                    Landmarks.update(mc);
                    return compare(all, mc.player.position(), mc.player.getYRot());
                  });
          spots++;
          if (said == null) continue;
          if (said.isEmpty()) named++;
          else wrong.add(s.path() + ": " + said);
        }
    }
    CodeCityMod.LOG.info(
        "LOOK bar: {} spots, {} with a street ahead that was right, {} wrong, {} deep",
        spots, named, wrong.size(), deepest);
    wrong.stream().limit(12).forEach(w -> CodeCityMod.LOG.info("LOOK bar wrong: {}", w));
    game.runOnClient(mc -> WorldSettings.shipped().use());
    CityIcons.Street deep =
        all.stream()
            .filter(s -> length(s) > 30)
            .max(Comparator.comparingLong(s -> s.path().chars().filter(c -> c == '/').count()))
            .orElseThrow();
    BlockRect r = deep.road();
    double out = Math.toDegrees(-deep.way());
    for (int turn : new int[] {0, 60, 90}) {
      fly(
          game, world, (r.minX() + r.maxX()) / 2.0, deep.ground(), (r.minZ() + r.maxZ()) / 2.0,
          (float) (out + turn), 0);
      shoot(game, "bar-deep-" + turn);
    }
    if (!wrong.isEmpty()) throw new AssertionError(wrong.size() + " of " + spots + " were wrong");
  }

  /** Whether the bar is right that it's there, but on a corner smaller than a step. */
  private static boolean isCorner(List<CityIcons.Street> all, Vec3 at, double look) {
    double far = Landmarks.far() + 1e-6;
    return all.stream()
        .filter(s -> s.path().equals(Landmarks.ahead()) && !s.grounds().isOn(at.x, at.z))
        .anyMatch(s -> s.grounds().isOn(at.x - Math.sin(look) * far, at.z + Math.cos(look) * far));
  }

  /** Null with nothing ahead and nothing said, empty if the bar is right, or what's wrong. */
  private static String compare(List<CityIcons.Street> all, Vec3 at, double yaw) {
    List<CityIcons.Street> on = all.stream().filter(s -> s.grounds().isOn(at.x, at.z)).toList();
    for (CityIcons.Street s : on)
      if (Landmarks.marked().contains(s.path())) return "has " + s.path() + ", which it's on";
    boolean onMain = on.stream().anyMatch(CityIcons.Street::isMain);
    if (!Landmarks.marked().contains(onMain ? Landmarks.PORTAL : RepoPath.TOP))
      return "doesn't say where the repo or the portal is";
    if (Landmarks.marked().contains(onMain ? RepoPath.TOP : Landmarks.PORTAL))
      return "says where the portal is from outside, or the repo on it";
    long starts = Landmarks.marked().stream().filter(p -> p.startsWith("start:")).count();
    boolean onSide = on.stream().anyMatch(s -> !s.isMain());
    if (starts != (onSide ? 1 : 0)) return "has " + starts + " ways to an entrance";
    double look = Math.toRadians(yaw);
    double step = 0.2;
    for (double far = 0; far < 1500; far += step) {
      double x = at.x - Math.sin(look) * far;
      double z = at.z + Math.cos(look) * far;
      List<String> there =
          all.stream()
              .filter(s -> !on.contains(s) && s.grounds().isOn(x, z))
              .map(CityIcons.Street::path)
              .toList();
      if (there.isEmpty()) continue;
      if (!there.contains(Landmarks.ahead()) || !Landmarks.marked().contains(Landmarks.ahead()))
        return isCorner(all, at, look) && Landmarks.far() <= far ? ""
            : "says " + Landmarks.ahead() + " but walks to " + there + " in " + far;
      boolean same = Math.abs(Landmarks.far() - far) < 2 * step;
      return same ? "" : there + " is " + far + " away, not " + Landmarks.far();
    }
    return Landmarks.ahead() == null ? null : isCorner(all, at, look) ? "" : "says " + Landmarks.ahead() + " and there's nothing";
  }

  private static void pointed(ClientGameTestContext game, String name, Supplier<Object> at) {
    game.waitTicks(40);
    Object seen = game.computeOnClient(mc -> at.get());
    CodeCityMod.LOG.info("LOOK {}: {}", name, seen == null ? "NOTHING" : "found");
    game.takeScreenshot("look-point-" + name);
  }

  /** Somewhere to look at a tree from with nothing in the way, as near a street as there is. */
  private static Vec3 clearing(City city, CityTree seen) {
    double least = Double.MAX_VALUE;
    Vec3 best = new Vec3(seen.x() + 30, 0, seen.z());
    for (int turn = 0; turn < 24; turn++) {
      int x = (int) (seen.x() + 30 * Math.cos(turn * Math.PI / 12));
      int z = (int) (seen.z() + 30 * Math.sin(turn * Math.PI / 12));
      if (city.buildings().stream().anyMatch(b -> b.base().distance(x, z) < 5)) continue;
      if (city.trees().stream().anyMatch(t -> Math.hypot(t.x() - x, t.z() - z) < t.width() / 2 + 3)) continue;
      double far =
          city.streets().stream().mapToDouble(r -> r.base().distance(x, z)).min().orElse(0);
      if (far >= 6 && far < least) {
        least = far;
        best = new Vec3(x + 0.5, 0, z + 0.5);
      }
    }
    return best;
  }

  private static int ground(ServerLevel level, int x, int z) {
    return level.getChunkAt(new BlockPos(x, 0, z))
        .getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);
  }

  private static void fog(boolean on) {
    WorldSettings all = WorldSettings.shipped();
    all.set(new WorldSettings.Field("SCENE", "FOG_ENABLED"), on);
    all.set(new WorldSettings.Field("REPO_LABEL", "ENABLED"), false);
    all.use();
  }

  /** Four ages of a tree side by side, then one of every month. */
  private static void trees(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    game.runOnClient(mc -> fog(false));
    TreeLook look = SettingsLoader.trees();
    world.getServer().runCommand("effect give @a night_vision infinite 0 true");
    double[] grown = {0.05, 0.35, 0.6, 0.8, 0.9, 0.97};
    double[] share = {0.5, 0.4, 0.9, 0.2, 0.6, 1};
    String[] seasons = {"winter", "spring", "summer", "fall"};
    double[] when = {0.5, 3.5, 6.5, 9.5};
    for (int i = 0; i < 4; i++) {
      List<CityTree> ages = new ArrayList<>();
      double x = 0;
      for (int n = 0; n < grown.length; n++) {
        double wide = look.width(new Amount(share[n]));
        ages.add(tree(look, (int) (x + wide / 2), 0, grown[n], share[n], when[i]));
        x += wide + 6;
      }
      stand(world, look, ages);
      fly(game, world, x / 2, HIGH + 14, 62, 180, 2);
      shoot(game, "trees-" + seasons[i]);
      fly(game, world, ages.get(3).x() + 8, HIGH + 12, 28, 180, 8);
      shoot(game, "trees-" + seasons[i] + "-close");
      List<CityTree> ways = new ArrayList<>();
      for (int n = 0; n < 7; n++) ways.add(tree(look, 12 + 24 * n, 0, 0.8, 0.45, when[i]));
      stand(world, look, ways);
      fly(game, world, 12 * ways.size(), HIGH + 14, 74, 180, 2);
      shoot(game, "trees-" + seasons[i] + "-ways");
    }
    world.getServer().runCommand("effect clear @a");
  }

  private static CityTree tree(
      TreeLook look, int x, int z, double grown, double share, double when) {
    return new CityTree(
        x, z, look.height(grown), look.width(new Amount(share)), grown, when, "tree " + x + when);
  }

  private static void stand(TestSingleplayerContext world, TreeLook look, List<CityTree> trees) {
    Map<BlockPos, BlockState> out = new HashMap<>();
    for (CityTree t : trees)
      Trees.alone(t, look)
          .forEach(
              (s, block) ->
                  out.put(
                      new BlockPos(t.x() + s.x(), HIGH + 1 + s.y(), t.z() + s.z()),
                      NamedBlocks.state(block)));
    BlockPos low = new BlockPos(-20, HIGH, -60);
    BlockPos high = new BlockPos(190, HIGH + 45, 40);
    world.getServer().runOnServer(s -> show(player(s).level(), out, low, high));
  }

  /** Along the oldest street there can be in each era, a narrow one and a wide one. */
  private static void grown(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    world.getServer().runCommand("effect give @a night_vision infinite 0 true");
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    List<String> sizes = List.of("street", "high_street");
    for (int style = 0; style < styles; style++) {
      int row = style;
      int[] ends = world.getServer().computeOnServer(s -> stand(s, row, sizes, 100, 0, 60));
      fly(game, world, ends[1] / 2.0, HIGH + 10, -9, 180, 30);
      shoot(game, "grown-" + style);
    }
  }

  /** Where people arrive, in each era, with the gate that holds the gem: the widest, then every width. */
  private static void plazas(ClientGameTestContext game, TestSingleplayerContext world) {
    boolean sizes = System.getProperty("codecity.look.only", "").endsWith("sizes");
    if (!sizes) shoot(game, "plaza-city");
    game.getInput().pressKey(InputConstants.KEY_F1);
    // The name over the city below would hang behind every one of these.
    game.runOnClient(
        mc -> {
          WorldSettings s = WorldSettings.shipped();
          s.set(new WorldSettings.Field("REPO_LABEL", "ENABLED"), false);
          s.use();
        });
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    for (int style = 0; style < styles; style++) {
      int row = style;
      for (int wide : sizes ? new int[] {11, 9, 7, 5} : new int[] {15}) {
        CityIcons.Gem gem = world.getServer().computeOnServer(s -> plaza(s, row, wide));
        game.runOnClient(mc -> GemRenderer.alsoShow(() -> List.of(gem)));
        double middle = gem.x();
        String name = "plaza-" + style + "-" + "%02d".formatted(wide);
        world.getServer().runCommand("effect clear @a night_vision");
        if (wide == 15) {
          fly(game, world, middle, HIGH + 1.6, 25.5, 180, -14);
          snap(game, name + "-arriving");
          fly(game, world, middle, HIGH + 22, 30, 180, 50);
          snap(game, name + "-above");
        }
        if (sizes) world.getServer().runCommand("effect give @a night_vision infinite 0 true");
        fly(game, world, middle, HIGH + 8, 12 + wide / 2.0, 180, -2);
        snap(game, name + "-gate");
        if (wide != 15) continue;
        fly(game, world, middle + 16, HIGH + 9, 14, 135, 0);
        snap(game, name + "-side");
      }
    }
    game.runOnClient(mc -> GemRenderer.alsoShow(List::of));
  }

  private static CityIcons.Gem plaza(MinecraftServer server, int style, int wide) {
    ServerLevel level = player(server).level();
    Builder builder = new Builder(server.registryAccess().lookupOrThrow(Registries.BLOCK));
    BuildingPack pack = packs(server).styles().get(style).getFirst();
    int plazaWide = (int) SettingsLoader.worldPlaza().width() / 4;
    int plazaDeep = (int) SettingsLoader.worldPlaza().depth() / 4;
    double age = 0.5;
    Ground open = new Ground(plazaWide, plazaDeep, age, style);
    Ground road = new Ground(wide, 40, age, style);
    Map<BlockPos, BlockState> all = new HashMap<>();
    pack.lay(pack.piece(Use.PLAZA, open).orElseThrow(), open, pack.palette(open.seed(), HALFWAY), builder)
        .blocks()
        .forEach((p, s) -> all.put(p.offset(0, HIGH + 1, 0), s));
    String gate = pack.piece(Use.MAIN, road).orElseThrow();
    int in = (plazaWide - road.wide()) / 2;
    pack.lay(gate, road, pack.palette(road.seed(), HALFWAY), builder)
        .blocks()
        .forEach((p, s) -> all.put(p.offset(in, HIGH + 1, -road.deep()), s));
    show(
        level, all, new BlockPos(-12, HIGH, -road.deep()),
        new BlockPos(plazaWide + 12, HIGH + 40, plazaDeep + 12));
    BuildingPack.Entrance top = pack.entrance(gate, road);
    return new CityIcons.Gem(
        plazaWide / 2f, HIGH + 1 + top.high(), (float) -top.top(), road.wide(), "",
        new BlockRect(0, 0, plazaWide, plazaDeep));
  }

  private static Packs packs(MinecraftServer server) {
    return Packs.read(
        server.getResourceManager(), server.registryAccess().lookupOrThrow(Registries.BLOCK));
  }

  /** One building of every style as it ages from left to right, small to tall, from two sides. */
  private static void wear(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    world.getServer().runCommand("effect give @a night_vision infinite 0 true");
    boolean streets = System.getProperty("codecity.look.only", "").endsWith("streets");
    List<Integer> ages =
        System.getProperty("codecity.look.only", "").contains("early")
            ? List.of(0, 1, 5, 10, 20, 30)
            : List.of(30, 42, 60, 75, 90, 100);
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    for (int style = 0; style < styles; style++) {
      int row = style;
      if (streets) {
        int wide = world.getServer().computeOnServer(s -> agedStreets(s, row, ages, List.of(0.0)));
        fly(game, world, wide / 2.0, HIGH + 24, 14, 180, 42);
        snap(game, "wear-street-" + style);
        continue;
      }
      for (int[] size : new int[][] {{11, 2}, {17, 5}, {29, 14}}) {
        int wide = world.getServer().computeOnServer(s -> aged(s, row, size[0], size[1], ages, List.of(0.0)));
        double away = Math.max(wide * 0.46, size[1] * 4.5);
        String name = "wear-%d-%02d".formatted(style, size[1]);
        fly(game, world, wide / 2.0, HIGH + size[1] * 2.5, size[0] + away, 180, 8);
        shoot(game, name + "-front");
        fly(game, world, wide / 2.0, HIGH + size[1] * 2.5, -away, 0, 8);
        shoot(game, name + "-back");
      }
    }
  }

  /** Streets and buildings on their way to the next style, new ones on the left and worn ones on the right. */
  private static void blend(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    world.getServer().runCommand("effect give @a night_vision infinite 0 true");
    List<Double> parts = List.of(0.0, 0.35, 0.7, 1.0);
    List<Integer> ages = List.of(0, 60);
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    for (int style = 0; style < styles - 1; style++) {
      int row = style;
      int streets = world.getServer().computeOnServer(s -> agedStreets(s, row, ages, parts));
      for (int half = 0; half < ages.size(); half++) {
        fly(game, world, streets * (0.25 + 0.5 * half), HIGH + 15, 9, 180, 38);
        snap(game, "blend-" + style + "-streets-" + ages.get(half));
      }
      int wide = world.getServer().computeOnServer(s -> aged(s, row, 20, 4, ages, parts));
      for (int half = 0; half < ages.size(); half++) {
        fly(game, world, wide * (0.25 + 0.5 * half), HIGH + 16, 20 + wide * 0.24, 180, 10);
        shoot(game, "blend-" + style + "-houses-" + ages.get(half));
      }
    }
  }

  /** Every building with a fire in it, its roof from two corners, and a list of fires left open. */
  private static void chimneys(ClientGameTestContext game, TestSingleplayerContext world) {
    game.getInput().pressKey(InputConstants.KEY_F1);
    world.getServer().runCommand("effect give @a night_vision infinite 0 true");
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    for (int style = 0; style < styles; style++) {
      int row = style;
      Map<String, BuildingPack.Wanted> smoking =
          world.getServer().computeOnServer(s -> smoking(s, row));
      for (var one : smoking.entrySet()) {
        BuildingPack.Wanted w = one.getValue();
        BlockPos fire = world.getServer().computeOnServer(s -> lone(s, row, one.getKey(), w));
        double x = fire.getX() + 0.5;
        double z = fire.getZ() + 0.5;
        String name = "chimney-%d-%s".formatted(style, one.getKey());
        fly(game, world, x - 7, fire.getY() + 3, z - 7, -45, 28);
        shoot(game, name + "-a");
        fly(game, world, x + 7, fire.getY() + 3, z + 7, 135, 28);
        shoot(game, name + "-b");
      }
    }
  }

  /** The smallest plot of each building that has a fire, once every size was checked for open ones. */
  private static Map<String, BuildingPack.Wanted> smoking(MinecraftServer server, int style) {
    BuildingPack pack = packs(server).styles().get(style).getFirst();
    Builder builder = new Builder(server.registryAccess().lookupOrThrow(Registries.BLOCK));
    Map<String, BuildingPack.Wanted> found = new TreeMap<>();
    int checked = 0;
    for (int plot = 5; plot <= 45; plot++) {
      for (int floors = 1; floors <= 16; floors++) {
        var w = new BuildingPack.Wanted(plot, floors, "red", 0, 7);
        for (String name : pack.fitting(w)) {
          var blocks = pack.make(w, name, pack.palette(7, HALFWAY), builder).blocks();
          for (var b : blocks.entrySet()) {
            if (!b.getValue().is(Blocks.CAMPFIRE)) continue;
            checked++;
            found.putIfAbsent(name, w);
            for (var side : Direction.Plane.HORIZONTAL) {
              BlockState next = blocks.get(b.getKey().relative(side));
              if (next == null || next.isAir()) {
                System.out.println("FIRE OPEN " + name + " " + plot + " " + floors + " " + side);
              }
            }
          }
        }
      }
    }
    System.out.println("FIRES CHECKED style " + style + ": " + checked + " in " + found.keySet());
    return found;
  }

  /** @return where its highest fire burns */
  private static BlockPos lone(
      MinecraftServer server, int style, String name, BuildingPack.Wanted w) {
    BuildingPack pack = packs(server).styles().get(style).getFirst();
    Builder builder = new Builder(server.registryAccess().lookupOrThrow(Registries.BLOCK));
    Map<BlockPos, BlockState> all = new HashMap<>();
    pack.make(w, name, pack.palette(7, HALFWAY), builder)
        .blocks()
        .forEach((p, b) -> all.put(p.offset(0, HIGH + 1, 0), b));
    show(
        player(server).level(), all, new BlockPos(-12, HIGH, -40),
        new BlockPos(200, HIGH + 90, 60));
    return all.entrySet().stream()
        .filter(e -> e.getValue().is(Blocks.CAMPFIRE))
        .map(Map.Entry::getKey)
        .max(Comparator.comparingInt(BlockPos::getY))
        .orElseThrow();
  }

  /** @return how wide the row is */
  private static int aged(
      MinecraftServer server, int style, int plot, int floors, List<Integer> ages,
      List<Double> parts) {
    BuildingPack pack = packs(server).styles().get(style).getFirst();
    Builder builder = new Builder(server.registryAccess().lookupOrThrow(Registries.BLOCK));
    Map<BlockPos, BlockState> all = new HashMap<>();
    int x = 0;
    for (int age : ages)
      for (double part : parts) {
        var w = new BuildingPack.Wanted(plot, floors, "red", age / 100.0, 7);
        String name = pack.fitting(w).stream().sorted().findFirst().orElseThrow();
        BlockPos corner = new BlockPos(x, HIGH + 1, 0);
        pack.make(w, name, pack.palette(7, part), builder)
            .blocks()
            .forEach((p, b) -> all.put(p.offset(corner), b));
        x += plot + 3;
      }
    show(
        player(server).level(), all, new BlockPos(-12, HIGH, -40),
        new BlockPos(200, HIGH + 90, 60));
    return x - 3;
  }

  private static int agedStreets(
      MinecraftServer server, int style, List<Integer> ages,
      List<Double> parts) {
    BuildingPack pack = packs(server).styles().get(style).getFirst();
    Builder builder = new Builder(server.registryAccess().lookupOrThrow(Registries.BLOCK));
    Map<BlockPos, BlockState> all = new HashMap<>();
    int wide = pack.buildings().get("street").size().getX();
    int x = 0;
    for (int age : ages)
      for (double part : parts) {
        BlockPos corner = new BlockPos(x, HIGH + 1, -34);
        Ground ground = new Ground(wide, 34, age / 100.0, 3);
        pack.lay("street", ground, pack.palette(3, part), builder)
            .blocks()
            .forEach((p, b) -> all.put(p.offset(corner), b));
        x += wide + 2;
      }
    show(
        player(server).level(), all, new BlockPos(-12, HIGH, -60),
        new BlockPos(200, HIGH + 40, 40));
    return x - 2;
  }

  /** Lays the start of streets on a lawn, at least that long, and says where each one ends. */
  private static int[] stand(
      MinecraftServer server, int style, List<String> sizes, double age, int back, int least) {
    ServerLevel level = player(server).level();
    Builder builder = new Builder(server.registryAccess().lookupOrThrow(Registries.BLOCK));
    BuildingPack pack = packs(server).styles().get(style).getFirst();
    int[] ends = new int[sizes.size()];
    Map<BlockPos, BlockState> all = new HashMap<>();
    int x = 0;
    for (int i = 0; i < sizes.size(); i++) {
      Building piece = pack.buildings().get(sizes.get(i));
      int wide = piece.size().getX();
      int deep = Math.max(least, piece.size().getZ());
      Ground ground = new Ground(wide, deep, age / 100, i);
      BlockPos corner = new BlockPos(x, HIGH + 1, back - deep);
      pack.lay(sizes.get(i), ground, pack.palette(ground.seed(), HALFWAY), builder)
          .blocks()
          .forEach((p, s) -> all.put(p.offset(corner), s));
      x += wide + GAP;
      ends[i] = x - GAP;
    }
    show(
        level, all, new BlockPos(-12, HIGH, back - 30 - least), new BlockPos(x + 12 + least, HIGH + 24 + least, back + 30));
    return ends;
  }

  /** Finds blocks along real streets that hang in the air or miss their neighbors, then draws all. */
  private static void audit(ClientGameTestContext game, TestSingleplayerContext world) {
    List<CityStreets.Entrance> all =
        world.getServer().computeOnServer(s ->
            CodeCityMod.services(s).worlds().city(player(s).level().dimension()).orElseThrow()
                .streets().entrances());
    Map<String, Integer> done = new HashMap<>();
    Map<String, List<String>> wrong = new TreeMap<>();
    for (CityStreets.Entrance e : all) {
      double age = 100 * e.facts().work().wear();
      String kind =
          "era " + e.facts().work().style()
              + (age < 33 ? " new" : age < 66 ? " worn" : " old");
      if (done.merge(kind + e.street().street().width(), 1, Integer::sum) > 6) continue;
      world.getServer().runOnServer(s -> check(player(s).level(), e, kind, wrong));
    }
    CodeCityMod.LOG.info("LOOK audit covers {}", new TreeMap<>(done));
    wrong.forEach(
        (what, where) ->
            CodeCityMod.LOG.info("LOOK audit {} x{} {}", what, where.size(),
                where.subList(0, what.startsWith("unjoined") ? 1 : Math.min(12, where.size()))));
    game.getInput().pressKey(InputConstants.KEY_F1);
    world.getServer().runCommand("effect give @a night_vision infinite 0 true");
    if (System.getProperty("codecity.look.only", "").endsWith("scan")) return;
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    for (int style = 0; style < styles; style++)
      for (int age : new int[] {0, 100}) {
        int row = style;
        for (String set : List.of("things", "roads")) {
          List<String> names =
              world.getServer().computeOnServer(s -> drawn(packs(s).styles().get(row).getFirst(), set));
          for (int from = 0; from < names.size(); from += 4) {
            List<String> some = names.subList(from, Math.min(names.size(), from + 4));
            int[] ends =
                world.getServer()
                    .computeOnServer(s -> stand(s, row, some, age, 0, set.equals("roads") ? 24 : 1));
            int wide = ends[ends.length - 1];
            CodeCityMod.LOG.info("LOOK audit {} {} {} {}: {}", style, set, age, from, some);
            double back = 5 + wide * 0.4;
            fly(game, world, wide / 2.0, HIGH + 3 + back * 0.45, back, 180, 20);
            shoot(game, "audit-" + style + "-" + set + "-" + age + "-" + from);
          }
        }
      }
  }

  private static List<String> drawn(BuildingPack pack, String set) {
    Set<Use> uses =
        set.equals("roads")
            ? Set.of(Use.STREET, Use.MAIN)
            : Set.of(Use.THING, Use.END, Use.DOORWAY, Use.EMPTY);
    return pack.buildings().entrySet().stream()
        .filter(e -> uses.contains(e.getValue().use()))
        .map(Map.Entry::getKey)
        .sorted()
        .toList();
  }

  private static String name(Map<BlockPos, BlockState> blocks, BlockPos p) {
    BlockState s = blocks.get(p);
    return s == null ? "air" : s.getBlock().getDescriptionId().replaceFirst(".*[.]", "");
  }

  private static void check(
      ServerLevel level, CityStreets.Entrance e, String kind, Map<String, List<String>> wrong) {
    BlockRect r = e.street().road().grow(3);
    // The game only joins blocks up in a chunk once someone is near it.
    for (int x = r.minX() >> 4; x <= r.maxX() >> 4; x++)
      for (int z = r.minZ() >> 4; z <= r.maxZ() >> 4; z++)
        level.getChunk(x, z).postProcessGeneration(level);
    int top = 24;
    Map<BlockPos, BlockState> blocks = new HashMap<>();
    for (BlockPos p : BlockPos.betweenClosed(r.minX(), -1, r.minZ(), r.maxX() - 1, top, r.maxZ() - 1)) {
      BlockState s = level.getChunkAt(p).getBlockState(p);
      if (!s.isAir()) blocks.put(p.immutable(), s);
    }
    Set<BlockPos> held =
        Held.up(
            blocks,
            p -> p.getY() < 0 || p.getY() == top || p.getX() == r.minX() || p.getX() == r.maxX() - 1
                || p.getZ() == r.minZ() || p.getZ() == r.maxZ() - 1);
    blocks.forEach(
        (p, s) -> {
          if (p.getX() == r.minX() || p.getX() == r.maxX() - 1 || p.getZ() == r.minZ() || p.getZ() == r.maxZ() - 1) return;
          String what = null;
          if (Held.solid(s) && !held.contains(p)) what = "floating";
          else if (!s.canSurvive(level, p)) what = "unsupported";
          else if (Block.updateFromNeighbourShapes(s, level, p) != s) what = "unjoined";
          if (what != null)
            wrong
                .computeIfAbsent(what + " " + kind + " " + s.getBlock().getDescriptionId(), k -> new ArrayList<>())
                .add(
                    e.street().street().path() + " " + p.toShortString() + " on "
                        + name(blocks, p.below()) + " under " + name(blocks, p.above()) + " beside "
                        + Stream.of(p.north(), p.east(), p.south(), p.west())
                            .map(n -> name(blocks, n)).toList());
        });
  }

  /** The game itself refuses to change a city's blocks. */
  private static void put(ServerLevel level, BlockPos p, BlockState s) {
    level.getChunkAt(p).setBlockState(p, s, 0);
    level.getChunkSource().blockChanged(p);
  }

  /** A street of each width, new and old: its entrance from both sides, along it, and a door. */
  private static void roads(ClientGameTestContext game, TestSingleplayerContext world) {
    City city = world.getServer().computeOnServer(LookAround::city);
    Map<Integer, List<StreetPlan>> byWidth =
        StreetPlan.of(city).stream()
            .filter(p -> p.from() != null && length(p) > 40)
            .collect(Collectors.groupingBy(p -> p.street().width(), TreeMap::new,
                Collectors.toList()));
    Comparator<StreetPlan> byAge = Comparator.comparingDouble(p -> wear(city, p));
    byWidth.forEach(
        (width, plans) -> {
          StreetPlan fresh = Collections.min(plans, byAge);
          StreetPlan old = Collections.max(plans, byAge);
          CodeCityMod.LOG.info("LOOK {} wide: {} then {}", width, fresh.street(), old.street());
          road(game, world, fresh, width + "-new", -14, 0, 3, 0);
          road(game, world, fresh, width + "-new-out", 14, 180, 3, 0);
          road(game, world, fresh, width + "-new-up", -8, 0, 30, 55);
          road(game, world, old, width + "-old", -12, 0, 3, 5);
          road(game, world, old, width + "-old-along", 10, 0, 4, 20);
        });
    Map<String, Double> sizes =
        city.buildings().stream()
            .collect(Collectors.groupingBy(b -> RepoPath.above(b.path()),
                Collectors.averagingInt(b -> b.base().maxX() - b.base().minX())));
    byWidth.values().stream()
        .flatMap(List::stream)
        .max(Comparator.comparingDouble(p -> sizes.getOrDefault(p.street().path(), 0.0)))
        .ifPresent(
            p -> {
              CodeCityMod.LOG.info("LOOK the biggest buildings: {}", p.street());
              road(game, world, p, "big-in", -14, 0, 3, 0);
              road(game, world, p, "big-along", 14, 0, 3, 0);
              road(game, world, p, "big-up", -30, 0, 60, 50);
            });
  }

  /** What is on the screen from the moment someone arrives. */
  private static void arrive(ClientGameTestContext game) {
    // Every few ticks from the first sight of the city, for what is there late.
    game.waitFor(mc -> mc.level != null && CityWorlds.isCity(mc.level.dimension()), WAIT_TICKS);
    for (int n = 0; n < 8; n++) {
      game.takeScreenshot(TestScreenshotOptions.of("look-arrive-a" + n).withSize(1600, 1000));
      game.waitTicks(3);
    }
    game.waitFor(mc -> CityTitle.isShown(), WAIT_TICKS);
    for (int n = 0; n < 6; n++) {
      game.takeScreenshot(TestScreenshotOptions.of("look-arrive-" + n).withSize(1600, 1000));
      game.waitTicks(SharedConstants.TICKS_PER_SECOND * 3 / 2);
    }
  }

  private static void go(TestSingleplayerContext world, Vec3 to, float yaw, float pitch) {
    world.getServer().runOnServer(
        s -> player(s).teleportTo(player(s).level(), to.x, to.y, to.z, Set.of(), yaw, pitch, true));
  }

  /** On the way in, from under it, from down the main street and from the far side of the city. */
  private static void gem(ClientGameTestContext game, TestSingleplayerContext world) {
    BlockRect all = world.getServer().computeOnServer(LookAround::city).bounds();
    game.waitFor(mc -> CityTitle.isShown(), WAIT_TICKS);
    game.waitTicks(35);
    game.takeScreenshot(TestScreenshotOptions.of("look-gem-title").withSize(1600, 1000));
    game.waitTicks(100);
    shoot(game, "gem-arriving");
    for (String form : List.of("plain", "gem", "cube")) {
      game.runOnClient(mc -> gemForm(form));
      fly(game, world, 0.5, 28, 26, 180, -15);
      game.waitTicks(40);
      shoot(game, "gem-form-" + form);
    }
    game.runOnClient(mc -> gemForm("gem"));
    for (int up : new int[] {20, 50, 75}) {
      fly(game, world, 0.5, 2, -30, 0, -up);
      game.waitTicks(60);
      shoot(game, "gem-look-up-" + up);
    }
    // Right under it the name has to stay upright whichever way you turn.
    for (int turned : new int[] {0, 100, 200}) {
      fly(game, world, 0.5, 2, 2, turned, -84);
      game.waitTicks(60);
      shoot(game, "gem-under-" + turned);
    }
    fly(game, world, 0.5, 3, 40, 180, -15);
    shoot(game, "gem-behind");
    fly(game, world, 0.5, 5, -60, 0, -10);
    shoot(game, "gem-from-street");
    fly(game, world, 0.5, 60, -150, 0, 3);
    shoot(game, "gem-name");
    // The biggest folders are ahead from here, on the bar.
    fly(game, world, 0.5, 60, -20, 180, 10);
    shoot(game, "gem-folders");
    fly(game, world, all.maxX(), 90, all.minZ(), 0, 10);
    double away = Math.toDegrees(Math.atan2(all.maxX(), 14 - all.minZ()));
    fly(game, world, all.maxX(), 90, all.minZ(), (float) away, 5);
    shoot(game, "gem-from-afar");
  }

  /** What there is to read by a long-named door and on a street. */
  private static void text(ClientGameTestContext game, TestSingleplayerContext world) {
    game.waitFor(mc -> !IconRenderer.inCity().isEmpty(), WAIT_TICKS);
    // The window is too small for the game to pick this itself.
    game.runOnClient(mc -> mc.getWindow().setGuiScale(3));
    CityIcons.Icon file =
        game.computeOnClient(
            mc ->
                IconRenderer.inCity().stream()
                    .max(Comparator.comparingInt(i -> i.facts().name().length()))
                    .orElseThrow());
    CodeCityMod.LOG.info("LOOK text at {}", file.facts().path());
    double aside = file.doorX() - file.x();
    double ahead = file.doorZ() - file.z();
    boolean alongX = Math.abs(aside) > Math.abs(ahead);
    double outX = alongX ? Math.signum(aside) : 0;
    double outZ = alongX ? 0 : Math.signum(ahead);
    int yaw = (int) Math.round(Math.toDegrees(Math.atan2(outX, -outZ)));
    for (int back : new int[] {2, 6}) {
      double x = file.doorX() + back * outX;
      double z = file.doorZ() + back * outZ;
      fly(game, world, x, 1, z, yaw, -5);
      // The game's own messages cover the card at first.
      game.waitTicks(200);
      big(game, "text-door-" + back);
    }
    CityIcons.Street street =
        game.computeOnClient(
            mc ->
                IconRenderer.streets().stream()
                    .filter(s -> !s.path().equals(RepoPath.TOP))
                    .max(Comparator.comparingInt(s -> s.facts().inside()))
                    .orElseThrow());
    double x = street.x() - 18 * Math.sin(street.way());
    double z = street.z() - 18 * Math.cos(street.way());
    float along = (float) Math.toDegrees(-street.way());
    fly(game, world, x, 1, z, along + 180, 0);
    big(game, "text-street-now");
    game.waitTicks(100);
    big(game, "text-street-later");
    fly(game, world, x, 1, z, along + 180, 40);
    big(game, "text-street-down");
    fly(game, world, x, 1, z, along, 0);
    big(game, "text-street-out");
    List<CityIcons.Icon> worn =
        game.computeOnClient(
            mc ->
                IconRenderer.inCity().stream()
                    .filter(i -> i.base().maxX() - i.base().minX() < 14)
                    .filter(i -> i.facts().work().edited() != null)
                    .sorted(Comparator.comparingLong(i -> i.facts().work().edited()))
                    .limit(4)
                    .toList());
    for (int i = 0; i < worn.size(); i++) {
      CityIcons.Icon at = worn.get(i);
      double wayX = at.doorX() - at.x();
      double wayZ = at.doorZ() - at.z();
      boolean across = Math.abs(wayX) > Math.abs(wayZ);
      double goX = across ? Math.signum(wayX) : 0;
      double goZ = across ? 0 : Math.signum(wayZ);
      int back = (int) Math.round(Math.toDegrees(Math.atan2(goX, -goZ)));
      CodeCityMod.LOG.info("LOOK worn {} at {}", i, at.facts().path());
      fly(game, world, at.doorX() + 5 * goX, 1, at.doorZ() + 5 * goZ, back, -15);
      big(game, "text-worn-" + i);
    }
    CityIcons.Street small =
        game.computeOnClient(
            mc ->
                IconRenderer.streets().stream()
                    .filter(s -> s.out().contains("/"))
                    .min(Comparator.comparingDouble(CityIcons.Street::width))
                    .orElseThrow());
    float outside = (float) Math.toDegrees(-small.way());
    for (int near : new int[] {5, 10}) {
      double nearX = near * Math.sin(small.way());
      double nearZ = near * Math.cos(small.way());
      int up = near == 5 ? -40 : -20;
      fly(game, world, small.x() - nearX, 1, small.z() - nearZ, outside, up);
      big(game, "text-gate-out-" + near);
      fly(game, world, small.x() + nearX, 1, small.z() + nearZ, outside + 180, up);
      big(game, "text-gate-in-" + near);
    }
  }

  /** As sharp and as big as on a real screen, since this is about reading. */
  private static void big(ClientGameTestContext game, String name) {
    game.waitTicks(20);
    game.takeScreenshot(TestScreenshotOptions.of("look-" + name).withSize(3600, 2110));
  }

  /** A street of each width from outside, from inside and from the side, and where it starts. */
  private static void names(ClientGameTestContext game, TestSingleplayerContext world) {
    game.waitFor(mc -> !IconRenderer.streets().isEmpty(), WAIT_TICKS);
    List<CityIcons.Street> all = game.computeOnClient(mc -> IconRenderer.streets());
    Map<Float, CityIcons.Street> wide = new TreeMap<>();
    all.stream()
        .filter(s -> !s.path().equals(RepoPath.TOP))
        .forEach(s -> wide.putIfAbsent(s.width(), s));
    for (CityIcons.Street s : wide.values()) {
      double back = 8 + s.width();
      for (int turn : new int[] {0, 50, 180}) {
        double from = s.way() + Math.toRadians(turn);
        fly(
            game, world, s.x() + back * Math.sin(from), s.ground() + 1,
            s.z() + back * Math.cos(from), (float) Math.toDegrees(Math.PI - from), -10);
        shoot(game, "names-%02d-%03d".formatted((int) s.width(), turn));
      }
      fly(
          game, world, s.x() + 5 * Math.sin(s.way()), s.ground() + 7,
          s.z() + 5 * Math.cos(s.way()), (float) Math.toDegrees(Math.PI - s.way()), 65);
      shoot(game, "names-%02d-meets".formatted((int) s.width()));
      double in = Math.min(length(s) / 2, 24);
      double x = s.x() - in * Math.sin(s.way());
      double z = s.z() - in * Math.cos(s.way());
      float out = (float) Math.toDegrees(-s.way());
      fly(game, world, x, s.ground(), z, out, 15);
      shoot(game, "names-%02d-ground".formatted((int) s.width()));
      fly(game, world, x, s.ground() + 45, z, out + 30, 55);
      shoot(game, "names-%02d-sky".formatted((int) s.width()));
    }
  }

  private static double length(CityIcons.Street s) {
    BlockRect r = s.road();
    return Math.max(r.maxX() - r.minX(), r.maxZ() - r.minZ());
  }

  /** To where someone standing on the land would look from. */
  private static void stroll(
      ClientGameTestContext game, TestSingleplayerContext world, int x, int z, float yaw) {
    int y =
        world.getServer().computeOnServer(
            s -> {
              player(s).level().getChunk(x >> 4, z >> 4);
              return player(s).level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            });
    fly(game, world, x, y + 2, z, yaw, 14);
  }

  /** The island from its side and from below: its edge, its middle and its lowest. */
  private static void under(
      ClientGameTestContext game, TestSingleplayerContext world, String name) {
    game.runOnClient(mc -> mc.options.renderDistance().set(24));
    CityRenderer ground = ground(world);
    BlockRect all = ground.land();
    Map<Long, BlockPos> lowest = new HashMap<>();
    long[] many = {0};
    for (int cx = (all.minX() >> 4) - 1; cx <= (all.maxX() >> 4) + 1; cx++)
      for (int cz = (all.minZ() >> 4) - 1; cz <= (all.maxZ() >> 4) + 1; cz++)
        ground.renderChunk(
            cx, cz,
            (x, y, z, block) -> {
              if (y >= 0) return;
              BlockPos at = new BlockPos(x, y, z);
              if (block.contains("light[") || block.contains("water")
                  || block.contains("structure_void")) return;
              many[0]++;
              long spot = new BlockPos(x, 0, z).asLong();
              if (x % 8 == 0 && z % 8 == 0)
                lowest.merge(spot, at, (a, b) -> a.getY() < b.getY() ? a : b);
            });
    int deep = lowest.values().stream().mapToInt(BlockPos::getY).min().orElseThrow();
    double mean = lowest.values().stream().mapToInt(BlockPos::getY).average().orElseThrow();
    CodeCityMod.LOG.info(
        "LOOK {} is {}, {} deep, {} on average, {} blocks",
        name, all, deep, mean, many[0]);
    Vec3 middle =
        new Vec3((all.minX() + all.maxX()) / 2.0, 0, (all.minZ() + all.maxZ()) / 2.0);
    double far = (all.maxX() - all.minX()) / 2.0;
    from(
        game, world, name + "-side", middle.add(far - 20, deep * 0.25, 0),
        new Vec3(210, -50, 90));
    for (double part : List.of(0.15, 0.4, 0.65, 1.0)) {
      BlockPos at =
          lowest.values().stream()
              .filter(p -> p.getX() > middle.x && Math.abs(p.getZ() - middle.z) < far * 0.6)
              .min(Comparator.comparingDouble(p -> Math.abs(p.getY() - part * deep)))
              .orElseThrow();
      Vec3 out = new Vec3(at.getX() - middle.x, 0, at.getZ() - middle.z).normalize();
      String called = name + "-at-" + (int) (100 * part);
      from(game, world, called, Vec3.atCenterOf(at), out.scale(75).add(0, -45, 0));
      from(game, world, called + "-near", Vec3.atCenterOf(at), out.scale(24).add(0, -22, 0));
    }
  }

  /** Where there is the most of one kind of ground, or null if there is none. */
  private static BlockPos inside(List<BlockPos> ground) {
    Map<Long, Integer> much = new HashMap<>();
    for (BlockPos p : ground) much.merge(square(p), 1, Integer::sum);
    return ground.stream().max(Comparator.comparingInt(p -> much.get(square(p)))).orElse(null);
  }

  private static long square(BlockPos p) {
    return ((long) Math.floorDiv(p.getX(), 24) << 32) | (Math.floorDiv(p.getZ(), 24) & 0xffffffffL);
  }

  /** Where a waterfall ends, from close by to almost as far as anything shows. */
  private static void mist(ClientGameTestContext game, TestSingleplayerContext world) {
    game.runOnClient(mc -> mc.options.renderDistance().set(16));
    CityRenderer ground = ground(world);
    BlockRect all = ground.land();
    List<BlockPos> ends = new ArrayList<>();
    for (int cx = (all.minX() >> 4) - 1; cx <= (all.maxX() >> 4) + 1; cx++)
      for (int cz = (all.minZ() >> 4) - 1; cz <= (all.maxZ() >> 4) + 1; cz++)
        ground.renderChunk(
            cx, cz,
            (x, y, z, block) -> {
              if (block.equals("minecraft:structure_void")) ends.add(new BlockPos(x, y, z));
            });
    CodeCityMod.LOG.info("LOOK {} ends of waterfalls", ends.size());
    Vec3 at = Vec3.atCenterOf(ends.getFirst());
    Vec3 out =
        new Vec3(
                at.x - (all.minX() + all.maxX()) / 2.0, 0, at.z - (all.minZ() + all.maxZ()) / 2.0)
            .normalize();
    double sight = game.computeOnClient(mc -> Nearest.sight());
    for (double share : new double[] {0.1, 0.5, 0.85, 0.97})
      from(game, world, "mist-" + Math.round(100 * share), at, out.scale(share * sight));
  }

  /** The land around what stands on it, from the air, from the ground, at its water and below. */
  private static void land(
      ClientGameTestContext game, TestSingleplayerContext world, String name) {
    game.runOnClient(mc -> mc.options.renderDistance().set(24));
    CityRenderer ground = ground(world);
    BlockRect all = ground.land();
    List<BlockPos> falls = new ArrayList<>();
    List<BlockPos> still = new ArrayList<>();
    Map<String, Integer> tops = new TreeMap<>();
    Map<String, List<BlockPos>> grounds = new TreeMap<>();
    Set<String> kinds =
        Set.of(
            "minecraft:warped_nylium", "minecraft:mud", "minecraft:mycelium", "minecraft:podzol",
            "minecraft:rooted_dirt", "minecraft:moss_block", "minecraft:grass_block");
    int[] low = {0};
    for (int cx = (all.minX() >> 4) - 1; cx <= (all.maxX() >> 4) + 1; cx++)
      for (int cz = (all.minZ() >> 4) - 1; cz <= (all.maxZ() >> 4) + 1; cz++)
        ground.renderChunk(
            cx, cz,
            (x, y, z, block) -> {
              BlockPos at = new BlockPos(x, y, z);
              low[0] = Math.min(low[0], y);
              if (block.equals("minecraft:water[level=1]")) falls.add(at);
              if (block.equals("minecraft:water")) still.add(at);
              if (y > -12) tops.merge(block, 1, Integer::sum);
              if (y > -12 && kinds.contains(block))
                grounds.computeIfAbsent(block, k -> new ArrayList<>()).add(at);
            });
    CodeCityMod.LOG.info(
        "LOOK {} is {} and {} deep, with {} columns of waterfall and {} blocks of water: {}",
        name, all, low[0], falls.size(), still.size(), tops);
    double x = (all.minX() + all.maxX()) / 2.0;
    double z = (all.minZ() + all.maxZ()) / 2.0;
    double far = (all.maxX() - all.minX()) / 2.0;
    double seen = Math.min(far * 1.3, 330);
    from(game, world, name + "-over", new Vec3(x, 0, z), new Vec3(1, Math.min(200, seen * 2), 1));
    for (int i = 0; i < 2; i++) {
      double side = i == 0 ? 1 : -1;
      from(
          game, world, name + "-air-" + i, new Vec3(x + side * far * 0.7, 0, z + far * 0.3),
          new Vec3(-side * Math.min(seen, 90), Math.min(seen, 130), 40));
    }
    grounds.forEach(
        (block, there) -> {
          BlockPos at = inside(there);
          CodeCityMod.LOG.info("LOOK {} has {} blocks, most at {}", block, there.size(), at);
          String called = name + "-on-" + block.substring(block.indexOf(':') + 1);
          from(game, world, called, Vec3.atCenterOf(at), new Vec3(-9, 5, 11));
          from(game, world, called + "-above", Vec3.atCenterOf(at), new Vec3(-26, 28, 30));
        });
    for (int i = 0; i < Math.min(3, falls.size()); i++) {
      Vec3 at = Vec3.atCenterOf(falls.get(i * falls.size() / 3));
      Vec3 out = new Vec3(at.x - x, 0, at.z - z).normalize();
      from(game, world, name + "-fall-" + i, at.add(0, -8, 0), out.scale(26).add(8, 12, 0));
      from(game, world, name + "-lip-" + i, at, out.scale(-14).add(0, 7, 0));
      from(game, world, name + "-over-fall-" + i, at, out.scale(-60).add(0, 110, 0));
    }
    for (int i = 0; i < Math.min(4, still.size()); i++) {
      Vec3 at = Vec3.atCenterOf(still.get((2 * i + 1) * still.size() / 8));
      from(game, world, name + "-water-" + i, at, new Vec3(9, 7, 9));
    }
    List<BlockRect> ponds = new ArrayList<>();
    for (BlockPos p : still)
      if (ground.pond(p.getX(), p.getZ()) == 0
          && ponds.stream().allMatch(r -> r.distance(p.getX(), p.getZ()) > 200))
        ponds.add(new BlockRect(p.getX(), p.getZ(), p.getX() + 1, p.getZ() + 1));
    for (int i = 0; i < ponds.size(); i++) {
      BlockRect first = ponds.get(i);
      List<BlockPos> in =
          still.stream().filter(p -> first.distance(p.getX(), p.getZ()) <= 140
              && ground.pond(p.getX(), p.getZ()) == 0).toList();
      Vec3 at =
          new Vec3(
              in.stream().mapToInt(BlockPos::getX).average().orElseThrow(),
              in.stream().mapToInt(BlockPos::getY).max().orElseThrow(),
              in.stream().mapToInt(BlockPos::getZ).average().orElseThrow());
      double wide =
          in.stream().mapToInt(BlockPos::getX).max().orElseThrow()
              - in.stream().mapToInt(BlockPos::getX).min().orElseThrow();
      CodeCityMod.LOG.info("LOOK pond {} is {} blocks wide", i, wide);
      from(game, world, name + "-pond-" + i, at, new Vec3(wide * 0.75, wide * 0.5, 4));
      from(
          game, world, name + "-pond-" + i + "-shore", at.add(wide * 0.45, 0, 0),
          new Vec3(-7, 5, 9));
      from(game, world, name + "-pond-" + i + "-top", at, new Vec3(1, Math.max(30, wide), 1));
    }
    benches(game, world, name, ground);
  }

  private static CityRenderer ground(TestSingleplayerContext world) {
    return world.getServer().computeOnServer(
        s ->
            ((CityChunkGenerator) player(s).level().getChunkSource().getGenerator())
                .drawing()
                .orElseThrow()
                .ground());
  }

  /** Each bench from the front, and over its back at what it looks at. */
  private static void benches(
      ClientGameTestContext game, TestSingleplayerContext world, String name, CityRenderer ground) {
    List<Benches.Bench> benches = ground.benches();
    CodeCityMod.LOG.info("LOOK {} has {} benches: {}", name, benches.size(), benches);
    Map<Benches.View, Integer> seen = new TreeMap<>();
    for (Benches.Bench b : benches) {
      int n = seen.merge(b.view(), 1, Integer::sum);
      if (n > 3) continue;
      String i = b.view().name().toLowerCase(Locale.ROOT) + "-" + n;
      Vec3 seat = new Vec3(b.x() + 0.5, b.y() + 1, b.z() + 0.5);
      Vec3 ahead = Vec3.atLowerCornerOf(Direction.byName(b.facing().name().toLowerCase(Locale.ROOT)).getUnitVec3i());
      Vec3 beside = new Vec3(ahead.z, 0, ahead.x);
      from(game, world, name + "-bench-" + i, seat, ahead.scale(5).add(beside.scale(3)).add(0, 2, 0));
      from(game, world, name + "-bench-view-" + i, seat.add(ahead.scale(4)), ahead.scale(-10).add(0, 4, 0));
    }
  }

  /** A picture of one spot from another, which is this far from it. */
  private static void from(
      ClientGameTestContext game, TestSingleplayerContext world, String name, Vec3 at, Vec3 away) {
    double flat = away.horizontalDistance();
    float yaw = (float) Math.toDegrees(Math.atan2(away.x, -away.z));
    float pitch = (float) Math.toDegrees(Math.atan2(away.y, flat));
    fly(game, world, at.x + away.x, at.y + away.y, at.z + away.z, yaw, pitch);
    // New land takes a while to come, and looks done before any of it does.
    game.waitTicks(160);
    shoot(game, name);
  }

  private static final double HOURS = 24;
  private static final double SUNRISE = 6;
  private static final double MIDNIGHT = 0;
  /** Around the middle of the afternoon. */
  private static final int OWN_CLOCK = 8_000;

  private static void hour(ClientGameTestContext game, double hour, double rain) {
    var shown = Optional.of(new CityDay.Shown((hour - SUNRISE) / HOURS, rain));
    game.runOnClient(mc -> CityDay.show(() -> shown));
  }

  /** The same views through a whole day, then in rain, then by the world's own clock. */
  private static void days(ClientGameTestContext game, TestSingleplayerContext world) {
    game.runOnClient(mc -> mc.options.renderDistance().set(20));
    game.waitFor(
        mc -> IconRenderer.streets().stream().anyMatch(CityIcons.Street::isMain), WAIT_TICKS);
    CityIcons.Street main =
        game.computeOnClient(
            mc -> IconRenderer.streets().stream()
                .filter(CityIcons.Street::isMain).findFirst().orElseThrow());
    double inX = -Math.sin(main.way());
    double inZ = -Math.cos(main.way());
    float in = (float) Math.toDegrees(Math.atan2(-inX, inZ));
    double x = main.x() - 45 * inX + 14 * inZ;
    double y = main.ground() + 48;
    double z = main.z() - 45 * inZ - 14 * inX;
    fly(game, world, x, y, z, in, 12);
    game.waitTicks(200);
    for (String way : List.of("city", "west", "east")) {
      if (!way.equals("city")) fly(game, world, x, y, z, way.equals("east") ? -90 : 90, -18);
      for (double hour : new double[] {0, 5.2, 6.5, 8.5, 12, 17.5, 18.8}) {
        hour(game, hour, 0);
        game.waitTicks(20);
        shoot(game, "day-" + way + "-" + Math.round(hour * 10));
      }
    }
    fly(game, world, x, y, z, in, 12);
    world.getServer().runCommand("weather rain");
    game.waitTicks(140);
    for (double hour : new double[] {0, 12}) {
      hour(game, hour, 1);
      game.waitTicks(20);
      shoot(game, "day-rain-" + Math.round(hour * 10));
    }
    world.getServer().runCommand("weather clear");
    game.runOnClient(mc -> CityDay.show(Optional::empty));
    world.getServer().runOnServer(
        s -> {
          var clocks = s.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK);
          s.clockManager().setTotalTicks(clocks.getOrThrow(CityWorlds.CLOCK), OWN_CLOCK);
        });
    game.waitTicks(140);
    shoot(game, "day-own-clock");
  }

  /** Everything that is flat and lies over something else, mostly to see it under a shader pack. */
  private static void labels(ClientGameTestContext game, TestSingleplayerContext world) {
    game.waitFor(mc -> IconRenderer.streets().size() > 1, WAIT_TICKS);
    List<CityIcons.Street> all = game.computeOnClient(mc -> List.copyOf(IconRenderer.streets()));
    CityIcons.Street main = all.stream().filter(CityIcons.Street::isMain).findFirst().orElseThrow();
    double outX = Math.sin(main.way());
    double outZ = Math.cos(main.way());
    float in = (float) Math.toDegrees(Math.atan2(outX, -outZ));
    holdMap(game);
    game.waitTicks(60);
    for (double hour : new double[] {0, 12}) {
      hour(game, hour, 0);
      // How far in, how high, and how far down someone looks.
      double[][] views = {{-22, 4, -12.7}, {12, 2, -4.3}, {60, 2, -3.7}, {140, 2, 2.9}, {60, 45, 20.3}, {83, 46, 24.1}};
      for (int i = 0; i < views.length; i++) {
        double[] v = views[i];
        // Never straight on: a label seen flat hides whether its layers are apart.
        float way = in + (i == 5 ? 17 : 7.3f);
        world.getServer().runOnServer(
            at -> {
              ServerPlayer p = player(at);
              p.setGameMode(GameType.CREATIVE);
              p.getAbilities().flying = true;
              p.onUpdateAbilities();
              p.teleportTo(
                  p.level(), main.x() - v[0] * outX, main.ground() + v[1],
                  main.z() - v[0] * outZ, Set.of(), way, (float) v[2], true);
            });
        game.waitTicks(50);
        game.takeScreenshot("look-labels-" + Math.round(hour) + "-" + i);
      }
    }
  }

  /** The long streets of every era, each known by its light. */
  private static Map<String, List<StreetPlan>> eras(ClientGameTestContext game, City city) {
    List<CityIcons.Street> shown = game.computeOnClient(mc -> List.copyOf(IconRenderer.streets()));
    Map<String, List<StreetPlan>> eras = new TreeMap<>();
    for (StreetPlan p : StreetPlan.of(city))
      if (p.from() != null && length(p) > 60)
        shown.stream()
            .filter(s -> s.path().equals(p.street().path()))
            .forEach(s -> eras.computeIfAbsent(s.air().light(), k -> new ArrayList<>()).add(p));
    return eras;
  }

  /** The closed end of a narrow and a wide street, and a small building, in every era. */
  private static void ends(ClientGameTestContext game, TestSingleplayerContext world) {
    City city = world.getServer().computeOnServer(LookAround::city);
    game.waitFor(mc -> !IconRenderer.streets().isEmpty(), WAIT_TICKS);
    List<List<StreetPlan>> eras = List.copyOf(eras(game, city).values());
    for (int n = 0; n < eras.size(); n++) {
      List<StreetPlan> all = new ArrayList<>(eras.get(n));
      all.sort(Comparator.comparingInt(p -> new Turned(p.road(), p.entrance()).wide()));
      StreetPlan narrow = all.getFirst();
      StreetPlan wide = all.getLast();
      road(game, world, narrow, "ends-" + n + "-narrow", length(narrow) - 14, 0, 3, 5);
      road(game, world, wide, "ends-" + n + "-wide", length(wide) - 22, 0, 4, 5);
      road(game, world, narrow, "ends-" + n + "-narrow-start", -9, 0, 5, 12);
      road(game, world, wide, "ends-" + n + "-wide-start", -16, 0, 9, 12);
      String in = narrow.street().path() + "/";
      Optional<CityBuilding> small =
          city.buildings().stream()
              .filter(b -> !city.file(b).isEmpty() && b.path().startsWith(in))
              .min(Comparator.comparingInt(CityBuilding::height));
      if (small.isEmpty()) continue;
      stand(game, world, small.get());
      shoot(game, "ends-" + n + "-small");
    }
  }

  /** The light on arrival, each era's own light, bats, friends on the map, and the sky changing. */
  private static void extras(ClientGameTestContext game, TestSingleplayerContext world) {
    game.waitFor(mc -> ArrivalShimmer.isShown());
    game.waitTicks(8);
    game.takeScreenshot(TestScreenshotOptions.of("look-extras-arrival").withSize(1600, 1000));
    City city = world.getServer().computeOnServer(LookAround::city);
    eras(game, city).forEach(
        (light, all) -> {
          StreetPlan p = all.getFirst();
          road(game, world, p, "extras-light", 6, 0, 3, 5);
          game.waitTicks(150);
          road(game, world, p, "extras-light-" + light.replace("#", ""), 6, 0, 3, 5);
        });
    CityBuilding old =
        city.buildings().stream()
            .filter(b -> !city.file(b).isEmpty())
            .max(Comparator.comparingDouble(b -> city.file(b).work().wear()))
            .orElseThrow();
    fly(game, world, old.base().maxX() + 18, old.height() + 6, old.base().maxZ() + 18, 135, 10);
    game.waitTicks(120);
    List<String> bats =
        world.getServer().computeOnServer(
            s ->
                CodeCityMod.services(s).bats().homes(player(s).level()).stream()
                    .map(b -> b.path() + " " + Math.round(100 * city.file(b).work().wear()))
                    .toList());
    CodeCityMod.LOG.info(
        "LOOK {} is {}, bats at {}", old.path(), city.file(old).work().wear(), bats);
    picture(game, "extras-bats-all");
    // Up close, since they are small and never still, and from the side away from their building.
    Vec3 home =
        new Vec3(
            (old.base().minX() + old.base().maxX()) / 2.0, 0,
            (old.base().minZ() + old.base().maxZ()) / 2.0);
    for (int i = 0; i < 8; i++) {
      Optional<Vec3> bat =
          game.computeOnClient(
              mc ->
                  mc.level
                      .getEntitiesOfClass(Bat.class, mc.player.getBoundingBox().inflate(64))
                      .stream()
                      .map(Bat::position)
                      .min(Comparator.comparingDouble(p -> p.multiply(1, 0, 1).distanceTo(home))));
      if (bat.isEmpty()) break;
      Vec3 p = bat.get();
      Vec3 out = p.multiply(1, 0, 1).subtract(home).normalize().scale(2.2);
      float yaw = (float) Math.toDegrees(Math.atan2(out.x, -out.z));
      fly(game, world, p.x + out.x, p.y - 1.4, p.z + out.z, yaw, 0);
      picture(game, "extras-bats-" + i);
      game.waitTicks(20);
    }
    Vec3 at = game.computeOnClient(mc -> mc.player.position());
    game.runOnClient(
        mc ->
            Friends.heard(
                List.of(
                    new FriendsSent.Friend(
                        mc.player.getUUID(), "Alex", (float) at.x - 30, (float) at.z - 12),
                    new FriendsSent.Friend(
                        UUID.randomUUID(), "Sam", (float) at.x + 400, (float) at.z))));
    world.getServer()
        .runOnServer(
            s -> {
              CityMaps.lend(player(s), CityMaps.id(player(s).level().dimension()), "city");
              player(s).setGameMode(GameType.CREATIVE);
            });
    holdMap(game);
    world.getServer()
        .runOnServer(
            s -> player(s).teleportTo(player(s).level(), at.x, 1, at.z, Set.of(), -45, 60, true));
    game.waitTicks(20);
    shoot(game, "extras-friends");
    WorldSettings s = WorldSettings.shipped();
    s.set(new WorldSettings.Field("SKY_CHANGE", "MINUTES"), 1);
    s.use();
    fly(game, world, at.x, 60, at.z, 180, -25);
    for (int n = 0; n < 4; n++) {
      game.takeScreenshot(TestScreenshotOptions.of("look-extras-sky-" + n).withSize(1600, 1000));
      game.waitTicks(300);
    }
    WorldSettings.shipped().use();
  }

  private static void gemForm(String form) {
    WorldSettings s = WorldSettings.shipped();
    s.choose(new WorldSettings.Field("START_GEM", "FORM"), form);
    s.use();
  }

  private static String ending(CityIcons.Icon i) {
    String path = i.facts().path().toLowerCase(Locale.ROOT);
    return path.substring(path.lastIndexOf('.') + 1);
  }

  /** Two buildings with a picture for every ending of a file that has one. */
  private static void pictures(ClientGameTestContext game, TestSingleplayerContext world) {
    game.waitFor(mc -> !IconRenderer.inCity().isEmpty(), WAIT_TICKS);
    Map<String, List<CityIcons.Icon>> all =
        game.computeOnClient(
            mc ->
                IconRenderer.inCity().stream()
                    .filter(i -> SettingsLoader.pictures().shows(i.facts().kind()))
                    .filter(i -> i.facts().created() != null)
                    .sorted(Comparator.comparing(i -> i.facts().created()))
                    .collect(Collectors.groupingBy(LookAround::ending, TreeMap::new, Collectors.toList())));
    for (var each : all.entrySet()) {
      String kind = each.getKey();
      List<CityIcons.Icon> some = each.getValue();
      int shots = Math.min(2, some.size());
      for (int n = 0; n < shots; n++) {
        CityIcons.Icon i = some.get(n * (some.size() - 1) / Math.max(1, shots - 1));
        fly(game, world, i.doorX(), i.y() + 6, i.doorZ(), 0, 40);
        for (int t = 0; t < 40 && game.computeOnClient(mc -> PictureRenderer.of(i).isEmpty()); t++)
          game.waitTicks(10);
        if (game.computeOnClient(mc -> PictureRenderer.of(i).isEmpty())) {
          CodeCityMod.LOG.info("LOOK {} {} has none", kind, i.facts().path());
          continue;
        }
        Hung on =
            game.computeOnClient(
                mc ->
                    PictureRenderer.of(i).stream()
                        .max(Comparator.comparingDouble(h -> towards(h, i)))
                        .orElseThrow());
        Vec3 middle = Vec3.atCenterOf(on.block(on.wide() / 2, on.high() / 2));
        Vec3 from = middle.add(on.out().getUnitVec3().scale(0.6 * on.wide() + 6));
        fly(game, world, from.x, from.y - 2, from.z, (int) on.out().getOpposite().toYRot(), 0);
        game.waitTicks(WAIT_TICKS / 40);
        CodeCityMod.LOG.info(
            "LOOK {} {}: {}, {} hang nearby", kind, i.facts().path(), Says.contents(i.facts()),
            game.computeOnClient(mc -> PictureRenderer.shown()));
        shoot(game, "picture-" + kind + n);
      }
    }
  }

  /** Each style's plot for an empty file, new and old, then what a failed building becomes. */
  private static void empty(ClientGameTestContext game, TestSingleplayerContext world) {
    // The city is always dark, and this shows what the blocks look like.
    world.getServer().runCommand("effect give @a night_vision infinite 0 true");
    int plot = 30;
    int styles = world.getServer().computeOnServer(s -> packs(s).styles().size());
    for (int style = 0; style <= styles; style++) {
      int row = style;
      world.getServer().runOnServer(s -> lots(s, row, row == styles, plot));
      look(
          game, world, new Vec3(plot + GAP / 2.0, HIGH + 13, plot + 9),
          new Vec3(plot + GAP / 2.0, HIGH, plot / 2.0));
      shoot(game, "empty-" + style);
      look(
          game, world, new Vec3(plot + GAP / 2.0, HIGH + 4.5, plot + 3),
          new Vec3(plot + GAP / 2.0 - 5, HIGH, plot / 2.0 + 3));
      shoot(game, "empty-" + style + "-near");
    }
  }

  private static void lots(MinecraftServer server, int style, boolean failed, int plot) {
    ServerLevel level = player(server).level();
    Map<BlockPos, BlockState> all = new HashMap<>();
    for (int i = 0; i < 2; i++) {
      BlockPos corner = new BlockPos(i * (plot + GAP), HIGH + 1, 0);
      if (failed) {
        BlockRect base = new BlockRect(0, 0, plot, plot);
        CityBuilding b = new CityBuilding("failed", base, 8 + 8 * i, Facing.SOUTH);
        FileFacts file =
            new FileFacts(
                b.path(), Kind.TEXT, "document", i == 0 ? "red" : "blue", null, null, null, null,
                null, new Work(null, 0, HALFWAY, 0, 0, null, null));
        Facts none = Facts.none("failed");
        Facts facts =
            new Facts(
                none.repo(), 0, none.styles(), Map.of(b.path(), file), none.folders(),
                none.commits(), none.people(), none.landmarks(), none.amounts());
        City city =
            new City(
                repo("a/b"), facts, List.of(b), List.of(), new BlockRect(0, 0, 0, 0), base,
                List.of());
        CityRenderer r = new CityRenderer(
                city, 0, SettingsLoader.plains(), Plains.Shape.FLAT, SettingsLoader.trees(), x -> true);
        for (int cx = 0; cx <= plot >> 4; cx++)
          for (int cz = 0; cz <= plot >> 4; cz++)
            r.renderChunk(
                cx, cz,
                (x, y, z, block) -> {
                  if (y > 0 && base.contains(x, z))
                    all.put(corner.offset(x, y - 1, z), NamedBlocks.state(block));
                });
        continue;
      }
      BuildingPack pack = packs(server).styles().get(style).getFirst();
      Ground ground = new Ground(plot, plot, i, i);
      Builder builder = new Builder(server.registryAccess().lookupOrThrow(Registries.BLOCK));
      for (Use use : List.of(Use.EMPTY))
        pack.lay(pack.piece(use, ground).orElseThrow(), ground, pack.palette(ground.seed(), HALFWAY), builder)
            .blocks()
            .forEach((p, s) -> all.put(p.offset(corner), s));
    }
    show(
        level, all, new BlockPos(-12, HIGH, -30),
        new BlockPos(2 * plot + 24, HIGH + 24, plot + 30));
  }

  /** Clears a lawn, and puts these on it the way the game joins them up. */
  private static void show(
      ServerLevel level, Map<BlockPos, BlockState> all, BlockPos low, BlockPos high) {
    for (BlockPos p : BlockPos.betweenClosed(low, high))
      put(level, p, (p.getY() == HIGH ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState());
    all.forEach((p, s) -> put(level, p, s));
    for (BlockPos p : all.keySet())
      put(level, p, Block.updateFromNeighbourShapes(level.getBlockState(p), level, p));
  }

  private static void look(
      ClientGameTestContext game, TestSingleplayerContext world, Vec3 from, Vec3 to) {
    Vec3 way = to.subtract(from);
    double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
    double down = Math.toDegrees(Math.atan2(-way.y, Math.hypot(way.x, way.z)));
    fly(game, world, from.x, from.y, from.z, (float) yaw, (float) down);
  }

  /** How much it faces the way the building's front does, where there is room to look at it. */
  private static double towards(Hung h, CityIcons.Icon i) {
    BlockRect r = i.base();
    return h.out().getStepX() * (i.doorX() - (r.minX() + r.maxX()) / 2.0)
        + h.out().getStepZ() * (i.doorZ() - (r.minZ() + r.maxZ()) / 2.0);
  }

  /** The newest and the oldest street of every style, once each has come alive. */
  private static void life(ClientGameTestContext game, TestSingleplayerContext world) {
    City city = world.getServer().computeOnServer(LookAround::city);
    List<StreetPlan> plans =
        StreetPlan.of(city).stream()
            .filter(p -> p.from() != null && length(p) > 60)
            .sorted(Comparator.comparingDouble(p -> wear(city, p)))
            .toList();
    game.waitFor(mc -> !IconRenderer.streets().isEmpty());
    List<CityIcons.Street> shown = game.computeOnClient(mc -> List.copyOf(IconRenderer.streets()));
    Map<Air, List<StreetPlan>> styles = new LinkedHashMap<>();
    for (StreetPlan p : plans)
      shown.stream()
          .filter(s -> s.path().equals(p.street().path()))
          .forEach(s -> styles.computeIfAbsent(s.air(), a -> new ArrayList<>()).add(p));
    game.waitTicks(300);
    CodeCityMod.LOG.info(
        "LOOK where people arrive: fog {}, hum {}, music {}, {} kinds of specks",
        game.computeOnClient(mc -> CityLife.fog()),
        game.computeOnClient(mc -> StreetSounds.humming()),
        game.computeOnClient(mc -> CityLife.music(mc.gameRenderer.mainCamera().position())),
        game.computeOnClient(
            mc -> CityLife.particles(mc.gameRenderer.mainCamera().position()).size()));
    List<StreetPlan> tour = new ArrayList<>();
    for (List<StreetPlan> alike : styles.values()) {
      tour.add(alike.getFirst());
      tour.add(alike.getLast());
    }
    for (int n = 0; n < tour.size(); n++) {
      StreetPlan p = tour.get(n);
      String name = "life-" + n;
      CodeCityMod.LOG.info(
          "LOOK {}: {}, {} old", name, p.street().path(), Math.round(100 * wear(city, p)));
      road(game, world, p, name + "-arriving", 6, 0, 3, 5);
      game.waitTicks(300);
      CodeCityMod.LOG.info(
          "LOOK fog {}, hum {}, {} creaks", game.computeOnClient(mc -> CityLife.fog()),
          game.computeOnClient(mc -> StreetSounds.humming()),
          game.computeOnClient(mc -> StreetSounds.creaks()));
      road(game, world, p, name, 6, 0, 3, 5);
      int before = game.computeOnClient(mc -> CityTouch.answered());
      int arches = game.computeOnClient(mc -> ArchSounds.heard());
      Turned road = new Turned(p.road(), p.entrance());
      for (int in = -4; in < road.deep(); in += 2) {
        Vec3 at = road.place(road.wide() / 2.0, 1, road.deep() - in);
        fly(game, world, at.x, at.y, at.z, 0, 0);
      }
      CodeCityMod.LOG.info(
          "LOOK {} blocks answered along it",
          game.computeOnClient(mc -> CityTouch.answered()) - before);
      CodeCityMod.LOG.info(
          "LOOK its arch sounded {} times",
          game.computeOnClient(mc -> ArchSounds.heard()) - arches);
    }
  }

  private static int length(StreetPlan p) {
    return new Turned(p.road(), p.entrance()).deep();
  }

  /**
   * @param in how far past the entrance to stand, or before it
   * @param turn 0 to look in, or 180 to look out
   */
  private static void road(
      ClientGameTestContext game, TestSingleplayerContext world, StreetPlan p, String name, int in,
      int turn, int up, int down) {
    Turned road = new Turned(p.road(), p.entrance());
    Vec3 at = road.place(road.wide() / 2.0, up, road.deep() - in);
    int yaw =
        switch (p.entrance()) {
          case SOUTH -> 180;
          case WEST -> -90;
          case NORTH -> 0;
          case EAST -> 90;
        };
    fly(game, world, at.x, at.y, at.z, yaw + turn, down);
    shoot(game, "road-" + name);
  }

  /** Both views of the map, held up at the biggest crossing. */
  private static void maps(ClientGameTestContext game, TestSingleplayerContext world) {
    // A visit may be set to give none.
    world
        .getServer()
        .runOnServer(
            s -> {
              // Whoever only watches can't swap hands.
              player(s).setGameMode(GameType.CREATIVE);
              CityMaps.lend(player(s), CityMaps.id(player(s).level().dimension()), "city");
            });
    holdMap(game);
    StreetPlan side = world.getServer().computeOnServer(s -> crossing(city(s)));
    Turned road = new Turned(side.road(), side.entrance());
    Vec3 sign = road.place(road.wide() / 2.0, 1, road.deep());
    world
        .getServer()
        .runOnServer(
            s -> {
              ServerPlayer p = player(s);
              p.setGameMode(GameType.CREATIVE);
              p.teleportTo(p.level(), sign.x, 1, sign.z, Set.of(), -45, 60, true);
            });
    game.waitTicks(20);
    shoot(game, "map-first");
    // A walk along the street and past others, for the map to fill in.
    List<Vec3> walk = world.getServer().computeOnServer(s -> walk(city(s), sign));
    for (Vec3 at : walk) {
      world
          .getServer()
          .runOnServer(
              s ->
                  player(s)
                      .teleportTo(
                          player(s).level(), at.x, at.y, at.z, Set.of(), -45, 60, true));
      game.waitTicks(6);
    }
    shoot(game, "map-around");
    for (int up : new int[] {25, 60, 140}) {
      world
          .getServer()
          .runOnServer(
              s -> {
                ServerPlayer p = player(s);
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.teleportTo(p.level(), sign.x, up, sign.z, Set.of(), -45, 60, true);
              });
      game.waitTicks(40);
      shoot(game, "map-up-" + up);
    }
    game.getInput().pressKey(o -> o.keyUse);
    game.waitTicks(20);
    shoot(game, "map-whole");
  }

  /** The map in hand, a picture a step, while really flying: along, up, and turning. */
  private static void flight(ClientGameTestContext game, TestSingleplayerContext world) {
    holdMap(game);
    world
        .getServer()
        .runOnServer(
            s -> {
              ServerPlayer p = player(s);
              p.getAbilities().flying = true;
              p.onUpdateAbilities();
              p.teleportTo(p.level(), 0.5, 45, -60, Set.of(), 170, 60, true);
            });
    game.waitTicks(60);
    game.getInput().holdKey(o -> o.keyUp);
    game.getInput().holdKey(o -> o.keySprint);
    game.waitTicks(20);
    film(game, "along");
    game.getInput().holdKey(o -> o.keyJump);
    film(game, "up");
    game.getInput().releaseKey(o -> o.keyJump);
    game.getInput().releaseKey(o -> o.keySprint);
    game.getInput().releaseKey(o -> o.keyUp);
  }

  private static void film(ClientGameTestContext game, String name) {
    for (int i = 0; i < 24; i++) {
      game.takeScreenshot(TestScreenshotOptions.of("flight-" + name + "-" + i).withSize(1280, 800));
      game.waitTick();
    }
  }

  /** The nearest street entrances, ending where it began. */
  private static List<Vec3> walk(City city, Vec3 from) {
    List<Vec3> spots = new ArrayList<>();
    for (StreetPlan p : StreetPlan.of(city)) {
      Turned road = new Turned(p.road(), p.entrance());
      for (int in = 0; in < road.deep(); in += 60)
        spots.add(road.place(road.wide() / 2.0, 1, road.deep() - in - 0.5));
    }
    spots.sort(Comparator.comparingDouble(from::distanceToSqr));
    List<Vec3> walk = new ArrayList<>(spots.subList(0, Math.min(25, spots.size())));
    walk.add(from);
    return walk;
  }

  /** Takes the map from the other hand into an empty one, to hold it with both. */
  private static void holdMap(ClientGameTestContext game) {
    if (game.computeOnClient(mc -> CityMaps.isOne(mc.player.getMainHandItem()))) return;
    game.waitFor(
        mc -> mc.gui.screen() == null && CityMaps.isOne(mc.player.getOffhandItem()));
    game.waitTicks(40);
    game.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(8));
    game.waitTicks(5);
    game.getInput().pressKey(InputConstants.KEY_F);
    game.waitFor(mc -> CityMaps.isOne(mc.player.getMainHandItem()));
  }

  /** A player who quits in a city must come back to it. */
  private static void reopen(TestWorldSave save) {
    try (TestSingleplayerContext again = save.open()) {
      boolean back = again.getServer().computeOnServer(LookAround::inCity);
      if (!back) throw new AssertionError("Quit in a city, came back somewhere else");
      again.getServer().runOnServer(s -> leave(player(s)));
      again.getServer().waitFor(s -> !inCity(s));
      CodeCityMod.LOG.info("LOOK quit in a city, came back to it, and still got home");
    }
  }

  private static void fly(
      ClientGameTestContext game,
      TestSingleplayerContext world,
      double x,
      double y,
      double z,
      float yaw,
      float pitch) {
    world
        .getServer()
        .runOnServer(
            s -> {
              ServerPlayer p = player(s);
              p.setGameMode(GameType.SPECTATOR);
              p.teleportTo(p.level(), x, y, z, Set.of(), yaw, pitch, true);
            });
    game.waitTicks(5);
  }

  /** The sky has to keep still against the city, wherever in a step the pictures are taken. */
  private static void walk(ClientGameTestContext game) {
    game.getInput().holdKey(o -> o.keyUp);
    game.waitTicks(20);
    for (int i = 1; i <= 4; i++) {
      game.waitTicks(3);
      game.takeScreenshot(TestScreenshotOptions.of("look-walk-" + i).withSize(1600, 1000));
    }
    game.getInput().releaseKey(o -> o.keyUp);
  }

  private static int chunks(ClientGameTestContext game) {
    return game.computeOnClient(mc -> mc.level.getChunkSource().getLoadedChunksCount());
  }

  /** Of a small stage right here, which is all there within a second. */
  private static void snap(ClientGameTestContext game, String name) {
    game.waitTicks(25);
    picture(game, name);
  }

  /** Right now, whatever is still on its way. */
  private static void picture(ClientGameTestContext game, String name) {
    game.takeScreenshot(TestScreenshotOptions.of("look-" + name).withSize(1600, 1000));
  }

  private static void shoot(ClientGameTestContext game, String name) {
    // Fabric's own wait never ends in a city, so this goes by when nothing more arrives.
    int before = -1;
    for (int now = chunks(game); now != before; now = chunks(game)) {
      before = now;
      game.waitTicks(40);
    }
    game.takeScreenshot(TestScreenshotOptions.of("look-" + name).withSize(1600, 1000));
  }

  /** Back to the normal world, which only a test comes from. */
  private static void leave(ServerPlayer player) {
    player.teleportTo(player.level().getServer().overworld(), 0, 100, 0, Set.of(), 0, 0, true);
  }

  private static void openAtlas(ClientGameTestContext game) {
    game.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
    game.waitFor(mc -> mc.gui.screen() instanceof AtlasScreen, 100);
    game.waitTicks(5);
  }

  private static TestWorldBuilder codeCity(ClientGameTestContext game) {
    return game.worldBuilder()
        .adjustSettings(
            w ->
                w.setWorldType(
                    w.getNormalPresetList().stream()
                        .filter(
                            t ->
                                t.preset().unwrapKey().orElseThrow().identifier()
                                    .equals(CodeCityMod.id("codecity")))
                        .findFirst()
                        .orElseThrow()));
  }

  /** Makes a CodeCity world and opens it again. Neither may ask anything first. */
  private static void start(ClientGameTestContext game) {
    List<String> asked = new CopyOnWriteArrayList<>();
    ScreenEvents.AFTER_INIT.register(
        (mc, screen, width, height) -> {
          if (screen instanceof ConfirmScreen || screen instanceof BackupConfirmScreen)
            asked.add(screen.getTitle().getString());
        });
    TestWorldSave save;
    try (TestSingleplayerContext world = codeCity(game).create()) {
      game.waitTicks(20);
      game.runOnClient(
          mc -> {
            if (!CityWorlds.isLobby(mc.level)) throw new AssertionError("Not in the lobby");
          });
      save = world.getWorldSave();
    }
    try (TestSingleplayerContext again = save.open()) {
      again.getServer()
          .runOnServer(s -> { if (!CityWorlds.isLobby(s.findRespawnDimension())) throw new AssertionError("Starts elsewhere"); });
      game.waitTicks(20);
      game.runOnClient(
          mc -> {
            if (!CityWorlds.isLobby(mc.level)) throw new AssertionError("Not back in the lobby");
          });
    }
    if (!asked.isEmpty()) throw new AssertionError("Minecraft asked: " + asked);
  }

  /** The atlas with ever more cities, and another one picked while one is loading. */
  private static void atlas(ClientGameTestContext game, RepoAddress repo) {
    List<String> kinds = List.of("weighted-200", "nested-600", "edge-files", "weighted-2000");
    // As big as the pictures, or the screen would fill only a part of them.
    game.getInput().resizeWindow(1600, 1000);
    try (TestSingleplayerContext world = codeCity(game).create()) {
      game.waitTicks(100);
      look(game, world, "minecraft:enchanting_table");
      int made = 0;
      for (int cities : new int[] {1, 4, 7, 23}) {
        for (; made < cities; made++) {
          int i = made;
          world
              .getServer()
              .runOnServer(s -> TestCities.save(s, "city-" + i, kinds.get(i % kinds.size())));
        }
        openAtlas(game);
        game.waitTicks(400);
        game.getInput().setCursorPos(400, 300);
        shoot(game, "atlas-" + cities);
        if (cities < 23) game.getInput().pressKey(InputConstants.KEY_ESCAPE);
        game.waitTicks(5);
      }
      for (String picked : List.of("octocat/Hello-World", repo.displayName())) {
        game.runOnClient(
            mc ->
                within(mc.gui.screen())
                    .filter(EditBox.class::isInstance)
                    .forEach(w -> ((EditBox) w).setValue(picked)));
        game.getInput().pressKey(InputConstants.KEY_RETURN);
        game.waitTicks(3);
        picture(game, "atlas-to-" + picked.replace('/', '-'));
      }
      world.getServer().waitFor(LookAround::inCity, WAIT_TICKS);
      String there = world.getServer().computeOnServer(s -> city(s).name());
      if (!there.equals(repo.displayName())) throw new AssertionError("In " + there);
      game.waitFor(mc -> !IconRenderer.inCity().isEmpty(), WAIT_TICKS);
      game.waitTicks(60);
      shoot(game, "atlas-arrived");
      holdMap(game);
      game.waitTicks(20);
      game.getInput().pressKey(InputConstants.KEY_M);
      game.waitFor(mc -> mc.gui.screen() instanceof MapScreen);
      game.waitTicks(40);
      shoot(game, "atlas-map-held");
      game.getInput().pressKey(InputConstants.KEY_ESCAPE);
      fallOff(world);
      world.getServer().waitFor(s -> !inCity(s));
      game.waitTicks(100);
      look(game, world, "minecraft:enchanting_table");
      openAtlas(game);
      game.waitTicks(60);
      shoot(game, "atlas-real");
    }
  }

  /** Whoever falls off a city is back in the lobby. */
  private static void fallOff(TestSingleplayerContext world) {
    go(world, new Vec3(0, CityWorlds.MIN_Y - 40, 0), 0, 0);
  }

  /** Moves the mouse onto a file of the open map. */
  private static void toFile(ClientGameTestContext game, double[] middle) {
    game.getInput().setCursorPos(middle[0], middle[1]);
    game.waitTicks(10);
    for (int i = 0; i < 100; i++) {
      if (game.computeOnClient(mc -> ((MapScreen) mc.gui.screen()).onFile())) break;
      // Row by row, as there may be only trees around the middle.
      game.getInput().setCursorPos(
          middle[0] + (i % 10 - 5) * 60, middle[1] + (i / 10 - 5) * 60);
      game.waitTicks(2);
    }
    if (!game.computeOnClient(mc -> ((MapScreen) mc.gui.screen()).onFile()))
      throw new AssertionError("No file on the map");
  }

  /** A new CodeCity world, from the lobby into a repo and back. */
  private static void lobby(ClientGameTestContext game, String repo) {
    try (TestSingleplayerContext world =
        codeCity(game).create()) {
      game.waitTicks(100);
      shoot(game, "lobby-arrival");
      game.runOnClient(
          mc -> {
            if (!CityWorlds.isLobby(mc.level)) throw new AssertionError("not in the lobby");
          });
      look(game, world, "minecraft:enchanting_table");
      game.waitTicks(30);
      shoot(game, "lobby-table");
      openAtlas(game);
      game.getInput().typeChars("openai/whis");
      game.waitTicks(80);
      game.getInput().pressKey(InputConstants.KEY_DOWN);
      game.waitTicks(2);
      shoot(game, "lobby-atlas-suggests");
      for (int i = 0; i < "openai/whis".length(); i++)
        game.getInput().pressKey(InputConstants.KEY_BACKSPACE);
      game.getInput().typeChars("not a repo");
      game.getInput().pressKey(InputConstants.KEY_RETURN);
      game.waitTicks(20);
      shoot(game, "lobby-atlas-empty");
      for (int i = 0; i < "not a repo".length(); i++)
        game.getInput().pressKey(InputConstants.KEY_BACKSPACE);
      game.getInput().typeChars(repo);
      game.waitTick();
      click(game, w -> w.getMessage().getString().equals("Add"));
      game.waitTick();
      picture(game, "lobby-atlas-going");
      // Closing it calls the trip off.
      game.getInput().pressKey(InputConstants.KEY_ESCAPE);
      game.waitTicks(100);
      game.runOnClient(
          mc -> {
            if (!CityWorlds.isLobby(mc.level)) throw new AssertionError("Taken there anyway");
            if (!Journey.to().isEmpty()) throw new AssertionError("Going to " + Journey.to());
          });
      openAtlas(game);
      game.getInput().typeChars(repo);
      game.waitTick();
      game.getInput().pressKey(InputConstants.KEY_RETURN);
      world.getServer().waitFor(LookAround::inCity, WAIT_TICKS);
      game.waitFor(mc -> !IconRenderer.inCity().isEmpty(), WAIT_TICKS);
      game.waitFor(mc -> CityTitle.isShown(), WAIT_TICKS);
      game.runOnClient(
          mc -> {
            if (CityTitle.after() != 0) throw new AssertionError("Two names at once");
          });
      game.waitTicks(40);
      picture(game, "lobby-title");
      Vec3 at = game.computeOnClient(mc -> mc.player.position());
      // The city's name in big letters hides the bar's.
      game.waitFor(mc -> !CityTitle.isShown(), WAIT_TICKS);
      shoot(game, "lobby-city");
      go(world, at.add(0, 0, -8), 0, -10);
      game.waitTicks(20);
      shoot(game, "lobby-way-back");
      go(world, at.add(9, 1, 15), 150, 5);
      game.waitTicks(20);
      shoot(game, "lobby-way-back-behind");
      for (int up : new int[] {300, 900}) {
        fly(game, world, at.x, up, at.z - 40, 180, 90);
        game.waitTicks(20);
        game.waitFor(mc -> mc.levelRenderer.hasRenderedAllSections(), WAIT_TICKS);
        shoot(game, "lobby-city-from-" + up);
      }
      world.getServer().runOnServer(s -> player(s).setGameMode(GameType.ADVENTURE));
      go(world, at, 0, 0);
      game.waitTicks(20);
      shoot(game, "lobby-map-other-hand");
      holdMap(game);
      game.waitTicks(20);
      shoot(game, "lobby-map-held");
      go(world, at, 180, -10);
      // The key only shows where there is room beside the map.
      game.runOnClient(mc -> mc.options.guiScale().set(2));
      game.getInput().resizeWindow(1600, 1000);
      game.waitTicks(10);
      game.getInput().pressKey(InputConstants.KEY_M);
      game.waitFor(mc -> mc.gui.screen() instanceof MapScreen);
      game.waitTicks(30);
      shoot(game, "lobby-map-open");
      double[] middle =
          game.computeOnClient(
              mc -> new double[] {
                mc.getWindow().getScreenWidth() / 2.0, mc.getWindow().getScreenHeight() / 2.0});
      game.getInput().setCursorPos(middle[0], middle[1]);
      game.waitTicks(2);
      for (int i = 1; i <= 3; i++) {
        for (int j = 0; j < 2; j++) game.getInput().scroll(1);
        game.waitTicks(10);
        shoot(game, "lobby-map-pins-" + i);
      }
      game.waitTicks(10);
      shoot(game, "lobby-map-closer");
      game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
      for (int i = 0; i < 10; i++) {
        game.getInput().moveCursor(8, 12);
        game.waitTick();
      }
      game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.waitTicks(5);
      shoot(game, "lobby-map-dragged");
      // Faster than the game counts how far the mouse went, which must not be a click.
      game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.getInput().moveCursor(-60, -90);
      game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.waitTicks(40);
      stillOpen(game, "A quick drag");
      game.getInput().pressKey(InputConstants.KEY_ESCAPE);
      game.waitTicks(5);
      game.getInput().pressKey(InputConstants.KEY_M);
      game.waitFor(mc -> mc.gui.screen() instanceof MapScreen);
      game.runOnClient(
          mc -> {
            MapView now = ((MapScreen) mc.gui.screen()).view(MapDrawer.city(mc.level.dimension()));
            if (Math.hypot(now.x() - mc.player.getX(), now.z() - mc.player.getZ()) > 1)
              throw new AssertionError("The map opened somewhere else");
          });
      toFile(game, middle);
      shoot(game, "lobby-map-again");
      // A short drag, and a press that takes a while, which are no clicks either.
      double scale = game.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
      game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.getInput().moveCursor(2 * scale, 0);
      game.waitTick();
      game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.waitTicks(40);
      stillOpen(game, "A short drag");
      game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.waitTicks(12);
      game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.waitTicks(40);
      stillOpen(game, "A slow press");
      // While the game stands still, everything the hand does arrives at once, or the end of it late.
      game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.runOnClient(mc -> LockSupport.parkNanos(400_000_000L));
      game.getInput().moveCursor(20 * scale, 0);
      game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.waitTicks(40);
      stillOpen(game, "A drag while the game was stuck");
      game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.getInput().moveCursor(-20 * scale, 0);
      game.waitTicks(40);
      stillOpen(game, "A drag that arrived after its end");
      toFile(game, middle);
      String over = game.computeOnClient(mc -> ((MapScreen) mc.gui.screen()).pointed());
      game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.waitTick();
      game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.waitFor(mc -> mc.gui.screen() == null);
      game.waitTicks(40);
      shoot(game, "lobby-map-went");
      String to =
          game.computeOnClient(
              mc -> Looking.file() == null ? "" : Looking.file().facts().name());
      if (!to.equals(over)) throw new AssertionError("Clicked " + over + ", went to " + to);
      game.getInput().pressKey(InputConstants.KEY_M);
      game.waitFor(mc -> mc.gui.screen() instanceof MapScreen);
      game.getInput().setCursorPos(middle[0] - 200, middle[1] - 300);
      for (int i = 0; i < 200; i++) {
        if (game.computeOnClient(mc -> ((MapScreen) mc.gui.screen()).onTree())) break;
        game.getInput().moveCursor(4, 5);
        game.waitTicks(2);
      }
      shoot(game, "lobby-map-tree");
      game.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
      game.waitTick();
      game.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
      int ticks = 0;
      for (; game.computeOnClient(mc -> mc.gui.screen() != null); ticks++) {
        if (ticks == 3) picture(game, "lobby-map-leaving");
        game.waitTick();
      }
      // As it is the moment the map closes, which has to be a whole place already.
      picture(game, "lobby-map-tree-went");
      CodeCityMod.LOG.info("LOOK it took {} ticks to a tree", ticks);
      fallOff(world);
      world.getServer().waitFor(s -> !inCity(s));
      game.waitTicks(100);
      look(game, world, "minecraft:enchanting_table");
      openAtlas(game);
      game.waitTicks(20);
      shoot(game, "lobby-atlas");
      game.getInput().pressKey(InputConstants.KEY_ESCAPE);
      game.waitTicks(10);
      shoot(game, "lobby-back");
      List<Vec3> cats =
          game.computeOnClient(
              mc ->
                  mc.level
                      .getEntitiesOfClass(Cat.class, mc.player.getBoundingBox().inflate(32))
                      .stream()
                      .map(Cat::position)
                      .toList());
      for (Vec3 cat : cats) {
        Vec3 from = cat.add(new Vec3(0.5 - cat.x, 0, 13.5 - cat.z).normalize().scale(2.5));
        go(world, from, (float) Math.toDegrees(Math.atan2(from.x - cat.x, cat.z - from.z)), 20);
        game.waitTicks(10);
        shoot(game, "lobby-cat");
      }
      fly(game, world, 0.5, 1, 22, 180, -45);
      game.waitTicks(20);
      shoot(game, "lobby-dome");
      fly(game, world, 0.5, 8, 19, 180, 60);
      game.waitTicks(20);
      shoot(game, "lobby-floor");
      fly(game, world, 0.5, 3, 52, 180, -12);
      game.waitTicks(40);
      shoot(game, "lobby-front");
      fly(game, world, 20, 22, 46, 142, 22);
      game.waitTicks(20);
      shoot(game, "lobby-above");
      fly(game, world, 0.5, 8, 48, 180, 40);
      game.waitTicks(20);
      shoot(game, "lobby-benches");
      fly(game, world, 16, 5, 34, 155, 8);
      shoot(game, "lobby-garden");
      fly(game, world, -24, 14, -24, -45, 18);
      shoot(game, "lobby-behind");
      fly(game, world, 26, 4, -9, 70, -2);
      shoot(game, "lobby-side");
      fly(game, world, 58, -16, -22, 69, -8);
      game.waitTicks(20);
      shoot(game, "lobby-island");
    }
  }

  /** Clicks something on the open screen with the mouse, also what is inside a scrolling part. */
  private static void click(ClientGameTestContext game, Predicate<AbstractWidget> which) {
    double[] at =
        game.computeOnClient(
            mc -> {
              AbstractWidget w = within(mc.gui.screen()).filter(which).findFirst().orElseThrow();
              var window = mc.getWindow();
              double scale = (double) window.getScreenWidth() / window.getGuiScaledWidth();
              return new double[] {
                (w.getX() + w.getWidth() / 2.0) * scale, (w.getY() + w.getHeight() / 2.0) * scale
              };
            });
    game.getInput().setCursorPos(at[0], at[1]);
    game.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
    game.waitTick();
  }

  private static Stream<AbstractWidget> within(ContainerEventHandler all) {
    return all.children().stream()
        .flatMap(
            c ->
                Stream.concat(
                    c instanceof AbstractWidget w ? Stream.of(w) : Stream.empty(),
                    c instanceof ContainerEventHandler more ? within(more) : Stream.empty()));
  }

  /** Turns to the nearest block of a kind, near enough to use it. */
  private static void look(ClientGameTestContext game, TestSingleplayerContext world, String kind) {
    world.getServer()
        .runOnServer(
            s -> {
              ServerPlayer p = player(s);
              var wanted = BuiltInRegistries.BLOCK.getValue(Identifier.parse(kind));
              BlockPos at = null;
              for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), 20))
                if (at == null && p.level().getBlockState(b).is(wanted)) at = b.immutable();
              double away = 3;
              double drop = p.getY() + p.getEyeHeight() - at.getY() - 0.5;
              float down = (float) Math.toDegrees(Math.atan2(drop, away));
              p.teleportTo(
                  p.level(), at.getX() + 0.5, p.getY(), at.getZ() + 0.5 + away, Set.of(), 180, down,
                  true);
            });
    game.waitTicks(10);
  }
}
