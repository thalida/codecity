package io.codecity.studio;

import io.codecity.core.layout.BuildingSize;
import io.codecity.core.layout.Dimensions;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.MediaKind;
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
 * `FILE|building|floors|plot|age|color|palette`, `every` to check all sizes there are, new and ruined, or `new` for only new ones.
 */
public class GrowPlots {
  private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
  private static final Map<Integer, Integer> SIZES = sizes();
  private static final BlockPos CORNER = new BlockPos(4096, 64, 4096);

  @GameTest
  public void grow(GameTestHelper t) throws IOException {
    Builder builder = new Builder(t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK));
    BuildingPack pack = read(t.getLevel());
    String jobs = System.getProperty("studio.jobs");
    List<String> bad = new ArrayList<>();
    System.out.println("STUDIO most floors on each plot " + SIZES);
    pack.buildings().forEach((name, b) -> bad.addAll(Check.drawing(name, b)));
    if (jobs.equals("every") || jobs.equals("new")) {
      List<Integer> ages = jobs.equals("new") ? List.of(0) : List.of(0, 50, 100);
      bad.addAll(every(pack, builder, ages));
      pack.buildings().forEach(
          (name, b) -> {
            if (b.use() == Building.Use.BUILDING && fits(pack, name).isEmpty())
              bad.add(name + " fits no file at all");
          });
    } else
      for (String job : Files.readAllLines(Path.of(jobs))) {
        String[] j = job.split("\\|");
        // With a file number the pack picks the palette, just as it does in the check.
        long number = j.length > 7 ? Long.parseLong(j[7]) : 7;
        Wanted file =
            new Wanted(
                Integer.parseInt(j[3]), Integer.parseInt(j[2]), j[5], Integer.parseInt(j[4]),
                number);
        Optional<String> palette = j.length > 7 ? palette(pack, file) : Optional.of(j[6]);
        if (!pack.fitting(file).contains(j[1])) {
          bad.add(job + " does not fit, only " + fits(pack, j[1]));
          continue;
        }
        Made made = pack.make(file, j[1], palette, builder);
        save(t.getLevel(), made, file.plot(), Path.of(j[0]));
        Wanted young = new Wanted(file.plot(), file.floors(), file.color(), 0, file.file());
        Made built = file.age() == 0 ? made : pack.make(young, j[1], palette, builder);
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

  /** One from anywhere in the era, so what only its first or last files get is looked at too. */
  private static Optional<String> palette(BuildingPack pack, Wanted w) {
    return pack.palette(w.file(), w.file() % 101);
  }

  /** The floors a building can have on each plot. */
  private static Map<Integer, List<Integer>> fits(BuildingPack pack, String building) {
    Map<Integer, List<Integer>> out = new TreeMap<>();
    SIZES.forEach(
        (p, floors) -> {
          List<Integer> can =
              IntStream.rangeClosed(1, floors)
                  .filter(f -> pack.fitting(new Wanted(p, f, "yellow", 0, 7)).contains(building))
                  .boxed()
                  .toList();
          if (!can.isEmpty()) out.put(p, can);
        });
    return out;
  }

  /** The most floors a file can have on each plot: a line is at least a byte. */
  private static Map<Integer, Integer> sizes() {
    LayoutSettings s = SettingsLoader.worldLayout();
    Map<Integer, Integer> out = new TreeMap<>();
    for (double bytes = 1; bytes <= 2 * s.bytes().max(); bytes *= 1.02) {
      long size = (long) bytes;
      int most = (int) Math.min(size, s.lines().max());
      for (FileNode f : List.of(file(size, most, null), file(size, 0, MediaKind.IMAGE))) {
        BuildingSize b = Dimensions.of(f, s.lines(), s.bytes(), s);
        out.merge(BlockGrid.edge(b.w()), b.floors(), Math::max);
      }
    }
    return out;
  }

  private static FileNode file(long size, int lines, MediaKind kind) {
    return new FileNode("f", "f", "", size, lines, kind != null, null, null, null, null, null, kind, 1, 100);
  }

  /** Every building at every size it fits, and any size that nothing fits. */
  private static List<String> every(BuildingPack pack, Builder builder, List<Integer> ages) {
    return SIZES.keySet().stream()
        .flatMap(p -> IntStream.rangeClosed(1, SIZES.get(p)).boxed()
            .flatMap(f -> ages.stream().map(age -> new int[] {p, f, age})))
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
                        Optional<String> palette = palette(pack, file);
                        Made built = pack.make(young, b, palette, builder);
                        Made made =
                            s[2] == 0 ? built : pack.make(file, b, palette, builder);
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
