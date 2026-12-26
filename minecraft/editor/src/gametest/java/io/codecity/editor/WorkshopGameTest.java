package io.codecity.editor;

import io.codecity.core.pack.Grow.Span;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import io.codecity.core.pack.Palette;
import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.Building.Way;
import io.codecity.mod.pack.BuildingPack.Wanted;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Makes a small pack from nothing, the way the editor does, and then changes it. */
public final class WorkshopGameTest {
  private static final String HOUSE = "house";
  private static final String SHED = "shed";
  private static final int WIDE = 5;
  private static final int FLOOR = 4;

  /** A pack that has been saved, with the workshop it was made in. */
  private record Made(GameTestHelper t, Path packs, Path drafts, String id, Workshop w) {
    Workshop open() throws IOException {
      return new Workshop(world(t), packs, drafts);
    }

    /** Every file with what is in it. */
    Map<String, Integer> files() throws IOException {
      Map<String, Integer> out = new TreeMap<>();
      try (Stream<Path> all = Files.walk(packs)) {
        for (Path f : all.filter(Files::isRegularFile).toList())
          out.put(packs.relativize(f).toString(), Arrays.hashCode(Files.readAllBytes(f)));
      }
      return out;
    }

    Workshop.Name name(String building) {
      return new Workshop.Name(id, building);
    }

    PackState pack(Workshop of) {
      return of.shown().packs().get(id);
    }

    BlockPos at(Workshop of, String building) {
      return of.shown().places().get(name(building)).at();
    }

    BlockPos labeled(Workshop of) {
      return pack(of).buildings().get(HOUSE).marks().keySet().iterator().next()
          .offset(at(of, HOUSE));
    }

    void stands(Workshop of) {
      for (var place : of.shown().places().entrySet())
        of.shown()
            .building(place.getKey())
            .blocks()
            .forEach(
                (p, b) ->
                    t.assertTrue(
                        world(t).getBlockState(p.offset(place.getValue().at())).is(b.getBlock()),
                        place.getKey() + " isn't in the world"));
    }

    void set(BlockPos at, Block b) {
      world(t).setBlockAndUpdate(at, b.defaultBlockState());
    }
  }

  private static ServerLevel world(GameTestHelper t) {
    return t.getLevel().getServer().overworld();
  }

  private static Made make(GameTestHelper t) throws IOException {
    // Every test uses the same spot, so what the last one left behind has to go first.
    for (BlockPos p : BlockPos.betweenClosed(-100, Workshop.GROUND - 4, -100, 60, 40, 0))
      if (!world(t).getBlockState(p).equals(Workshop.untouched(p)))
        world(t).setBlock(p, Workshop.untouched(p), Block.UPDATE_CLIENTS);
    Path to = Files.createTempDirectory("codecity-editor");
    Path packs = Files.createDirectories(to.resolve("packs"));
    Workshop w = new Workshop(world(t), packs, to.resolve("drafts"));
    String id = w.shown().packs().keySet().iterator().next();
    Made m = new Made(t, packs, to.resolve("drafts"), id, w);
    w.change(
        id,
        s ->
            s.with(HOUSE, Building.empty(new Vec3i(WIDE, FLOOR, WIDE)))
                .with(SHED, Building.empty(new Vec3i(2, 2, 2)))
                .edit(
                    d -> {
                      d.addLabel("frame");
                      d.addLabel("trim");
                      d.addPalette("Dark");
                      d.addRow("Dark", "frame");
                      d.addRow("Dark", "trim");
                      d.setBlocks("Dark", Rows.LABELS, "frame", 0, List.of(new Choice("stone_bricks", 100)));
                      d.setBlocks("Dark", Rows.WALLS, "red", 0, List.of(new Choice("bricks", 100)));
                    }));
    BlockPos foot = m.at(w, HOUSE);
    for (int y = 0; y < FLOOR * 2; y++)
      for (int x = 0; x < WIDE; x++)
        for (int z = 0; z < WIDE; z += WIDE - 1)
          m.set(foot.offset(x, y, z), y % FLOOR == 0 ? Blocks.OAK_PLANKS : Blocks.SANDSTONE);
    BlockState stair = Blocks.OAK_STAIRS.defaultBlockState();
    for (int x = 0; x < WIDE; x++)
      world(t).setBlockAndUpdate(foot.offset(x, FLOOR * 2, 0), stair);
    m.set(m.at(w, SHED), Blocks.STONE);
    w.look();
    foot = m.at(w, HOUSE);
    int back = foot.getZ();
    for (Map.Entry<BlockPos, BlockState> e : m.pack(w).buildings().get(HOUSE).blocks().entrySet())
      w.label(
          List.of(e.getKey().offset(foot)),
          e.getValue().is(Blocks.SANDSTONE) ? Palette.WALL : "frame");
    w.change(
        id,
        s ->
            s.with(
                HOUSE,
                s.buildings().get(HOUSE)
                    .withFloors(List.of(0, FLOOR))
                    .withRepeats(Way.ACROSS, List.of(new Span(2, 2)))
                    .withRepeats(Way.UP, List.of(new Span(FLOOR, 2 * FLOOR - 1)))));
    w.save(id);
    return m;
  }

  @GameTest
  public void aPackCanBeMadeFromNothing(GameTestHelper t) throws IOException {
    Made m = make(t);
    Workshop again = m.open();
    again.look();
    t.assertTrue(m.pack(again).equals(m.pack(m.w)), "came back different");
    t.assertTrue(again.shown().unsavedPacks().isEmpty(), "changed just by standing up");
    t.assertTrue(
        m.pack(again).buildings().get(HOUSE).size().equals(new Vec3i(WIDE, 2 * FLOOR + 1, WIDE)),
        "building past the top didn't make it taller");
    m.stands(again);
    t.succeed();
  }

  @GameTest
  public void everythingSaidAboutABuildingIsInItsFile(GameTestHelper t) throws IOException {
    Building b =
        make(t).w.shown().packs().values().iterator().next().buildings().get(HOUSE)
            .withRepeats(Way.BACK, List.of(new Span(1, 1), new Span(3, 3)))
            .withMost(OptionalInt.of(9))
            .withFrequency(0);
    Path file = Files.createTempFile("building", ".nbt");
    b.write(file);
    Building read = Building.read(file, world(t).registryAccess().lookupOrThrow(Registries.BLOCK));
    t.assertTrue(read.equals(b), "changed on the way");
    t.assertTrue(read.shape().equals(b.shape()) && read.frequency() == 0, "grows differently");
    t.succeed();
  }

  @GameTest
  public void saveWritesOnlyWhatChanged(GameTestHelper t) throws IOException {
    Made m = make(t);
    Map<String, Integer> before = m.files();
    m.set(m.at(m.w, SHED), Blocks.BRICKS);
    m.w.label(List.of(m.at(m.w, SHED)), "trim");
    t.assertTrue(m.w.shown().unsaved().equals(Set.of(m.name(SHED))), "says " + m.w.shown().unsaved());
    t.assertTrue(m.files().equals(before), "the project changed before saving");
    m.w.save(m.id);
    Map<String, Integer> after = m.files();
    after.entrySet().removeIf(e -> e.getValue().equals(before.get(e.getKey())));
    t.assertTrue(
        after.keySet().equals(Set.of("structure/" + m.id + "/" + SHED + ".nbt")),
        "wrote " + after.keySet());
    Building again = m.pack(m.open()).buildings().get(SHED);
    t.assertTrue(again.blocks().get(BlockPos.ZERO).is(Blocks.BRICKS), "lost the block");
    t.assertTrue(again.label(BlockPos.ZERO).equals("trim"), "lost the label");
    t.succeed();
  }

  @GameTest
  public void unsavedWorkIsThereNextTime(GameTestHelper t) throws IOException {
    Made m = make(t);
    Map<String, Integer> before = m.files();
    m.w.label(List.of(m.labeled(m.w)), "");
    m.w.change(m.id, s -> s.with(SHED, null));
    PackState changed = m.pack(m.w);
    m.w.keep();
    Workshop next = m.open();
    t.assertTrue(m.pack(next).equals(changed), "came back different");
    t.assertTrue(next.shown().unsavedPacks().contains(m.id), "came back as saved");
    t.assertTrue(m.files().equals(before), "the project changed without saving");
    t.succeed();
  }

  @GameTest
  public void breakingABlockTakesItsLabelToo(GameTestHelper t) throws IOException {
    Made m = make(t);
    BlockPos at = m.labeled(m.w);
    m.set(at, Blocks.AIR);
    m.w.look();
    m.set(at, Blocks.BRICKS);
    m.w.look();
    BlockPos spot = at.subtract(m.at(m.w, HOUSE));
    t.assertTrue(m.pack(m.w).buildings().get(HOUSE).label(spot).isEmpty(), "the label stayed");
    t.succeed();
  }

  private static boolean mentions(PackState s, String label) {
    PackDraft d = s.draft();
    return d.labels().contains(label)
        || d.palettes().stream().anyMatch(p -> d.rows(p, Rows.LABELS).contains(label))
        || s.buildings().values().stream().anyMatch(x -> x.uses(label));
  }

  @GameTest
  public void renamingALabelRenamesItEverywhere(GameTestHelper t) throws IOException {
    Made m = make(t);
    PackState was = m.pack(m.w);
    PackState now = was.renameLabel("frame", "bones");
    t.assertTrue(!mentions(now, "frame"), "the old name is still somewhere");
    t.assertTrue(now.buildings().get(HOUSE).uses("bones"), "its blocks lost it");
    t.assertTrue(now.renameLabel("bones", "frame").equals(was), "something got lost");
    t.succeed();
  }

  @GameTest
  public void anotherLabelCanTakeOver(GameTestHelper t) throws IOException {
    Made m = make(t);
    PackState now = m.pack(m.w).removeLabel("frame", "trim");
    t.assertTrue(!mentions(now, "frame"), "it's still somewhere");
    t.assertTrue(now.buildings().get(HOUSE).uses("trim"), "nothing took over");
    t.succeed();
  }

  @GameTest
  public void undoAndRedoPutTheWorldBackToo(GameTestHelper t) throws IOException {
    Made m = make(t);
    Workshop w = m.open();
    PackState first = m.pack(w);
    m.set(m.labeled(w), Blocks.BRICKS);
    w.look();
    PackState second = m.pack(w);
    w.change(m.id, s -> s.with(HOUSE, s.buildings().get(HOUSE).resized(0, 0, 3, 0, 2)));
    PackState third = m.pack(w);
    for (PackState wanted : List.of(second, first)) {
      w.undo(m.id);
      t.assertTrue(m.pack(w).equals(wanted), "undo went somewhere else");
      m.stands(w);
    }
    t.assertTrue(w.shown().unsavedPacks().isEmpty(), "back at the start isn't unsaved");
    w.redo(m.id);
    w.redo(m.id);
    t.assertTrue(m.pack(w).equals(third), "redo went somewhere else");
    t.succeed();
  }

  @GameTest
  public void buildingPastAnEdgeMakesItBigger(GameTestHelper t) throws IOException {
    Made m = make(t);
    Building was = m.pack(m.w).buildings().get(HOUSE);
    BlockPos foot = m.at(m.w, HOUSE);
    // Several at once, to the left and behind, where making room moves everything it already had.
    for (int i = 1; i <= 3; i++) m.set(foot.offset(-i, 0, -1), Blocks.BRICKS);
    m.w.look();
    Building now = m.pack(m.w).buildings().get(HOUSE);
    t.assertTrue(now.size().equals(was.size().offset(3, 0, 1)), "is " + now.size());
    t.assertTrue(now.blocks().get(BlockPos.ZERO).is(Blocks.BRICKS), "lost the furthest block");
    was.blocks()
        .forEach(
            (p, b) ->
                t.assertTrue(b.equals(now.blocks().get(p.offset(3, 0, 1))), "lost the one at " + p));
    t.assertTrue(now.repeats(Way.ACROSS).equals(List.of(new Span(5, 5))), "repeats another part");
    m.stands(m.w);
    m.w.look();
    t.assertTrue(m.w.shown().unsaved().equals(Set.of(m.name(HOUSE))), "also changed another");
    t.succeed();
  }

  @GameTest
  public void newPacksAreFilesOnlyOnceSaved(GameTestHelper t) throws IOException {
    Made m = make(t);
    Map<String, Integer> before = m.files();
    PackState like = m.pack(m.w).edit(d -> d.rename("Second one"));
    String id = m.w.addPack(like);
    m.w.keep();
    t.assertTrue(m.files().equals(before), "the project changed without saving");
    Workshop w = m.open();
    t.assertTrue(w.shown().packs().get(id).equals(like), "it's gone the next time");
    w.change(id, s -> s.edit(d -> d.rename("Farms")));
    String saved = w.save(id);
    t.assertTrue(saved.equals("farms"), "its files aren't named after it: " + saved);
    t.assertTrue(!m.open().shown().packs().containsKey(id), "it's there under its old name too");
    t.assertTrue(
        m.open().shown().packs().get(saved).buildings().equals(like.buildings()),
        "saved something else");
    w.change(saved, s -> s.edit(d -> d.rename("Barns")));
    t.assertTrue(w.save(saved).equals(saved), "a saved pack's files moved");
    id = saved;
    w.removePack(id);
    t.assertTrue(m.files().equals(before), "left something behind");
    t.assertTrue(!m.open().shown().packs().containsKey(id), "came back");
    t.succeed();
  }

  @GameTest
  public void aYardFillsThePlotAndItsGateMeetsTheDoor(GameTestHelper t) throws IOException {
    Made m = make(t);
    int plot = 21;
    Map<BlockPos, BlockState> ring = new HashMap<>();
    BlockState fence = Blocks.SPRUCE_FENCE.defaultBlockState();
    for (int i = 0; i < WIDE; i++)
      for (int j = 0; j < WIDE; j++) {
        boolean edge = i == 0 || j == 0 || i == WIDE - 1 || j == WIDE - 1;
        ring.put(new BlockPos(i, 0, j), edge ? fence : Blocks.GRAVEL.defaultBlockState());
      }
    ring.put(new BlockPos(2, 0, WIDE - 1), Blocks.SPRUCE_FENCE_GATE.defaultBlockState());
    Building yard =
        new Building(new Vec3i(WIDE, 1, WIDE), 0, ring, Map.of(), new CompoundTag())
            .withRepeats(Way.ACROSS, List.of(new Span(1, 1), new Span(3, 3)))
            .withRepeats(Way.BACK, List.of(new Span(1, 1), new Span(3, 3)))
            .asYard(true);
    BlockPos foot = m.at(m.w, HOUSE);
    m.set(foot.offset(1, 1, WIDE - 1), Blocks.OAK_DOOR);
    for (int z = 1; z < WIDE - 1; z++)
      for (int x = 0; x < WIDE; x += WIDE - 1) m.set(foot.offset(x, 0, z), Blocks.OAK_PLANKS);
    m.w.look();
    m.w.change(m.id, s -> s.with("fence", yard));
    m.w.preview(m.id, new Wanted(plot, 2, "red", 0, 7), "", "");
    Workshop.Preview p = m.w.shown().preview();
    t.assertTrue(p.building().equals(HOUSE) && p.yard().equals("fence"), "got " + p);
    int front = plot - 1;
    int gate = -1;
    int door = -1;
    for (int x = 0; x < plot; x++) {
      BlockPos street = p.plot().at().offset(x, 0, front);
      t.assertTrue(!world(t).getBlockState(street).isAir(), "nothing at the edge at " + x);
      if (world(t).getBlockState(street).is(Blocks.SPRUCE_FENCE_GATE)) gate = x;
      for (int z = 0; z < plot; z++) {
        BlockState at = world(t).getBlockState(p.plot().at().offset(x, 1, z));
        if (at.is(Blocks.OAK_DOOR)) door = x;
      }
    }
    t.assertTrue(gate >= 0 && gate == door, "gate at " + gate + ", door at " + door);
    for (BlockPos at : p.place().box())
      t.assertTrue(!world(t).getBlockState(at).is(Blocks.GRAVEL), "the yard is in the building");

    // A palette may take the door away with age. The way in still leads to where it was.
    m.w.label(List.of(m.at(m.w, HOUSE).offset(1, 1, WIDE - 1)), "trim");
    List<Choice> gone = List.of(new Choice("air", 100));
    m.w.change(m.id, s -> s.edit(d -> d.setBlocks("Dark", Rows.LABELS, "trim", 0, gone)));
    m.w.preview(m.id, new Wanted(plot, 2, "red", 0, 7), "", "Dark");
    BlockPos corner = m.w.shown().preview().plot().at();
    t.assertTrue(
        world(t).getBlockState(corner.offset(gate, 0, front)).is(Blocks.SPRUCE_FENCE_GATE),
        "the gate moved when the door went");
    for (BlockPos at : m.w.shown().preview().place().box())
      t.assertTrue(!world(t).getBlockState(at).is(Blocks.OAK_DOOR), "the door is still there");
    t.succeed();
  }

  private static Map<BlockPos, CompoundTag> piece(
      Map<BlockPos, BlockState> drawn, int number, Block... of) {
    Map<BlockPos, CompoundTag> out = new HashMap<>();
    drawn.forEach(
        (p, s) -> {
          if (!List.of(of).contains(s.getBlock())) return;
          CompoundTag mark = new CompoundTag();
          mark.putInt(Building.PIECE, number);
          out.put(p, mark);
        });
    return out;
  }

  @GameTest
  public void blocksOfAYardBecomeOnePieceAndKeepTheirLabel(GameTestHelper t) throws IOException {
    Made m = make(t);
    BlockPos foot = m.at(m.w, HOUSE);
    BlockPos one = BlockPos.ZERO;
    BlockPos other = new BlockPos(WIDE - 1, 0, 0);
    m.w.label(List.of(foot.offset(one)), "trim");
    m.w.piece(List.of(foot.offset(one)), true);
    m.w.piece(List.of(foot.offset(other)), true);
    Building b = m.pack(m.w).buildings().get(HOUSE);
    t.assertTrue(b.piece(one).isPresent() && b.piece(other).isPresent(), "not marked");
    t.assertTrue(!b.piece(one).equals(b.piece(other)), "two pieces share a number");
    m.w.label(List.of(foot.offset(one)), "");
    b = m.pack(m.w).buildings().get(HOUSE);
    t.assertTrue(b.label(one).isEmpty() && b.piece(one).isPresent(), "the label took it along");
    m.w.piece(List.of(foot.offset(one)), false);
    b = m.pack(m.w).buildings().get(HOUSE);
    t.assertTrue(b.piece(one).isEmpty(), "still a piece");
    t.succeed();
  }

  @GameTest
  public void whatTheBuildingWouldCutIsLeftOutOfTheYard(GameTestHelper t) throws IOException {
    Made m = make(t);
    int plot = 21;
    m.set(m.at(m.w, HOUSE).offset(1, 1, WIDE - 1), Blocks.OAK_DOOR);
    m.w.look();
    // the house stands in the middle: one bed runs into it from the front, one stays clear behind it
    Map<BlockPos, BlockState> drawn = new HashMap<>();
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++) {
        drawn.put(new BlockPos(x, 0, z), Blocks.MOSS_BLOCK.defaultBlockState());
        if (x == 0 || z == 0 || x == plot - 1 || z == plot - 1)
          drawn.put(new BlockPos(x, 1, z), Blocks.OAK_FENCE.defaultBlockState());
      }
    for (int z = plot / 2; z < plot - 1; z++) {
      drawn.put(new BlockPos(plot / 2, 0, z), Blocks.PODZOL.defaultBlockState());
      drawn.put(new BlockPos(plot / 2, 1, z), Blocks.HAY_BLOCK.defaultBlockState());
    }
    // this one touches the bed, but nothing is in its way
    drawn.put(new BlockPos(plot / 2 + 1, 1, plot - 2), Blocks.PUMPKIN.defaultBlockState());
    drawn.put(new BlockPos(plot / 2, 1, 1), Blocks.MELON.defaultBlockState());
    Map<BlockPos, CompoundTag> pieces = piece(drawn, 1, Blocks.HAY_BLOCK, Blocks.PODZOL);
    pieces.putAll(piece(drawn, 2, Blocks.PUMPKIN));
    Building yard =
        new Building(new Vec3i(plot, 2, plot), 1, drawn, pieces, new CompoundTag())
            .asYard(true);
    m.w.change(m.id, s -> s.with("beds", yard));
    m.w.preview(m.id, new Wanted(plot, 2, "red", 0, 7), "", "");
    BlockPos at = m.w.shown().preview().plot().at().atY(Workshop.GROUND + 1);
    t.assertTrue(world(t).getBlockState(at.offset(plot / 2, 0, 1)).is(Blocks.MELON), "no melon");
    t.assertTrue(
        world(t).getBlockState(at.offset(plot / 2 + 1, 0, plot - 2)).is(Blocks.PUMPKIN),
        "what only touches the bed went with it");
    for (int z = 0; z < plot; z++)
      t.assertTrue(
          !world(t).getBlockState(at.offset(plot / 2, 0, z)).is(Blocks.HAY_BLOCK), "hay at " + z);
    t.assertTrue(
        world(t).getBlockState(at.offset(plot / 2, 0, plot - 1)).is(Blocks.OAK_FENCE), "no fence");
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++)
        t.assertTrue(
            world(t).getBlockState(at.offset(x, -1, z)).is(Blocks.MOSS_BLOCK),
            "the ground is wrong at " + x + " " + z);
    t.succeed();
  }

  @GameTest
  public void aYardMayRiseAndSink(GameTestHelper t) throws IOException {
    Made m = make(t);
    int plot = 21;
    int deep = 3;
    int high = 4;
    // a bank along the back that runs into the building, and a hollow in a front corner
    Map<BlockPos, BlockState> drawn = new HashMap<>();
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++) {
        boolean hollow = x < 3 && z > plot - 4;
        int top = z < plot / 2 ? deep + high : hollow ? 1 : deep;
        for (int y = 0; y < Math.max(top, deep); y++)
          drawn.put(
              new BlockPos(x, y, z),
              (y < top ? Blocks.MOSS_BLOCK : Blocks.AIR).defaultBlockState());
      }
    Building yard =
        new Building(new Vec3i(plot, deep + high, plot), deep, drawn, Map.of(), new CompoundTag())
            .asYard(true);
    m.w.change(m.id, s -> s.with("banks", yard));
    m.w.preview(m.id, new Wanted(plot, 2, "red", 0, 7), "", "");
    BlockPos at = m.w.shown().preview().plot().at().atY(Workshop.GROUND);
    for (int x = 0; x < plot; x++)
      t.assertTrue(
          world(t).getBlockState(at.offset(x, high, 0)).is(Blocks.MOSS_BLOCK), "no bank at " + x);
    BlockPos hollow = at.offset(1, 0, plot - 2);
    t.assertTrue(world(t).getBlockState(hollow).isAir(), "the hollow is filled in");
    t.assertTrue(world(t).getBlockState(hollow.below()).isAir(), "the hollow is too shallow");
    t.assertTrue(
        world(t).getBlockState(hollow.below(2)).is(Blocks.MOSS_BLOCK), "the hollow has no floor");
    t.succeed();
  }

  /**
   * A closed box of planks with this many rows below the street, on a plot where a hill or a pit
   * takes up all of the middle.
   */
  private static BlockPos boxOn(GameTestHelper t, int below, int from, int to)
      throws IOException {
    Made m = make(t);
    int plot = 21;
    int wide = 7;
    Map<BlockPos, BlockState> box = new HashMap<>();
    for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, wide - 1, 4, wide - 1)) {
      boolean shell =
          p.getX() % (wide - 1) == 0 || p.getZ() % (wide - 1) == 0 || p.getY() % 4 == 0;
      // what is dug out below the street is kept as air, the way the editor saves it
      if (shell || p.getY() < below)
        box.put(p.immutable(), (shell ? Blocks.OAK_PLANKS : Blocks.AIR).defaultBlockState());
    }
    Building house =
        new Building(new Vec3i(wide, 5, wide), below, box, Map.of(), new CompoundTag())
            .withFloors(List.of(1));
    Map<BlockPos, BlockState> drawn = new HashMap<>();
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++) {
        boolean middle = Math.min(x, z) > 3 && Math.max(x, z) < plot - 4;
        for (int y = 0; y < 8 + Math.max(0, to); y++) {
          boolean soil = y < 8 ? !(middle && y >= 8 + from) : middle && y < 8 + to;
          if (soil || y < 8)
            drawn.put(
                new BlockPos(x, y, z),
                (soil ? Blocks.MOSS_BLOCK : Blocks.AIR).defaultBlockState());
        }
      }
    Building yard =
        new Building(
                new Vec3i(plot, 8 + Math.max(0, to), plot), 8, drawn, Map.of(), new CompoundTag())
            .asYard(true);
    m.w.change(m.id, s -> s.with("box", house).with("land", yard));
    m.w.preview(m.id, new Wanted(plot, 1, "red", 0, 7), "box", "");
    Workshop.Preview p = m.w.shown().preview();
    t.assertTrue(p != null && p.yard().equals("land"), "got " + p);
    BlockPos at = p.plot().at().atY(Workshop.GROUND + 1).offset(plot / 2, 0, plot / 2);
    int planks = 0;
    for (BlockPos b : p.plot().box()) if (world(t).getBlockState(b).is(Blocks.OAK_PLANKS)) planks++;
    long whole = box.values().stream().filter(s -> s.is(Blocks.OAK_PLANKS)).count();
    t.assertTrue(planks == whole, planks + " planks of " + whole);
    for (int y = 1; y < 4; y++)
      t.assertTrue(
          world(t).getBlockState(at.above(y - below)).isAir(), "the room is filled at " + y);
    return at;
  }

  @GameTest
  public void groundThatWearsAwayShowsTheYardBelow(GameTestHelper t) throws IOException {
    Made m = make(t);
    int plot = 21;
    BlockPos step = m.at(m.w, HOUSE).offset(2, -1, WIDE);
    m.set(step, Blocks.PACKED_MUD);
    m.w.look();
    Map<BlockPos, BlockState> drawn = new HashMap<>();
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++)
        drawn.put(new BlockPos(x, 0, z), Blocks.MOSS_BLOCK.defaultBlockState());
    Building yard =
        new Building(new Vec3i(plot, 1, plot), 1, drawn, Map.of(), new CompoundTag()).asYard(true);
    m.w.change(m.id, s -> s.with("lawn", yard));
    m.w.label(List.of(m.at(m.w, HOUSE).offset(2, 0, WIDE)), "trim");
    List<Choice> gone = List.of(new Choice("air", 100));
    m.w.change(m.id, s -> s.edit(d -> d.setBlocks("Dark", Rows.LABELS, "trim", 100, gone)));
    for (int age : new int[] {0, 100}) {
      m.w.preview(m.id, new Wanted(plot, 2, "red", age, 7), "", "Dark");
      BlockPos at = m.w.shown().preview().plot().at().atY(Workshop.GROUND);
      int mud = 0;
      for (int x = 0; x < plot; x++)
        for (int z = 0; z < plot; z++) {
          BlockState ground = world(t).getBlockState(at.offset(x, 0, z));
          if (ground.is(Blocks.PACKED_MUD)) mud++;
          else t.assertTrue(ground.is(Blocks.MOSS_BLOCK), "a hole at " + x + " " + z + ", age " + age);
        }
      t.assertTrue(mud > 0 == (age == 0), mud + " spots of its own ground at age " + age);
    }
    t.succeed();
  }

  @GameTest
  public void anyBlockCanBeTheWayIn(GameTestHelper t) throws IOException {
    Made m = make(t);
    int plot = 21;
    // no door and no gate: a hatch left of the middle of the house, and a lamp in the hedge
    m.set(m.at(m.w, HOUSE).offset(1, 1, WIDE - 1), Blocks.OAK_TRAPDOOR);
    m.w.look();
    Map<BlockPos, BlockState> drawn = new HashMap<>();
    for (int x = 0; x < 3; x++)
      for (int z = 0; z < 2; z++) drawn.put(new BlockPos(x, 0, z), Blocks.MOSS_BLOCK.defaultBlockState());
    BlockPos lamp = new BlockPos(1, 0, 1);
    drawn.put(lamp, Blocks.GLOWSTONE.defaultBlockState());
    CompoundTag in = new CompoundTag();
    in.putBoolean(Building.WAY_IN, true);
    Building yard =
        new Building(new Vec3i(3, 1, 2), 1, drawn, Map.of(lamp, in), new CompoundTag())
            .withRepeats(Way.ACROSS, List.of(new Span(0, 0), new Span(2, 2)))
            .withRepeats(Way.BACK, List.of(new Span(0, 0)))
            .asYard(true);
    m.w.change(m.id, s -> s.with("hedge", yard));
    m.w.wayIn(List.of(m.at(m.w, HOUSE).offset(1, 1, WIDE - 1)), true);
    m.w.preview(m.id, new Wanted(plot, 2, "red", 0, 7), "", "");
    Workshop.Preview p = m.w.shown().preview();
    BlockPos corner = p.plot().at().atY(Workshop.GROUND);
    List<Integer> hatches = new ArrayList<>();
    List<Integer> lamps = new ArrayList<>();
    for (int x = 0; x < plot; x++) {
      if (world(t).getBlockState(corner.offset(x, 0, plot - 1)).is(Blocks.GLOWSTONE)) lamps.add(x);
      for (int z = 0; z < plot; z++)
        if (world(t).getBlockState(corner.offset(x, 2, z)).is(Blocks.OAK_TRAPDOOR)) hatches.add(x);
    }
    t.assertTrue(!hatches.contains(plot / 2), "it needs a way in that isn't in the middle");
    t.assertTrue(lamps.equals(hatches), "way in at " + hatches + ", the yard's at " + lamps);
    t.succeed();
  }

  @GameTest
  public void aHouseMayFloatOverAPit(GameTestHelper t) throws IOException {
    BlockPos at = boxOn(t, -3, -4, 0);
    for (int y = -4; y < 3; y++)
      t.assertTrue(world(t).getBlockState(at.above(y)).isAir(), "something is under it at " + y);
    t.assertTrue(world(t).getBlockState(at.above(-5)).is(Blocks.MOSS_BLOCK), "the pit is bottomless");
    t.succeed();
  }

  @GameTest
  public void aHouseMayBeDugIntoAHill(GameTestHelper t) throws IOException {
    BlockPos at = boxOn(t, 0, 0, 7);
    for (int y = 5; y < 7; y++)
      t.assertTrue(
          world(t).getBlockState(at.above(y)).is(Blocks.MOSS_BLOCK), "no hill on the roof at " + y);
    t.succeed();
  }

  @GameTest
  public void aHouseMayFloatInsideAHill(GameTestHelper t) throws IOException {
    BlockPos at = boxOn(t, -2, 0, 9);
    t.assertTrue(world(t).getBlockState(at.above(1)).is(Blocks.MOSS_BLOCK), "no soil under it");
    t.assertTrue(world(t).getBlockState(at.above(8)).is(Blocks.MOSS_BLOCK), "no soil over it");
    t.succeed();
  }

  @GameTest
  public void aHouseMayBeUnderTheStreet(GameTestHelper t) throws IOException {
    BlockPos at = boxOn(t, 5, 0, 0);
    t.assertTrue(world(t).getBlockState(at.below()).is(Blocks.OAK_PLANKS), "no roof at the street");
    t.succeed();
  }

  @GameTest
  public void nothingFromTheYardStandsOnTheBuildingsOwnGround(GameTestHelper t)
      throws IOException {
    Made m = make(t);
    int plot = 21;
    BlockPos house = m.at(m.w, HOUSE);
    for (int z = WIDE; z < WIDE + 2; z++) m.set(house.offset(2, -1, z), Blocks.PACKED_MUD);
    m.w.look();
    // every other spot has something of its own, so one of two spots in a row always does
    Map<BlockPos, BlockState> drawn = new HashMap<>();
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++) {
        drawn.put(new BlockPos(x, 0, z), Blocks.MOSS_BLOCK.defaultBlockState());
        if ((x + z) % 2 == 0)
          drawn.put(new BlockPos(x, 1, z), Blocks.MELON.defaultBlockState());
      }
    Building yard =
        new Building(new Vec3i(plot, 2, plot), 1, drawn, Map.of(), new CompoundTag())
            .asYard(true);
    m.w.change(m.id, s -> s.with("melons", yard));
    m.w.preview(m.id, new Wanted(plot, 2, "red", 0, 7), "", "");
    BlockPos at = m.w.shown().preview().plot().at().atY(Workshop.GROUND);
    int path = 0;
    int melons = 0;
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++) {
        boolean melon = world(t).getBlockState(at.offset(x, 1, z)).is(Blocks.MELON);
        if (melon) melons++;
        if (!world(t).getBlockState(at.offset(x, 0, z)).is(Blocks.PACKED_MUD)) continue;
        path++;
        t.assertTrue(!melon, "a melon stands on the path at " + x + " " + z);
      }
    t.assertTrue(path > 0, "no path at all");
    t.assertTrue(melons > 0, "no melons at all");
    t.succeed();
  }

  @GameTest
  public void nothingOnTheEdgeIsLeftHangingFromALeftOutPiece(GameTestHelper t)
      throws IOException {
    Made m = make(t);
    int plot = 21;
    Map<BlockPos, BlockState> drawn = new HashMap<>();
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++)
        drawn.put(new BlockPos(x, 0, z), Blocks.MOSS_BLOCK.defaultBlockState());
    // a beam on one post, from over the edge right into the building
    int middle = plot / 2;
    for (int y = 1; y < 3; y++)
      drawn.put(new BlockPos(middle, y, plot - 2), Blocks.MELON.defaultBlockState());
    for (int z = middle; z < plot; z++)
      drawn.put(new BlockPos(middle, 3, z), Blocks.MELON.defaultBlockState());
    // and a post that stands on the edge by itself
    for (int y = 1; y < 4; y++)
      drawn.put(new BlockPos(2, y, plot - 1), Blocks.PUMPKIN.defaultBlockState());
    Building yard =
        new Building(
                new Vec3i(plot, 4, plot), 1, drawn, piece(drawn, 1, Blocks.MELON), new CompoundTag())
            .asYard(true);
    m.w.change(m.id, s -> s.with("beam", yard));
    m.w.preview(m.id, new Wanted(plot, 2, "red", 0, 7), "", "");
    BlockPos at = m.w.shown().preview().plot().at().atY(Workshop.GROUND);
    int post = 0;
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++)
        for (int y = 1; y < 4; y++) {
          BlockState s = world(t).getBlockState(at.offset(x, y, z));
          t.assertTrue(!s.is(Blocks.MELON), "part of the beam is left at " + x + " " + y + " " + z);
          if (s.is(Blocks.PUMPKIN)) post++;
        }
    t.assertTrue(post == 3, "the post on the edge should stay, found " + post);
    t.succeed();
  }

  @GameTest
  public void whatAgeLeavesHangingGoesToo(GameTestHelper t) throws IOException {
    Made m = make(t);
    BlockPos foot = m.at(m.w, HOUSE);
    // a melon on an arm out of the front wall, and one that hung in the air from the start
    m.set(foot.offset(1, 2, WIDE), Blocks.HAY_BLOCK);
    m.set(foot.offset(1, 2, WIDE + 1), Blocks.MELON);
    m.set(foot.offset(3, 2, 2), Blocks.PUMPKIN);
    m.w.look();
    m.w.label(List.of(m.at(m.w, HOUSE).offset(1, 2, WIDE)), "trim");
    Wanted file = new Wanted(21, 2, "red", 0, 7);
    m.w.preview(m.id, file, "", "Dark");
    t.assertTrue(count(m, Blocks.MELON) == 1, "the arm should hold it");
    List<Choice> gone = List.of(new Choice("air", 100));
    m.w.change(m.id, s -> s.edit(d -> d.setBlocks("Dark", Rows.LABELS, "trim", 0, gone)));
    m.w.preview(m.id, file, "", "Dark");
    t.assertTrue(count(m, Blocks.MELON) == 0, "nothing holds it any more");
    t.assertTrue(count(m, Blocks.PUMPKIN) > 0, "it was built hanging, so it stays");
    t.succeed();
  }

  private static int count(Made m, Block kind) {
    int n = 0;
    for (BlockPos p : m.w.shown().preview().place().box())
      if (world(m.t).getBlockState(p).is(kind)) n++;
    return n;
  }

  @GameTest
  public void bothHalvesOfADoorChangeTogether(GameTestHelper t) throws IOException {
    Made m = make(t);
    int plot = 21;
    Map<BlockPos, BlockState> drawn = new HashMap<>();
    Map<BlockPos, CompoundTag> labels = new HashMap<>();
    CompoundTag frame = new CompoundTag();
    frame.putString(Building.LABEL, "frame");
    for (int x = 0; x < plot; x++)
      for (int z = 0; z < plot; z++) {
        drawn.put(new BlockPos(x, 0, z), Blocks.MOSS_BLOCK.defaultBlockState());
        if ((x + z) % 2 == 0) continue;
        BlockState door = Blocks.OAK_DOOR.defaultBlockState();
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
          BlockPos p = new BlockPos(x, half == DoubleBlockHalf.LOWER ? 1 : 2, z);
          drawn.put(p, door.setValue(DoorBlock.HALF, half));
          labels.put(p, frame);
        }
      }
    Building yard =
        new Building(new Vec3i(plot, 3, plot), 1, drawn, labels, new CompoundTag())
            .asYard(true);
    List<Choice> either = List.of(new Choice("birch_door", 50), new Choice("air", 50));
    m.w.change(
        m.id,
        s -> s.with("doors", yard).edit(d -> d.setBlocks("Dark", Rows.LABELS, "frame", 0, either)));
    m.w.preview(m.id, new Wanted(plot, 2, "red", 0, 7), "", "Dark");
    BlockPos at = m.w.shown().preview().plot().at().atY(Workshop.GROUND);
    Set<Boolean> seen = new HashSet<>();
    for (int z : new int[] {0, plot - 1})
      for (int x = 1 - z % 2; x < plot; x += 2) {
        boolean lower = world(t).getBlockState(at.offset(x, 1, z)).is(Blocks.BIRCH_DOOR);
        boolean upper = world(t).getBlockState(at.offset(x, 2, z)).is(Blocks.BIRCH_DOOR);
        t.assertTrue(lower == upper, "half a door at " + x + " " + z);
        seen.add(lower);
      }
    t.assertTrue(seen.size() == 2, "some doors should stay and some go");
    t.succeed();
  }

  @GameTest
  public void rowsBelowTheStreetReplaceTheGround(GameTestHelper t) throws IOException {
    Made m = make(t);
    int plot = 21;
    m.set(m.at(m.w, HOUSE).offset(1, 1, WIDE - 1), Blocks.OAK_DOOR);
    m.w.look();
    BlockState path = Blocks.PACKED_MUD.defaultBlockState();
    Map<BlockPos, BlockState> strip = new HashMap<>();
    for (int z = 0; z < WIDE; z++) strip.put(new BlockPos(2, 0, z), path);
    for (int x : new int[] {0, 4})
      strip.put(new BlockPos(x, 1, WIDE - 1), Blocks.SPRUCE_FENCE_GATE.defaultBlockState());
    Building yard =
        new Building(new Vec3i(WIDE, 2, WIDE), 1, strip, Map.of(), new CompoundTag())
            .withRepeats(Way.ACROSS, List.of(new Span(1, 1), new Span(3, 3)))
            .withRepeats(Way.BACK, List.of(new Span(1, 1), new Span(3, 3)))
            .asYard(true);
    m.w.change(m.id, s -> s.with("path", yard));
    BlockPos at = m.at(m.w, "path");
    t.assertTrue(at.getY() == Workshop.GROUND, "stands at " + at);
    m.stands(m.w);
    m.w.look();
    t.assertTrue(
        m.pack(m.w).buildings().get("path").blocks().equals(yard.blocks()),
        "the ground around it became part of it");
    m.w.change(m.id, s -> s.with("path", null));
    t.assertTrue(world(t).getBlockState(at.offset(2, 0, 0)).is(Ground.BLOCK), "left a hole");
    m.w.change(m.id, s -> s.with("path", yard));

    m.w.preview(m.id, new Wanted(plot, 2, "red", 0, 7), "", "");
    Workshop.Preview p = m.w.shown().preview();
    int door = 1;
    for (int x = 0; x < plot; x++)
      t.assertTrue(
          world(t).getBlockState(p.plot().at().atY(Workshop.GROUND).offset(x, 0, plot - 1))
              .is(x == door ? Blocks.PACKED_MUD : Ground.BLOCK),
          "the ground is wrong at " + x);
    t.assertTrue(p.place().at().getY() == Workshop.GROUND + 1, "the house sank too");
    m.w.preview(m.id, new Wanted(WIDE - 2, 1, "red", 0, 7), "", "");
    t.assertTrue(
        world(t).getBlockState(p.plot().at().atY(Workshop.GROUND).offset(door, 0, plot - 1))
            .is(Ground.BLOCK),
        "the last path is still there");
    t.succeed();
  }

  @GameTest
  public void whatIsDugIsPartOfTheBuilding(GameTestHelper t) throws IOException {
    Made m = make(t);
    BlockPos at = m.at(m.w, HOUSE);
    Building was = m.pack(m.w).buildings().get(HOUSE);
    int deep = 3;
    m.set(at.offset(2, -1, 2), Blocks.AIR);
    m.w.look();
    t.assertTrue(m.pack(m.w).buildings().get(HOUSE).equals(was), "a hole with nothing in it counts");
    List<BlockPos> built = new ArrayList<>();
    for (int down = 1; down <= deep; down++) built.add(at.offset(1, -down, 2));
    built.add(at.offset(2, -deep, 2));
    built.forEach(q -> m.set(q, Blocks.BRICKS));
    m.w.look();
    Building dug = m.pack(m.w).buildings().get(HOUSE);
    t.assertTrue(dug.ground() == deep, "goes down " + dug.ground());
    t.assertTrue(dug.floors().size() == was.floors().size(), "a basement became a floor");
    long bricks = dug.blocks().values().stream().filter(b -> b.is(Blocks.BRICKS)).count();
    t.assertTrue(bricks == built.size(), "has " + bricks + " of what was built");
    t.assertTrue(
        dug.blocks().size() == was.blocks().size() + built.size() + deep - 1,
        "more than the room above the bottom is dug out");
    t.assertTrue(m.at(m.w, HOUSE).equals(at.below(deep)), "the house moved");
    m.stands(m.w);

    m.w.preview(m.id, new Wanted(9, 2, "red", 0, 7), HOUSE, "");
    Workshop.Place p = m.w.shown().preview().place();
    t.assertTrue(p.at().getY() == Workshop.GROUND + 1 - deep, "stands at " + p.at());
    t.assertTrue(world(t).getBlockState(p.at().offset(2, 0, 2)).is(Blocks.BRICKS), "no bottom");
    t.assertTrue(world(t).getBlockState(p.at().offset(2, 1, 2)).isAir(), "it isn't hollow");

    built.forEach(q -> m.set(q, Blocks.AIR));
    m.w.look();
    t.assertTrue(m.pack(m.w).buildings().get(HOUSE).equals(was), "taking it away isn't the way back");
    t.succeed();
  }

  @GameTest
  public void previewIsTheBuildingAFileGets(GameTestHelper t) throws IOException {
    Made m = make(t);
    PackState before = m.pack(m.w);
    m.w.preview(m.id, new Wanted(9, 5, "red", 0, 7), "", "");
    Workshop.Preview p = m.w.shown().preview();
    t.assertTrue(p != null && p.building().equals(HOUSE), "the shed has no floors to use");
    t.assertTrue(p.palette().equals("Dark"), "got no palette");
    t.assertTrue(p.place().size().equals(new Vec3i(9, 5 * FLOOR + 1, WIDE)), "" + p.place().size());
    int wool = 0;
    for (BlockPos at : p.place().box()) {
      BlockState b = world(t).getBlockState(at);
      t.assertTrue(!b.is(Blocks.SANDSTONE) && !b.is(Blocks.OAK_PLANKS), "a label wasn't used");
      if (b.is(Blocks.BRICKS)) wool++;
    }
    t.assertTrue(wool == 9 * 2 * 5 * (FLOOR - 1), "has " + wool + " walls");
    BlockState roof = world(t).getBlockState(p.place().at().offset(0, 5 * FLOOR, 0));
    t.assertTrue(
        roof.is(Blocks.STONE_BRICK_STAIRS)
            && roof.getValue(StairBlock.FACING)
                == Blocks.OAK_STAIRS.defaultBlockState().getValue(StairBlock.FACING),
        "stairs became " + roof);
    t.assertTrue(m.pack(m.w).equals(before), "looking changed the pack");
    m.w.preview(m.id, new Wanted(WIDE - 2, 1, "red", 0, 7), "", "");
    t.assertTrue(m.w.shown().preview() == null, "nothing here is this narrow");
    for (BlockPos at : p.place().box())
      t.assertTrue(world(t).getBlockState(at).isAir(), "the last one is still there");
    t.succeed();
  }
}
