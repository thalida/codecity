package io.codecity.editor;

import io.codecity.core.pack.PackDraft;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** Works on a copy of the project's packs, so a test can never change the real ones. */
public final class WorkshopGameTest {
  private static final String PACK = "medieval";
  private static final String TILE = "timber_wall/beam";
  private static final Workshop.Name NAME = new Workshop.Name(PACK, TILE);

  private record Copy(Path packs, Path drafts) {
    Workshop open(GameTestHelper t) throws IOException {
      return new Workshop(world(t), packs, drafts);
    }

    /** Every file with what is in it. */
    Map<String, Integer> files() throws IOException {
      Map<String, Integer> out = new TreeMap<>();
      try (Stream<Path> all = Files.walk(packs)) {
        for (Path f : all.filter(Files::isRegularFile).toList())
          out.put(packs.relativize(f).toString(), java.util.Arrays.hashCode(Files.readAllBytes(f)));
      }
      return out;
    }
  }

  private static Copy copy() throws IOException {
    Path to = Files.createTempDirectory("codecity-editor");
    Path from = EditorMod.project();
    try (Stream<Path> all = Files.walk(from)) {
      for (Path f : all.toList()) {
        Path at = to.resolve("packs").resolve(from.relativize(f).toString());
        if (Files.isDirectory(f)) Files.createDirectories(at);
        else Files.copy(f, at);
      }
    }
    return new Copy(to.resolve("packs"), to.resolve("drafts"));
  }

  private static ServerLevel world(GameTestHelper t) {
    return t.getLevel().getServer().overworld();
  }

  private static PackState pack(Workshop w) {
    return w.shown().packs().get(PACK);
  }

  private static Tile tile(Workshop w) {
    return pack(w).tiles().get(TILE);
  }

  private static BlockPos at(Workshop w) {
    return w.shown().places().get(NAME).at();
  }

  private static BlockPos labeled(Workshop w) {
    return tile(w).marks().entrySet().stream()
        .filter(e -> e.getValue().contains(Tile.LABEL))
        .findFirst()
        .orElseThrow()
        .getKey()
        .offset(at(w));
  }

  private static boolean stands(GameTestHelper t, Workshop w, Workshop.Name n) {
    Tile tile = w.shown().tile(n);
    BlockPos at = w.shown().places().get(n).at();
    return tile.blocks().entrySet().stream()
        .allMatch(
            e ->
                world(t)
                    .getBlockState(e.getKey().offset(at))
                    .is(e.getValue().getBlock()));
  }

  @GameTest
  public void everyTileStandsAsSaved(GameTestHelper t) throws IOException {
    Workshop w = copy().open(t);
    w.look();
    t.assertTrue(!w.shown().places().isEmpty(), "no tiles");
    t.assertTrue(
        w.shown().unsaved().isEmpty(), "changed just by standing up: " + w.shown().unsaved());
    for (Workshop.Name n : w.shown().places().keySet())
      t.assertTrue(stands(t, w, n), n + " isn't in the world");
    t.succeed();
  }

  @GameTest
  public void everyPieceReadsTheSameAfterWriting(GameTestHelper t) throws IOException {
    var all = t.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
    PackState pack = pack(copy().open(t));
    Path file = Files.createTempFile("tile", ".nbt");
    for (var e : pack.tiles().entrySet()) {
      e.getValue().write(file);
      t.assertTrue(Tile.read(file, all).equals(e.getValue()), e.getKey() + " changed on the way");
    }
    for (var e : pack.layouts().entrySet()) {
      Layout l = Layout.of(e.getValue());
      t.assertTrue(!l.spots().isEmpty(), e.getKey() + " has nothing on it");
      t.assertTrue(Layout.of(l.write()).equals(l), e.getKey() + " changed on the way");
    }
    t.succeed();
  }

  @GameTest
  public void saveWritesOnlyWhatChanged(GameTestHelper t) throws IOException {
    Copy copy = copy();
    Workshop w = copy.open(t);
    Map<String, Integer> before = copy.files();
    BlockPos at = labeled(w);
    BlockPos spot = at.subtract(at(w));
    String other = pack(w).draft().labels().getLast();
    world(t).setBlockAndUpdate(at, Blocks.BRICKS.defaultBlockState());
    w.label(List.of(at), other);
    t.assertTrue(w.shown().unsaved().equals(Set.of(NAME)), "says " + w.shown().unsaved());
    t.assertTrue(copy.files().equals(before), "the project changed before saving");
    w.save(PACK);
    Map<String, Integer> after = copy.files();
    after.entrySet().removeIf(e -> e.getValue().equals(before.get(e.getKey())));
    t.assertTrue(
        after.keySet().equals(Set.of("structure/medieval/" + TILE + ".nbt")),
        "wrote " + after.keySet());
    Tile again = tile(copy.open(t));
    t.assertTrue(again.blocks().get(spot).is(Blocks.BRICKS), "lost the block");
    t.assertTrue(
        again.marks().get(spot).getStringOr(Tile.LABEL, "").equals(other), "lost the label");
    t.succeed();
  }

  @GameTest
  public void unsavedWorkIsThereNextTime(GameTestHelper t) throws IOException {
    Copy copy = copy();
    Map<String, Integer> before = copy.files();
    Workshop w = copy.open(t);
    w.label(List.of(labeled(w)), "");
    w.change(PACK, s -> s.with("timber_wall/post", null).withLayout("shape_hall", null));
    PackState changed = pack(w);
    w.keep();
    Workshop next = copy.open(t);
    t.assertTrue(pack(next).equals(changed), "came back different");
    t.assertTrue(next.shown().unsavedPacks().contains(PACK), "came back as saved");
    t.assertTrue(copy.files().equals(before), "the project changed without saving");
    t.succeed();
  }

  @GameTest
  public void breakingABlockTakesItsLabelToo(GameTestHelper t) throws IOException {
    Workshop w = copy().open(t);
    BlockPos at = labeled(w);
    world(t).setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
    w.look();
    world(t).setBlockAndUpdate(at, Blocks.BRICKS.defaultBlockState());
    w.look();
    t.assertTrue(!tile(w).marks().containsKey(at.subtract(at(w))), "the label stayed");
    t.succeed();
  }

  private static boolean mentions(PackState s, String label) {
    PackDraft d = s.draft();
    return d.labels().contains(label)
        || d.palettes().stream()
            .anyMatch(p -> d.rows(p, PackDraft.Rows.LABELS).contains(label))
        || s.tiles().values().stream().anyMatch(x -> x.uses(label))
        || s.layouts().values().stream().anyMatch(l -> PackState.uses(l, label));
  }

  @GameTest
  public void renamingALabelRenamesItEverywhere(GameTestHelper t) throws IOException {
    Workshop w = copy().open(t);
    PackState was = pack(w);
    for (String label : was.draft().labels()) {
      PackState now = was.renameLabel(label, "something else");
      t.assertTrue(!mentions(now, label), label + " is still somewhere");
      PackState back = now.renameLabel("something else", label);
      t.assertTrue(back.tiles().equals(was.tiles()), label + " lost something in the tiles");
      t.assertTrue(back.layouts().equals(was.layouts()), label + " lost something in the layouts");
      t.assertTrue(back.pack().equals(was.pack()), label + " lost something in the palettes");
    }
    t.succeed();
  }

  @GameTest
  public void anotherLabelCanTakeOver(GameTestHelper t) throws IOException {
    PackState was = pack(copy().open(t));
    List<String> labels = was.draft().labels();
    for (String label : labels) {
      String other = label.equals(labels.getFirst()) ? labels.getLast() : labels.getFirst();
      PackState now = was.removeLabel(label, other);
      t.assertTrue(!mentions(now, label), label + " is still somewhere");
      was.tiles()
          .forEach(
              (n, x) ->
                  t.assertTrue(
                      !x.uses(label) || now.tiles().get(n).uses(other), n + " has neither"));
    }
    t.succeed();
  }

  @GameTest
  public void undoAndRedoPutTheWorldBackToo(GameTestHelper t) throws IOException {
    Workshop w = copy().open(t);
    PackState first = pack(w);
    world(t).setBlockAndUpdate(labeled(w), Blocks.BRICKS.defaultBlockState());
    w.look();
    PackState second = pack(w);
    w.change(PACK, s -> s.with(TILE, s.tiles().get(TILE).resized(0, 0, 3, 0, 2)));
    PackState third = pack(w);
    for (PackState wanted : List.of(second, first)) {
      w.undo(PACK);
      t.assertTrue(pack(w).equals(wanted), "undo went somewhere else");
      for (Workshop.Name n : w.shown().places().keySet())
        t.assertTrue(stands(t, w, n), n + " isn't in the world after undo");
    }
    t.assertTrue(w.shown().unsavedPacks().isEmpty(), "back at the start isn't unsaved");
    w.redo(PACK);
    w.redo(PACK);
    t.assertTrue(pack(w).equals(third), "redo went somewhere else");
    t.succeed();
  }

  @GameTest
  public void buildingPastAnEdgeMakesTheTileBigger(GameTestHelper t) throws IOException {
    Workshop w = copy().open(t);
    Tile was = tile(w);
    // Behind and to the left, where making room moves everything the tile already had.
    BlockPos past = at(w).offset(-1, 0, -1);
    world(t).setBlockAndUpdate(past, Blocks.BRICKS.defaultBlockState());
    w.look();
    Tile now = tile(w);
    t.assertTrue(now.size().equals(was.size().offset(1, 0, 1)), "is " + now.size());
    t.assertTrue(now.blocks().get(BlockPos.ZERO).is(Blocks.BRICKS), "lost the new block");
    was.blocks()
        .forEach(
            (p, b) ->
                t.assertTrue(b.equals(now.blocks().get(p.offset(1, 0, 1))), "lost the one at " + p));
    for (Workshop.Name n : w.shown().places().keySet())
      t.assertTrue(stands(t, w, n), n + " isn't in the world");
    w.look();
    t.assertTrue(w.shown().unsaved().equals(Set.of(NAME)), "also changed " + w.shown().unsaved());
    t.succeed();
  }

  @GameTest
  public void newPacksAreFilesOnlyOnceSaved(GameTestHelper t) throws IOException {
    Copy copy = copy();
    Map<String, Integer> before = copy.files();
    Workshop w = copy.open(t);
    PackState like = pack(w).edit(d -> d.rename("Second one"));
    String id = w.addPack(like);
    w.keep();
    t.assertTrue(copy.files().equals(before), "the project changed without saving");
    w = copy.open(t);
    t.assertTrue(w.shown().packs().get(id).equals(like), "it's gone the next time");
    w.save(id);
    t.assertTrue(copy.open(t).shown().packs().get(id).equals(like), "saved something else");
    w.removePack(id);
    t.assertTrue(copy.files().equals(before), "left something behind");
    t.assertTrue(!copy.open(t).shown().packs().containsKey(id), "came back");
    t.succeed();
  }
}
