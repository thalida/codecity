package io.codecity.mod;

import io.codecity.core.city.Lobby;
import io.codecity.core.city.RepoFront;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.CityStore;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Packs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The lobby as it stands. A repo that is added gets its gate while people are there. */
final class CityLobby {
  private static final int QUIETLY =
      Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

  /** A block that is different now. */
  private record Change(BlockPos at, BlockState was, BlockState is) {}

  /** Everything of a repo that shows in the lobby. */
  private record Gate(String repo, String name, RepoFront front) {}

  private final MinecraftServer server;
  private final CityStore cities;
  private final Packs packs;
  private final Builder builder;
  private CityDrawing drawing;
  /** The gates in it. */
  private List<Gate> gates;
  /** Each change waits for the one before it. */
  private CompletableFuture<Void> last = CompletableFuture.completedFuture(null);

  CityLobby(MinecraftServer server, CityStore cities, Packs packs, Builder builder) {
    this.server = server;
    this.cities = cities;
    this.packs = packs;
    this.builder = builder;
  }

  synchronized Optional<CityDrawing> drawing() {
    if (drawing == null) {
      List<CityStore.Entry> repos = cities.list();
      drawing = made(repos);
      gates = gates(repos);
    }
    return Optional.of(drawing);
  }

  private static List<Gate> gates(List<CityStore.Entry> repos) {
    return repos.stream().map(e -> new Gate(e.key(), e.name(), e.front())).toList();
  }

  private CityDrawing made(List<CityStore.Entry> repos) {
    Lobby lobby = Lobby.of(repos, SettingsLoader.lobby(), SettingsLoader.worldPlaza());
    return CityDrawing.of(lobby, packs, builder, server.registryAccess());
  }

  /** Puts up the gates of repos that were added, and leaves what people built there alone. */
  void refresh() {
    ServerLevel level = server.overworld();
    if (!CityWorlds.isLobby(level)) return;
    last =
        last.thenApplyAsync(done -> next(), Util.ioPool())
            .thenAcceptAsync(next -> next.ifPresent(n -> apply(level, n)), server)
            .exceptionally(
                e -> {
                  CodeCityMod.LOG.error("Can't change the lobby", e);
                  return null;
                });
  }

  /** The lobby as it should be, unless it is already. */
  private Optional<Next> next() {
    CityDrawing was = drawing().orElseThrow();
    List<CityStore.Entry> repos = cities.list();
    List<Gate> wanted = gates(repos);
    synchronized (this) {
      if (wanted.equals(gates)) return Optional.empty();
    }
    CityDrawing is = made(repos);
    return Optional.of(new Next(is, wanted, changes(was, is)));
  }

  private record Next(CityDrawing drawing, List<Gate> gates, List<Change> changes) {}

  private static List<Change> changes(CityDrawing was, CityDrawing is) {
    BlockRect all = was.city().bounds().union(is.city().bounds()).grow(SettingsLoader.plains().reach());
    List<Change> out = new ArrayList<>();
    for (int cx = all.minX() >> 4; cx <= all.maxX() >> 4; cx++)
      for (int cz = all.minZ() >> 4; cz <= all.maxZ() >> 4; cz++) {
        Map<BlockPos, BlockState> before = blocks(was, cx, cz);
        Map<BlockPos, BlockState> after = blocks(is, cx, cz);
        BlockState air = Blocks.AIR.defaultBlockState();
        after.forEach(
            (at, state) -> {
              BlockState old = before.getOrDefault(at, air);
              if (old != state) out.add(new Change(at, old, state));
            });
        before.forEach(
            (at, state) -> {
              if (!after.containsKey(at) && !state.isAir()) out.add(new Change(at, state, air));
            });
      }
    return out;
  }

  private static Map<BlockPos, BlockState> blocks(CityDrawing drawing, int chunkX, int chunkZ) {
    Map<BlockPos, BlockState> out = new HashMap<>();
    drawing.draw(chunkX, chunkZ, out::put);
    return out;
  }

  private void apply(ServerLevel level, Next next) {
    synchronized (this) {
      drawing = next.drawing;
      gates = next.gates;
    }
    for (Change c : next.changes) {
      BlockState there = level.getBlockState(c.at);
      if (!there.is(c.was.getBlock())) continue;
      // Asked for first, as the game can't take away one that nobody has needed yet.
      if (there.hasBlockEntity()) level.getBlockEntity(c.at);
      level.setBlock(c.at, c.is, QUIETLY);
    }
    var shown = CodeCityMod.services(server).shown();
    level.players().forEach(p -> shown.remove(p.getUUID()));
  }
}
