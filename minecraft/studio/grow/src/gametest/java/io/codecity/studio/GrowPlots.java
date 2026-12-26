package io.codecity.studio;

import io.codecity.core.pack.PackDraft;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.BuildingPack.Made;
import io.codecity.mod.pack.BuildingPack.Wanted;
import io.codecity.mod.pack.BuildingPack;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Grows plots with the mod's own code, without opening a window. Jobs are a file of lines
 * `FILE|building|yard|floors|plot|age|color|palette`, or `every` to check all sizes there are, new and ruined.
 */
public class GrowPlots {
  private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
  private static final BlockPos CORNER = new BlockPos(4096, 64, 4096);

  @GameTest
  public void grow(GameTestHelper t) throws IOException {
    Builder builder = new Builder(t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK));
    BuildingPack pack = read(t.getLevel());
    String jobs = System.getProperty("studio.jobs");
    List<String> bad = new ArrayList<>();
    if (jobs.equals("every")) bad.addAll(every(pack, builder));
    else
      for (String job : Files.readAllLines(Path.of(jobs))) {
        String[] j = job.split("\\|");
        // With a file number the pack picks the yard and palette, just as it does in the check.
        long number = j.length > 8 ? Long.parseLong(j[8]) : 7;
        Wanted file =
            new Wanted(
                Integer.parseInt(j[4]), Integer.parseInt(j[3]), j[6], Integer.parseInt(j[5]),
                number);
        BuildingPack one = j.length > 8 ? pack : onlyYard(pack, j[2]);
        Optional<String> palette = j.length > 8 ? pack.palette(file) : Optional.of(j[7]);
        if (!one.fitting(file).contains(j[1])) {
          bad.add(job + " does not fit");
          continue;
        }
        Made made = one.make(file, j[1], palette, builder);
        save(t.getLevel(), made, file.plot(), Path.of(j[0]));
        Wanted young = new Wanted(file.plot(), file.floors(), file.color(), 0, file.file());
        Made built = file.age() == 0 ? made : one.make(young, j[1], palette, builder);
        Check.plot(made, built).forEach(b -> bad.add(job + ": " + b));
      }
    long notes = bad.stream().filter(b -> b.contains(": look, ")).count();
    bad.forEach(b -> System.out.println("STUDIO " + (b.contains(": look, ") ? "" : "bad ") + b));
    System.out.println("STUDIO done, " + (bad.size() - notes) + " bad, " + notes + " to look at");
    t.succeed();
  }

  private static BuildingPack read(ServerLevel world) throws IOException {
    Path from = Path.of(System.getProperty("studio.packs"));
    String id = System.getProperty("studio.pack");
    Map<String, Building> all = new TreeMap<>();
    try (Stream<Path> files = Files.list(from.resolve("structure").resolve(id))) {
      for (Path f : files.toList())
        all.put(
            f.getFileName().toString().replace(".nbt", ""),
            Building.read(f, world.registryAccess().lookupOrThrow(Registries.BLOCK)));
    }
    String json = Files.readString(from.resolve("codecity/pack").resolve(id + ".json"));
    return new BuildingPack(all, PackDraft.read(json));
  }

  private static BuildingPack onlyYard(BuildingPack pack, String yard) {
    Map<String, Building> left = new TreeMap<>(pack.buildings());
    left.entrySet().removeIf(e -> e.getValue().isYard() && !e.getKey().equals(yard));
    return new BuildingPack(left, pack.draft());
  }

  /** Every building at every size it fits, and any size that nothing fits. */
  private static List<String> every(BuildingPack pack, Builder builder) {
    LayoutSettings sizes = SettingsLoader.worldLayout();
    return IntStream.rangeClosed(BlockGrid.edge(sizes.minWidth()), BlockGrid.edge(sizes.maxWidth()))
        .boxed()
        .flatMap(p -> IntStream.rangeClosed(sizes.minFloors(), sizes.maxFloors()).boxed()
            .flatMap(f -> Stream.of(0, 50, 100).map(age -> new int[] {p, f, age})))
        .toList()
        .parallelStream()
        .flatMap(
            s -> {
              Wanted file = new Wanted(s[0], s[1], "yellow", s[2], s[0] * 100L + s[1]);
              String size =
                  " on " + s[0] + " with " + s[1] + " floors, age " + s[2] + ", file " + file.file();
              List<String> fits = pack.fitting(file);
              if (fits.isEmpty()) return Stream.of("nothing fits" + size);
              Wanted young = new Wanted(s[0], s[1], "yellow", 0, file.file());
              return fits.stream()
                  .flatMap(
                      b -> {
                        Made built = pack.make(young, b, pack.palette(file), builder);
                        Made made =
                            s[2] == 0 ? built : pack.make(file, b, pack.palette(file), builder);
                        return Check.plot(made, built).stream().map(w -> b + size + ": " + w);
                      });
            })
        .toList();
  }

  /** Lets the blocks join each other in the world, then writes them, counted from the middle. */
  private static void save(ServerLevel world, Made made, int plot, Path to) throws IOException {
    Map<BlockPos, BlockState> blocks = made.blocks();
    for (int x = -1; x <= plot >> 4; x++)
      for (int z = -1; z <= plot >> 4; z++)
        world.getChunk((CORNER.getX() >> 4) + x, (CORNER.getZ() >> 4) + z);
    blocks.forEach((p, s) -> world.setBlock(CORNER.offset(p), s, QUIET));
    int top = 0;
    List<String> out = new ArrayList<>();
    for (BlockPos p : blocks.keySet().stream().sorted().toList()) {
      BlockPos at = CORNER.offset(p);
      BlockState s = world.getBlockState(at);
      Block b = s.getBlock();
      if (b instanceof CrossCollisionBlock || b instanceof WallBlock || b instanceof StairBlock)
        world.setBlock(at, s = Block.updateFromNeighbourShapes(s, world, at), QUIET);
      if (s.isAir()) continue;
      top = Math.max(top, p.getY() + 1);
      out.add(
          "%d %d %d %s"
              .formatted(
                  p.getX() - plot / 2, p.getY() + 1, p.getZ() - plot / 2,
                  BlockStateParser.serialize(s)));
    }
    blocks.keySet()
        .forEach(p -> world.setBlock(CORNER.offset(p), Blocks.AIR.defaultBlockState(), QUIET));
    out.addFirst(plot + " " + (top + 2) + " " + plot);
    Files.write(to, out);
  }
}
