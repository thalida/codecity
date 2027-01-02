package io.codecity.mod;

import io.codecity.core.render.Benches;
import io.codecity.core.render.BlockRect;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Packs;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Writes down every block of a few whole cities and the lobby, so two versions can be compared.
 * `just mc-places` does that. Wild plants aren't in it, as the game places those.
 */
public class PlacesSheet {
  private static final String TO = System.getProperty("codecity.places", "");
  private static final Comparator<BlockPos> ORDER =
      Comparator.<BlockPos>comparingInt(BlockPos::getY)
          .thenComparingInt(BlockPos::getZ)
          .thenComparingInt(BlockPos::getX);

  @GameTest
  public void placesAreWrittenDown(GameTestHelper t) throws IOException {
    if (TO.isEmpty()) {
      t.succeed();
      return;
    }
    MinecraftServer server = t.getLevel().getServer();
    var game = t.getLevel().registryAccess();
    var blocks = game.lookupOrThrow(Registries.BLOCK);
    Packs packs = Packs.read(server.getResourceManager(), blocks);
    List<String> out = new ArrayList<>();
    for (String repo : List.of("one-file", "edge-files", "weighted-200"))
      add(out, repo,
          CityDrawing.of(TestCities.build("places", repo), packs, new Builder(blocks), game));
    add(out, "lobby",
        CodeCityMod.services(server)
            .worlds()
            .city(CityWorlds.home(server).dimension())
            .orElseThrow());
    Files.write(Path.of(TO), out);
    t.succeed();
  }

  /** A line for each chunk: what is in it, and a number that changes when any of it moves. */
  private static void add(List<String> out, String name, CityDrawing drawing) {
    BlockRect all = drawing.ground().land();
    out.add(name + " | land | " + all);
    // The game puts these on the land after the rest.
    for (Benches.Bench b : drawing.ground().benches())
      out.add(
          "%s | bench %d,%d,%d | %s | {bench=1}"
              .formatted(name, b.x(), b.y(), b.z(), b.facing()));
    for (int cx = (all.minX() >> 4) - 1; cx <= (all.maxX() >> 4) + 1; cx++)
      for (int cz = (all.minZ() >> 4) - 1; cz <= (all.maxZ() >> 4) + 1; cz++) {
        Map<BlockPos, BlockState> here = new TreeMap<>(ORDER);
        drawing.draw(cx, cz, (at, state) -> here.put(at.immutable(), state));
        if (here.isEmpty()) continue;
        Map<String, Integer> kinds = new TreeMap<>();
        long moved = 7;
        for (var e : here.entrySet()) {
          moved = 31 * moved + e.getKey().asLong();
          moved = 31 * moved + e.getValue().toString().hashCode();
          kinds.merge(
              e.getValue().getBlock().getDescriptionId().replace("block.minecraft.", ""), 1,
              Integer::sum);
        }
        out.add(name + " | " + cx + "," + cz + " | " + Long.toHexString(moved) + " | " + kinds);
      }
  }
}
