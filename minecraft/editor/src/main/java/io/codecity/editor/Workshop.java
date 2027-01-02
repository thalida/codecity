package io.codecity.editor;

import io.codecity.core.amount.Amount;
import io.codecity.core.facts.Facts;
import io.codecity.core.facts.RepoPath;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.Timeline;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Trees;
import io.codecity.core.scan.Author;
import io.codecity.core.scan.Commit;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.mod.CityForest;
import io.codecity.mod.CityPictures;
import io.codecity.mod.NamedBlocks;
import io.codecity.mod.pack.Builder;
import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.Building.Use;
import io.codecity.mod.pack.BuildingPack;
import io.codecity.mod.pack.BuildingPack.Made;
import io.codecity.mod.pack.BuildingPack.Wanted;
import io.codecity.mod.pack.Hung;
import io.codecity.mod.pack.Materials;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Month;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Every building of every pack in the project, standing in one world as real blocks. The world is where
 * buildings are changed; the project's files change only on {@link #save}. What isn't saved is kept in
 * drafts, so closing the game loses nothing.
 */
public final class Workshop {
  /** The row that is street level. */
  static final int GROUND = 0;

  /** Between two small pieces. Tall ones stand as far apart as they are high, to see them whole. */
  private static final int GAP = 12;
  private static final int ROW_WIDTH = 96;
  /** Room in front of each row for a player to step back. */
  private static final int AISLE = 24;

  private static final int UNDO_STEPS = 200;
  /** How many ages of a tree stand side by side. */
  private static final int AGES = 4;
  /** And how many trees of one season. */
  private static final int ALIKE = 5;
  /** Whose allays circle the trees shown, from hardly any commits to the most. */
  private static final List<Author> AUTHORS =
      List.of(new Author("Ada", 1, 30), new Author("Grace", 50, 150), new Author("Linus", 100, 280));

  private static final List<String> NAMES = AUTHORS.stream().map(Author::name).toList();
  /** How grown a year of trees is, small enough to see all twelve up close. */
  private static final double YOUNG = 0.2;
  private static final String STANDING = "standing.nbt";
  private static final int NO_UPDATES =
      Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS | Block.UPDATE_SUPPRESS_DROPS;

  /** Which building, in which pack. */
  record Name(String pack, String building) {}

  /** The room one building has in the world. */
  record Place(BlockPos at, Vec3i size) {
    boolean holds(BlockPos p) {
      return p.getX() >= at.getX() && p.getX() < at.getX() + size.getX()
          && p.getY() >= at.getY() && p.getY() < at.getY() + size.getY()
          && p.getZ() >= at.getZ() && p.getZ() < at.getZ() + size.getZ();
    }

    Iterable<BlockPos> box() {
      return BlockPos.betweenClosed(
          at, at.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1));
    }

    /** The box and one block more on every side. */
    Iterable<BlockPos> around() {
      return BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(size));
    }
  }

  /**
   * A building as a file would get it, on that file's plot, with its front to the south.
   *
   * @param top right over the building or a street's entrance, where its icon or name goes
   * @param out how far a street's entrance sticks out from under that
   * @param door where the way to its door leaves the plot
   */
  record Preview(
      Use use, Place place, Place plot, String building, String palette, Vec3 top, double out,
      Vec3 door, CityForest trees) {}

  /**
   * The picture of a file to try, whose frames go in the walls.
   *
   * @param shape how tall it is, for each block it is wide
   */
  record OnWalls(String path, double shape) {}

  /** What the menus and outlines show, safe to read while the world changes. */
  record Shown(
      Map<String, PackState> packs, Map<Name, Place> places, Set<Name> unsaved,
      Set<String> unsavedPacks, Set<String> undo, Set<String> redo, Preview preview) {
    static final Shown NOTHING =
        new Shown(Map.of(), Map.of(), Set.of(), Set.of(), Set.of(), Set.of(), null);

    Name at(BlockPos p) {
      for (var e : places.entrySet()) if (e.getValue().holds(p)) return e.getKey();
      return null;
    }

    /** Whether the spot is in, under or above a building. */
    boolean over(BlockPos p) {
      return places.values().stream().anyMatch(o -> o.holds(p.atY(o.at.getY())));
    }

    Building building(Name n) {
      PackState pack = packs.get(n.pack);
      return pack == null ? null : pack.buildings().get(n.building);
    }
  }

  private static final class Open {
    PackState saved;
    PackState now;
    final Deque<PackState> undo = new ArrayDeque<>();
    final Deque<PackState> redo = new ArrayDeque<>();
  }

  private final ServerLevel world;
  private final Path project;
  private final Path drafts;
  private final HolderGetter<Block> all;
  private final Map<String, Open> packs = new TreeMap<>();
  private Map<Name, Place> places = new LinkedHashMap<>();
  private final Builder builder;
  private Preview preview;
  private volatile Shown shown = Shown.NOTHING;

  Workshop(ServerLevel world, Path project, Path drafts) throws IOException {
    this.world = world;
    this.project = project;
    this.drafts = drafts;
    all = world.registryAccess().lookupOrThrow(Registries.BLOCK);
    builder = new Builder(all);
    Set<String> ids = new HashSet<>(ids(project));
    ids.addAll(ids(drafts));
    for (String id : ids) {
      Open open = new Open();
      open.saved = Files.exists(json(project, id)) ? read(project, id) : PackState.NOTHING;
      open.now = Files.exists(json(drafts, id)) ? read(drafts, id) : open.saved;
      packs.put(id, open);
    }
    if (packs.isEmpty()) {
      Open first = new Open();
      first.saved = PackState.NOTHING;
      first.now = new PackState(Map.of(), PackDraft.create("New pack").write());
      packs.put("new_pack", first);
    }
    clearLastTime();
    arrange();
    places.values().forEach(this::wipe);
    places.forEach((n, p) -> put(building(n).blocks(), p));
    show();
  }

  private static List<String> ids(Path root) throws IOException {
    Path folder = root.resolve("codecity/pack");
    if (!Files.isDirectory(folder)) return List.of();
    try (Stream<Path> files = Files.list(folder)) {
      return files
          .map(f -> f.getFileName().toString())
          .filter(n -> n.endsWith(".json"))
          .map(n -> n.replace(".json", ""))
          .toList();
    }
  }

  private static Path json(Path root, String pack) {
    return root.resolve("codecity/pack").resolve(pack + ".json");
  }

  private static Path file(Path root, String pack, String piece) {
    return root.resolve("structure").resolve(pack).resolve(piece + ".nbt");
  }

  private PackState read(Path root, String pack) throws IOException {
    Map<String, Building> buildings = new HashMap<>();
    Path folder = root.resolve("structure").resolve(pack);
    if (Files.isDirectory(folder))
      try (Stream<Path> files = Files.list(folder)) {
        for (Path f : files.filter(p -> p.toString().endsWith(".nbt")).toList())
          buildings.put(f.getFileName().toString().replace(".nbt", ""), Building.read(f, all));
      }
    String json = PackDraft.read(Files.readString(json(root, pack))).write();
    return new PackState(buildings, json);
  }

  Shown shown() {
    return shown;
  }

  /** Whether the spot belongs to the workshop rather than the free ground in front of it. */
  static boolean isWorkshop(BlockPos p) {
    return p.getZ() < 0;
  }

  /** The name people read. */
  static String title(String name) {
    String own = name.replace('_', ' ');
    return own.isEmpty() ? own : Character.toUpperCase(own.charAt(0)) + own.substring(1);
  }

  /** What is there when nobody has built. */
  static BlockState untouched(BlockPos p) {
    return (p.getY() == GROUND ? Ground.BLOCK : Blocks.AIR).defaultBlockState();
  }

  private void untouch(BlockPos p) {
    if (!world.getBlockState(p).equals(untouched(p))) world.setBlock(p, untouched(p), NO_UPDATES);
  }

  /** Lines buildings up in rows, one pack after another, going away from the free ground. */
  private void arrange() {
    Map<Name, Place> next = new LinkedHashMap<>();
    int front = -AISLE;
    for (var open : packs.entrySet()) {
      int x = 0;
      int deep = 0;
      int last = 0;
      for (var e : open.getValue().now.buildings().entrySet()) {
        Vec3i s = e.getValue().size();
        int foot = GROUND + 1 - e.getValue().ground();
        if (x > 0) x += Math.max(GAP, Math.max(last, s.getY()));
        if (x > 0 && x + s.getX() > ROW_WIDTH) {
          front -= deep + AISLE;
          x = 0;
          deep = 0;
        }
        Name n = new Name(open.getKey(), e.getKey());
        next.put(n, new Place(new BlockPos(x, foot, front - s.getZ()), s));
        x += s.getX();
        last = s.getY();
        deep = Math.max(deep, s.getZ());
      }
      front -= deep + AISLE;
    }
    places = next;
  }

  private Building building(Name n) {
    return packs.get(n.pack).now.buildings().get(n.building);
  }

  private void clear(Place place) {
    place.box().forEach(this::untouch);
  }

  /** Buildings may have been elsewhere last time, if the project's files changed in between. */
  private void clearLastTime() throws IOException {
    Path file = drafts.resolve(STANDING);
    if (!Files.exists(file)) return;
    CompoundTag nbt = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
    int[] v = nbt.getIntArray("places").orElse(new int[0]);
    for (int i = 0; i < v.length; i += 6)
      wipe(
          new Place(
              new BlockPos(v[i], v[i + 1], v[i + 2]), new Vec3i(v[i + 3], v[i + 4], v[i + 5])));
  }

  /** Puts blocks where there are none yet, and then lets them join each other. */
  private void put(Map<BlockPos, BlockState> blocks, Place place) {
    blocks.forEach((p, b) -> world.setBlock(p.offset(place.at), b, NO_UPDATES));
    for (BlockPos spot : blocks.keySet()) {
      BlockPos p = spot.offset(place.at);
      BlockState b = world.getBlockState(p);
      if (b.getBlock() instanceof CrossCollisionBlock
          || b.getBlock() instanceof WallBlock
          || b.getBlock() instanceof StairBlock)
        world.setBlock(p, Block.updateFromNeighbourShapes(b, world, p), NO_UPDATES);
    }
  }

  private void clearPreview() {
    if (preview == null) return;
    CityPictures.show(world, ground(preview.plot), List.of());
    clear(preview.plot);
    preview = null;
  }

  private static BlockRect ground(Place p) {
    return new BlockRect(
        p.at.getX(), p.at.getZ(), p.at.getX() + p.size.getX(), p.at.getZ() + p.size.getZ());
  }

  /**
   * Builds what a file would get, next to the workshop. Empty choices are left to CodeCity.
   *
   * @param part how far the file is to the next style, from 0 to 1
   */
  void preview(
      String pack, Wanted wanted, String building, String palette, double part,
      Optional<OnWalls> picture) {
    clearPreview();
    BuildingPack from = packs.get(pack).now.made();
    Optional<Materials> own =
        palette.isEmpty()
            ? from.palette(wanted.file(), part) : Optional.of(new Materials(palette, part));
    Optional<Made> made =
        building.isEmpty()
            ? from.pick(wanted, n -> true).map(n -> from.make(wanted, n, own, builder))
            : from.fitting(wanted).contains(building)
                ? Optional.of(from.make(wanted, building, own, builder))
                : Optional.empty();
    if (picture.isPresent())
      made =
          made.map(
              m ->
                  from.withPicture(
                      m, wanted, own, builder, picture.get().shape, SettingsLoader.pictures()));
    made.ifPresent(
        m -> {
          var rows = m.blocks().keySet().stream().mapToInt(Vec3i::getY).summaryStatistics();
          int deep = Math.min(0, rows.getMin());
          Vec3i size = new Vec3i(wanted.plot(), rows.getMax() + 1 - deep, wanted.plot());
          // It ends an aisle short of the buildings, however wide the plot is.
          BlockPos at = new BlockPos(-AISLE - wanted.plot(), GROUND + 1, -ROW_WIDTH);
          Place plot = new Place(at.above(deep), size);
          put(m.blocks(), new Place(at, size));
          picture.ifPresent(
              p ->
                  CityPictures.show(
                      world, ground(plot),
                      m.pictures().stream()
                          .map(h -> new Hung(h.at().offset(at), h.out(), h.wide(), h.high()))
                          .map(h -> new CityPictures.Of(p.path, h))
                          .toList()));
          Place place = new Place(at.offset(m.at()), m.size());
          Building b = from.buildings().get(m.building());
          Vec3 corner = Vec3.atLowerCornerOf(at);
          double along = from.door(wanted, m.building(), b.door()).orElse(wanted.plot() / 2.0);
          preview =
              new Preview(
                  Use.BUILDING, place, plot, m.building(), m.palette(),
                  corner.add(from.peak(wanted, m.building(), b.bulk())), 0,
                  corner.add(along, 0, wanted.plot()), null);
        });
    show();
  }

  /** The same for a piece of a street. */
  void preview(
      String pack, Use use, BuildingPack.Ground ground, String piece, String palette, double part) {
    clearPreview();
    BuildingPack from = packs.get(pack).now.made();
    Optional<Materials> own =
        palette.isEmpty()
            ? from.palette(ground.seed(), part) : Optional.of(new Materials(palette, part));
    Optional<String> name =
        piece.isEmpty()
            ? from.piece(use, ground)
            : Optional.of(piece).filter(n -> from.covers(n, ground));
    name.ifPresent(
        n -> {
          var blocks = from.lay(n, ground, own, builder).blocks();
          var rows = blocks.keySet().stream().mapToInt(Vec3i::getY).summaryStatistics();
          int deep = Math.min(0, rows.getMin());
          Vec3i size = new Vec3i(ground.wide(), rows.getMax() + 1 - deep, ground.deep());
          BlockPos at = new BlockPos(-AISLE - ground.wide(), GROUND + 1, -ROW_WIDTH);
          Place all = new Place(at.above(deep), size);
          put(blocks, new Place(at, size));
          var entrance = from.entrance(n, ground);
          Vec3 corner = Vec3.atLowerCornerOf(at);
          double middle = ground.wide() / 2.0;
          preview =
              new Preview(
                  use, all, all, n, own.map(Materials::palette).orElse(""),
                  corner.add(middle, entrance.high(), ground.deep() - entrance.top()),
                  entrance.out(),
                  corner.add(middle, 0, ground.deep()), null);
        });
    show();
  }

  /**
   * Trees as commits grow them, in rows: every month of a year, or those of one month from new to
   * old, with a few rows to see how much they differ.
   */
  void previewTrees(TreeLook look, Month month) {
    boolean year = month == null;
    clearPreview();
    int gap = 4;
    double x0 = 0;
    int many = year ? 12 : AGES * ALIKE;
    int row = year ? 4 : AGES;
    double deep = look.width(Amount.MIDDLE) + gap;
    Map<BlockPos, BlockState> blocks = new HashMap<>();
    List<CityTree> trees = new ArrayList<>();
    for (int n = 0; n < many; n++) {
      double grown = year ? YOUNG : (double) (n % row) / (row - 1);
      double wide = look.width(Amount.MIDDLE);
      if (n % row == 0) x0 = 0;
      // The same tree at every age, as one commit's would grow.
      CityTree tree =
          new CityTree(
              (int) (x0 + wide / 2), (int) (n / row * deep), look.height(grown), wide, grown,
              year ? n + 0.5 : month.ordinal() + 0.5,
              "tree" + (year ? n : n / row));
      trees.add(tree);
      Trees.alone(tree, look)
          .forEach(
              (s, block) ->
                  blocks.put(
                      new BlockPos(tree.x() + s.x(), s.y(), tree.z() + s.z()),
                      NamedBlocks.state(block)));
      x0 += wide + gap;
    }
    var x = blocks.keySet().stream().mapToInt(Vec3i::getX).summaryStatistics();
    var y = blocks.keySet().stream().mapToInt(Vec3i::getY).summaryStatistics();
    var z = blocks.keySet().stream().mapToInt(Vec3i::getZ).summaryStatistics();
    Vec3i size =
        new Vec3i(x.getMax() + 1 - x.getMin(), y.getMax() + 1, z.getMax() + 1 - z.getMin());
    BlockPos at = new BlockPos(-AISLE - size.getX(), GROUND + 1, -ROW_WIDTH);
    Map<BlockPos, BlockState> moved = new HashMap<>();
    blocks.forEach((p, b) -> moved.put(p.offset(-x.getMin(), 0, -z.getMin()), b));
    Place all = new Place(at, size);
    put(moved, all);
    Vec3 middle = Vec3.atLowerCornerOf(at).add(size.getX() / 2.0, size.getY(), size.getZ() / 2.0);
    int dx = at.getX() - x.getMin();
    int dz = at.getZ() - z.getMin();
    List<CityTree> standing =
        trees.stream()
            .map(
                t ->
                    new CityTree(
                        t.x() + dx, t.z() + dz, t.height(), t.width(), t.grown(), t.when(),
                        t.commit()))
            .toList();
    CityForest forest = CityForest.of(world.dimension(), standing, t -> GROUND, made(trees));
    preview = new Preview(Use.EMPTY, all, all, "", "", middle, 0, middle, forest);
    show();
  }

  /** A repo with only these commits, which everyone worked on. */
  private static Facts made(List<CityTree> trees) {
    List<Commit> commits =
        trees.stream().map(t -> new Commit(t.commit(), "2026-01-01", 0, "", NAMES, "")).toList();
    RangeStat none = new RangeStat(0, 0);
    DirNode empty = new DirNode("", RepoPath.TOP, List.of(), 0, 0);
    return Facts.of(
        "", new Manifest(empty, none, none, null, commits, AUTHORS), Timeline.NONE.eras(),
        SettingsLoader.worldPalette());
  }

  /** Takes in whatever players changed in the world. */
  void look() {
    look(p -> world.isLoaded(p.at));
  }

  /** The same, but only where a player could have just built, since looking everywhere is slow. */
  void lookNearPlayers() {
    look(p -> world.players().stream().anyMatch(who -> near(p, who)));
  }

  private void look(Predicate<Place> where) {
    boolean moved = false;
    for (var open : packs.entrySet()) {
      PackState next = open.getValue().now;
      for (var e : places.entrySet()) {
        Place place = e.getValue();
        if (!e.getKey().pack.equals(open.getKey()) || !where.test(place)) continue;
        Building was = next.buildings().get(e.getKey().building);
        Building now = asBuilt(was, place);
        if (now.equals(was)) continue;
        moved |= !now.size().equals(was.size());
        next = next.with(e.getKey().building, now);
      }
      if (next != open.getValue().now) step(open.getValue(), next);
    }
    if (moved) rearrange(Map.of());
    show();
  }

  private Building asBuilt(Building was, Place place) {
    Building t = was;
    Place in = place;
    // Building past an edge makes the building bigger, so nothing placed is ever lost.
    for (int[] past = past(in); Arrays.stream(past).sum() > 0; past = past(in)) {
      t = t.resized(past[0], past[1], past[2], past[3], past[4]).dug(t.ground() + past[5]);
      in = new Place(in.at.offset(-past[0], -past[5], -past[1]), t.size());
    }
    Map<BlockPos, BlockState> blocks = new HashMap<>();
    Map<BlockPos, CompoundTag> marks = new HashMap<>(t.marks());
    for (BlockPos p : in.box()) {
      BlockState b = Building.alone(world.getBlockState(p));
      if (Ground.isFree(b)) marks.remove(p.subtract(in.at));
      else blocks.put(p.subtract(in.at), b);
    }
    // Room above something built below the street is dug out, in the city too.
    for (BlockPos p : List.copyOf(blocks.keySet()))
      for (BlockPos up = p.above(); up.getY() < t.ground(); up = up.above())
        blocks.putIfAbsent(up, Blocks.AIR.defaultBlockState());
    t = new Building(t.size(), t.ground(), blocks, marks, t.about());
    int filled = 0;
    while (filled < t.ground() && emptyRow(t, filled)) filled++;
    return t.dug(t.ground() - filled);
  }

  private static boolean emptyRow(Building t, int y) {
    return t.blocks().keySet().stream().noneMatch(p -> p.getY() == y);
  }

  /** Whether the spot is already part of something. */
  private boolean others(BlockPos p) {
    return places.values().stream().anyMatch(o -> o.holds(p))
        || preview != null && preview.place.holds(p);
  }

  /** Whether anything stands just outside: left, back, right, front, on top and below. */
  private int[] past(Place place) {
    int[] past = new int[6];
    BlockPos far = place.at.offset(place.size).offset(-1, -1, -1);
    for (BlockPos p : place.around()) {
      if (place.holds(p) || !world.isInWorldBounds(p) || others(p)) continue;
      if (Ground.isFree(world.getBlockState(p))) continue;
      if (p.getX() < place.at.getX()) past[0] = 1;
      if (p.getZ() < place.at.getZ()) past[1] = 1;
      if (p.getX() > far.getX()) past[2] = 1;
      if (p.getZ() > far.getZ()) past[3] = 1;
      if (p.getY() > far.getY()) past[4] = 1;
      if (p.getY() < place.at.getY()) past[5] = 1;
    }
    return past;
  }

  /** Makes one change to a pack that can be undone. */
  void change(String pack, UnaryOperator<PackState> change) {
    look();
    Open open = packs.get(pack);
    PackState next = change.apply(open.now);
    if (next.equals(open.now)) return;
    PackState was = open.now;
    step(open, next);
    restand(pack, was);
  }

  private static void step(Open open, PackState next) {
    open.undo.push(open.now);
    if (open.undo.size() > UNDO_STEPS) open.undo.removeLast();
    open.redo.clear();
    open.now = next;
  }

  /** Adds a pack that isn't in the project until it's saved, and says which files it will have. */
  String addPack(PackState pack) {
    look();
    String id = free(pack.draft().name());
    Open open = new Open();
    open.saved = PackState.NOTHING;
    open.now = pack;
    packs.put(id, open);
    rearrange(Map.of());
    show();
    return id;
  }

  void removePack(String pack) {
    if (packs.size() == 1) throw new IllegalArgumentException("this is the only pack");
    look();
    Open open = packs.get(pack);
    try {
      for (Path root : List.of(project, drafts)) {
        if (!Files.exists(json(root, pack))) continue;
        delete(root, pack, root.equals(project) ? open.saved : read(root, pack), Set.of());
        Files.delete(json(root, pack));
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    packs.remove(pack);
    rearrange(Map.of());
    show();
  }

  /** Deletes the files of whatever a pack had and doesn't have any more. */
  private static void delete(Path root, String pack, PackState was, Set<String> kept)
      throws IOException {
    Set<String> gone = new HashSet<>(was.buildings().keySet());
    gone.removeAll(kept);
    for (String piece : gone) Files.deleteIfExists(file(root, pack, piece));
  }

  void undo(String pack) {
    look();
    back(pack, packs.get(pack).undo, packs.get(pack).redo);
  }

  void redo(String pack) {
    look();
    back(pack, packs.get(pack).redo, packs.get(pack).undo);
  }

  private void back(String pack, Deque<PackState> from, Deque<PackState> to) {
    if (from.isEmpty()) return;
    Open open = packs.get(pack);
    PackState was = open.now;
    to.push(was);
    open.now = from.pop();
    restand(pack, was);
  }

  private void restand(String pack, PackState was) {
    Map<Name, Building> before = new HashMap<>();
    was.buildings().forEach((n, t) -> before.put(new Name(pack, n), t));
    rearrange(before);
    show();
  }

  /** Stands up again whatever moved, or looks different from what was there before. */
  private void rearrange(Map<Name, Building> before) {
    Map<Name, Place> old = places;
    arrange();
    Set<Name> changed = new HashSet<>();
    places.forEach(
        (n, place) -> {
          Building was = before.get(n);
          if (!place.equals(old.get(n)) || was != null && !was.blocks().equals(building(n).blocks()))
            changed.add(n);
        });
    Map<Player, Vec3i> along = new HashMap<>();
    for (Player p : world.players())
      old.forEach(
          (n, place) -> {
            Place to = places.get(n);
            if (to != null && near(place, p)) along.put(p, to.at.subtract(place.at));
          });
    old.forEach((n, place) -> { if (!places.containsKey(n) || changed.contains(n)) wipe(place); });
    // Anything left lying where a building goes would be taken for part of it.
    changed.forEach(n -> wipe(places.get(n)));
    changed.forEach(n -> put(building(n).blocks(), places.get(n)));
    along.forEach(
        (p, by) -> {
          if (!by.equals(Vec3i.ZERO)) p.teleportRelative(by.getX(), 0, by.getZ());
        });
  }

  /** Clears a building's room and the blocks just past it that made it grow. */
  private void wipe(Place place) {
    for (BlockPos p : place.around()) if (world.isInWorldBounds(p)) untouch(p);
  }

  private static boolean near(Place place, Player p) {
    BlockPos at = p.blockPosition();
    int reach = AISLE;
    return at.getX() >= place.at.getX() - 1 && at.getX() <= place.at.getX() + place.size.getX()
        && at.getZ() >= place.at.getZ() - 1
        && at.getZ() < place.at.getZ() + place.size.getZ() + reach;
  }

  /** Labels blocks, or with an empty label makes them always stay the block they are. */
  void label(Collection<BlockPos> spots, String label) {
    mark(
        spots,
        (b, mark) -> {
          if (label.isEmpty()) mark.remove(Building.LABEL);
          else mark.putString(Building.LABEL, label);
        });
  }

  private void mark(Collection<BlockPos> spots, BiConsumer<Building, CompoundTag> says) {
    look();
    Map<Name, List<BlockPos>> byBuilding = new HashMap<>();
    for (BlockPos p : spots) {
      Name n = shown.at(p);
      if (n != null && !world.getBlockState(p).isAir())
        byBuilding.computeIfAbsent(n, k -> new ArrayList<>()).add(p.subtract(places.get(n).at));
    }
    byBuilding.forEach(
        (n, own) ->
            change(n.pack, s -> s.with(n.building, marked(s.buildings().get(n.building), own, says))));
  }

  private static Building marked(
      Building t, List<BlockPos> spots, BiConsumer<Building, CompoundTag> says) {
    Map<BlockPos, CompoundTag> marks = new HashMap<>(t.marks());
    for (BlockPos spot : spots) {
      CompoundTag mark = marks.containsKey(spot) ? marks.get(spot).copy() : new CompoundTag();
      says.accept(t, mark);
      if (mark.isEmpty()) marks.remove(spot);
      else marks.put(spot, mark);
    }
    return new Building(t.size(), t.ground(), t.blocks(), marks, t.about());
  }

  private void show() {
    Map<String, PackState> now = new LinkedHashMap<>();
    Set<Name> unsaved = new HashSet<>();
    Set<String> unsavedPacks = new HashSet<>();
    Set<String> undo = new HashSet<>();
    Set<String> redo = new HashSet<>();
    packs.forEach(
        (id, open) -> {
          now.put(id, open.now);
          open.now
              .buildings()
              .forEach(
                  (n, t) -> {
                    if (!t.equals(open.saved.buildings().get(n))) unsaved.add(new Name(id, n));
                  });
          if (!open.now.equals(open.saved)) unsavedPacks.add(id);
          if (!open.undo.isEmpty()) undo.add(id);
          if (!open.redo.isEmpty()) redo.add(id);
        });
    shown = new Shown(now, places, unsaved, unsavedPacks, undo, redo, preview);
  }

  /** Writes what changed in one pack to the project, and nothing else. Says which files it has. */
  String save(String pack) {
    look();
    Open open = packs.get(pack);
    try {
      String id = open.saved == PackState.NOTHING ? named(pack) : pack;
      write(project, id, open.saved, open.now);
      open.saved = open.now;
      keep();
      show();
      return id;
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  /** Until a pack is saved its files can still be named after whatever it's called by now. */
  private String named(String pack) throws IOException {
    Open open = packs.remove(pack);
    String id = free(open.now.draft().name());
    packs.put(id, open);
    if (id.equals(pack)) return id;
    if (Files.exists(json(drafts, pack))) {
      delete(drafts, pack, read(drafts, pack), Set.of());
      Files.delete(json(drafts, pack));
    }
    rearrange(Map.of());
    return id;
  }

  private String free(String name) {
    String own = name.toLowerCase().replaceAll("[^a-z0-9]+", "_");
    String id = own;
    for (int i = 2; packs.containsKey(id); i++) id = own + "_" + i;
    return id;
  }

  private static void write(Path root, String pack, PackState was, PackState now)
      throws IOException {
    if (was == null || !now.pack().equals(was.pack())) {
      Files.createDirectories(json(root, pack).getParent());
      Files.writeString(json(root, pack), now.pack() + "\n");
    }
    for (var e : now.buildings().entrySet())
      if (was == null || !e.getValue().equals(was.buildings().get(e.getKey())))
        e.getValue().write(file(root, pack, e.getKey()));
    if (was == null) return;
    delete(root, pack, was, now.buildings().keySet());
  }

  /** Keeps what isn't saved to the project yet for the next time the game opens. */
  void keep() throws IOException {
    look();
    for (var e : packs.entrySet()) {
      Path last = json(drafts, e.getKey());
      PackState was = Files.exists(last) ? read(drafts, e.getKey()) : null;
      if (!e.getValue().now.equals(e.getValue().saved))
        write(drafts, e.getKey(), was, e.getValue().now);
      else if (was != null) {
        Files.delete(last);
        // Leftovers would come back as buildings the next time something isn't saved.
        delete(drafts, e.getKey(), was, Set.of());
      }
    }
    int[] v =
        Stream.concat(
                places.values().stream(), Stream.ofNullable(preview).map(Preview::place))
            .flatMapToInt(
                p ->
                    java.util.stream.IntStream.of(
                        p.at.getX(), p.at.getY(), p.at.getZ(), p.size.getX(), p.size.getY(),
                        p.size.getZ()))
            .toArray();
    CompoundTag nbt = new CompoundTag();
    nbt.putIntArray("places", v);
    NbtUtils.addCurrentDataVersion(nbt);
    Files.createDirectories(drafts);
    NbtIo.writeCompressed(nbt, drafts.resolve(STANDING));
  }
}
