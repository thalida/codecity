package io.codecity.editor;

import io.codecity.core.pack.PackDraft;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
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

/**
 * Every tile of every pack in the project, standing in one world as real blocks. The world is where
 * tiles are changed; the project's files change only on {@link #save}. What isn't saved is kept in
 * drafts, so closing the game loses nothing.
 */
public final class Workshop {
  /** The top of the ground that tiles stand on. */
  static final int GROUND = 0;

  static final List<String> KINDS = List.of("Walls", "Roofs", "Floors", "Ceilings", "Yard");

  private static final int GAP = 3;
  private static final int ROW_WIDTH = 96;
  /** Room in front of each row for a player to step back. */
  private static final int AISLE = 7;
  private static final int UNDO_STEPS = 200;
  private static final String STANDING = "standing.nbt";
  private static final int NO_UPDATES =
      Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS | Block.UPDATE_SUPPRESS_DROPS;

  /** Which tile, in which pack. */
  record Name(String pack, String tile) {}

  /** The room one tile has in the world. */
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

    Iterable<BlockPos> floor() {
      return BlockPos.betweenClosed(
          at.below(), at.offset(size.getX() - 1, -1, size.getZ() - 1));
    }
  }

  /** What the menus and outlines show, safe to read while the world changes. */
  record Shown(
      Map<String, PackState> packs, Map<Name, Place> places, Set<Name> unsaved,
      Set<String> unsavedPacks, Set<String> undo, Set<String> redo) {
    static final Shown NOTHING =
        new Shown(Map.of(), Map.of(), Set.of(), Set.of(), Set.of(), Set.of());

    Name at(BlockPos p) {
      for (var e : places.entrySet()) if (e.getValue().holds(p)) return e.getKey();
      return null;
    }

    Tile tile(Name n) {
      PackState pack = packs.get(n.pack);
      return pack == null ? null : pack.tiles().get(n.tile);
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
  private volatile Shown shown = Shown.NOTHING;

  Workshop(ServerLevel world, Path project, Path drafts) throws IOException {
    this.world = world;
    this.project = project;
    this.drafts = drafts;
    all = world.registryAccess().lookupOrThrow(Registries.BLOCK);
    Set<String> ids = new HashSet<>(ids(project));
    ids.addAll(ids(drafts));
    for (String id : ids) {
      Open open = new Open();
      open.saved = Files.exists(json(project, id)) ? read(project, id) : PackState.NOTHING;
      open.now = Files.exists(json(drafts, id)) ? read(drafts, id) : open.saved;
      packs.put(id, open);
    }
    clearLastTime();
    arrange();
    places.values().forEach(this::wipe);
    places.forEach(this::stand);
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
    Map<String, Tile> tiles = new HashMap<>();
    Map<String, CompoundTag> layouts = new HashMap<>();
    Path folder = root.resolve("structure").resolve(pack);
    if (Files.isDirectory(folder))
      try (Stream<Path> files = Files.walk(folder)) {
        for (Path f : files.filter(p -> p.toString().endsWith(".nbt")).toList()) {
          String name = folder.relativize(f).toString().replace('\\', '/').replace(".nbt", "");
          CompoundTag nbt = NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap());
          if (Tile.isTile(nbt)) tiles.put(name, Tile.read(nbt, all));
          else layouts.put(name, nbt);
        }
      }
    String json = PackDraft.read(Files.readString(json(root, pack))).write();
    return new PackState(tiles, layouts, json);
  }

  Shown shown() {
    return shown;
  }

  /** Whether the spot belongs to the workshop rather than the free ground in front of it. */
  static boolean isWorkshop(BlockPos p) {
    return p.getZ() < 0;
  }

  /** The tiles made to go together, which share a folder. */
  static String set(String name) {
    int slash = name.lastIndexOf('/');
    return slash < 0 ? "" : name.substring(0, slash);
  }

  /** The name people read: the file's own, without its folder. */
  static String title(String name) {
    String own = name.substring(name.lastIndexOf('/') + 1).replace('_', ' ');
    return own.isEmpty() ? own : Character.toUpperCase(own.charAt(0)) + own.substring(1);
  }

  /** Lines tiles up in rows, one kind after another, going away from the free ground. */
  private void arrange() {
    Map<List<String>, List<Name>> rows = new LinkedHashMap<>();
    packs.forEach(
        (id, open) ->
            open.now.tiles().entrySet().stream()
                .sorted(
                    Comparator.comparingInt(
                            (Map.Entry<String, Tile> e) -> KINDS.indexOf(e.getValue().kind()))
                        .thenComparing(e -> set(e.getKey()))
                        .thenComparing(Map.Entry::getKey))
                .forEach(
                    e ->
                        rows.computeIfAbsent(
                                List.of(id, e.getValue().kind(), set(e.getKey())),
                                k -> new ArrayList<>())
                            .add(new Name(id, e.getKey()))));
    Map<Name, Place> next = new LinkedHashMap<>();
    int front = -AISLE;
    for (List<Name> row : rows.values()) {
      int x = 0;
      int deep = 0;
      for (Name n : row) {
        Vec3i s = tile(n).size();
        if (x > 0 && x + s.getX() > ROW_WIDTH) {
          front -= deep + AISLE;
          x = 0;
          deep = 0;
        }
        next.put(n, new Place(new BlockPos(x, GROUND + 1, front - s.getZ()), s));
        x += s.getX() + GAP;
        deep = Math.max(deep, s.getZ());
      }
      front -= deep + AISLE;
    }
    places = next;
  }

  private Tile tile(Name n) {
    return packs.get(n.pack).now.tiles().get(n.tile);
  }

  private void clear(Place place) {
    for (BlockPos p : place.box()) world.setBlock(p, Blocks.AIR.defaultBlockState(), NO_UPDATES);
    for (BlockPos p : place.floor())
      world.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), NO_UPDATES);
  }

  /** Tiles may have been elsewhere last time, if the project's files changed in between. */
  private void clearLastTime() throws IOException {
    Path file = drafts.resolve(STANDING);
    if (!Files.exists(file)) return;
    CompoundTag nbt = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
    int[] v = nbt.getIntArray("places").orElse(new int[0]);
    for (int i = 0; i < v.length; i += 6)
      clear(
          new Place(
              new BlockPos(v[i], v[i + 1], v[i + 2]), new Vec3i(v[i + 3], v[i + 4], v[i + 5])));
  }

  private void stand(Name name, Place place) {
    Tile t = tile(name);
    for (BlockPos p : place.box()) {
      BlockState b = t.blocks().getOrDefault(p.subtract(place.at), Blocks.AIR.defaultBlockState());
      world.setBlock(p, b, NO_UPDATES);
    }
    for (BlockPos p : place.box()) {
      BlockState b = world.getBlockState(p);
      if (b.getBlock() instanceof CrossCollisionBlock
          || b.getBlock() instanceof WallBlock
          || b.getBlock() instanceof StairBlock)
        world.setBlock(p, Block.updateFromNeighbourShapes(b, world, p), NO_UPDATES);
    }
    for (BlockPos p : place.floor())
      world.setBlock(p, Blocks.SMOOTH_STONE.defaultBlockState(), NO_UPDATES);
  }

  /** Takes in whatever players changed in the world. */
  void look() {
    boolean moved = false;
    for (var open : packs.entrySet()) {
      PackState next = open.getValue().now;
      for (var e : places.entrySet()) {
        Place place = e.getValue();
        // Nobody can have changed what nobody is near.
        if (!e.getKey().pack.equals(open.getKey()) || !world.isLoaded(place.at)) continue;
        Tile was = next.tiles().get(e.getKey().tile);
        Tile now = asBuilt(was, place);
        if (now.equals(was)) continue;
        moved |= !now.size().equals(was.size());
        next = next.with(e.getKey().tile, now);
      }
      if (next != open.getValue().now) step(open.getValue(), next);
    }
    if (moved) rearrange(Map.of());
    show();
  }

  private Tile asBuilt(Tile was, Place place) {
    int[] past = new int[5];
    BlockPos far = place.at.offset(place.size).offset(-1, -1, -1);
    for (BlockPos p : BlockPos.betweenClosed(place.at.offset(-1, 0, -1), far.offset(1, 1, 1))) {
      if (place.holds(p) || world.getBlockState(p).isAir()) continue;
      if (p.getX() < place.at.getX()) past[0] = 1;
      if (p.getZ() < place.at.getZ()) past[1] = 1;
      if (p.getX() > far.getX()) past[2] = 1;
      if (p.getZ() > far.getZ()) past[3] = 1;
      if (p.getY() > far.getY()) past[4] = 1;
    }
    // Building past an edge makes the tile bigger, so nothing placed is ever lost.
    Tile t = was;
    BlockPos at = place.at;
    if (java.util.Arrays.stream(past).sum() > 0) {
      t = was.resized(past[0], past[1], past[2], past[3], past[4]);
      at = at.offset(-past[0], 0, -past[1]);
    }
    Map<BlockPos, BlockState> blocks = new HashMap<>();
    Map<BlockPos, CompoundTag> marks = new HashMap<>(t.marks());
    for (BlockPos p : new Place(at, t.size()).box()) {
      BlockPos spot = p.subtract(at);
      CompoundTag mark = marks.get(spot);
      boolean clears = mark != null && mark.contains(Tile.CLEARS);
      BlockState b = Tile.alone(world.getBlockState(p));
      if (b.isAir() != clears) marks.remove(spot);
      if (!b.isAir() || clears) blocks.put(spot, b);
    }
    return new Tile(t.size(), blocks, marks, t.about());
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
    String own = pack.draft().name().toLowerCase().replaceAll("[^a-z0-9]+", "_");
    String id = own;
    for (int i = 2; packs.containsKey(id); i++) id = own + "_" + i;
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
    Set<String> gone = new HashSet<>(was.tiles().keySet());
    gone.addAll(was.layouts().keySet());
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
    Map<Name, Tile> before = new HashMap<>();
    was.tiles().forEach((n, t) -> before.put(new Name(pack, n), t));
    rearrange(before);
    show();
  }

  /** Stands up again whatever moved, or looks different from what was there before. */
  private void rearrange(Map<Name, Tile> before) {
    Map<Name, Place> old = places;
    arrange();
    Set<Name> changed = new HashSet<>();
    places.forEach(
        (n, place) -> {
          Tile was = before.get(n);
          if (!place.equals(old.get(n)) || was != null && !was.blocks().equals(tile(n).blocks()))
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
    // Anything left lying where a tile goes would be taken for part of it.
    changed.forEach(n -> wipe(places.get(n)));
    changed.forEach(n -> stand(n, places.get(n)));
    along.forEach(
        (p, by) -> {
          if (!by.equals(Vec3i.ZERO)) p.teleportRelative(by.getX(), by.getY(), by.getZ());
        });
  }

  /** Clears a tile's room and the blocks just past it that made it grow. */
  private void wipe(Place place) {
    clear(place);
    BlockPos far = place.at.offset(place.size);
    for (BlockPos p : BlockPos.betweenClosed(place.at.offset(-1, 0, -1), far))
      if (!world.getBlockState(p).isAir())
        world.setBlock(p, Blocks.AIR.defaultBlockState(), NO_UPDATES);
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
    look();
    Map<Name, List<BlockPos>> byTile = new HashMap<>();
    for (BlockPos p : spots) {
      Name n = shown.at(p);
      if (n != null && !world.getBlockState(p).isAir())
        byTile.computeIfAbsent(n, k -> new ArrayList<>()).add(p.subtract(places.get(n).at));
    }
    byTile.forEach(
        (n, own) ->
            change(n.pack, s -> s.with(n.tile, labeled(s.tiles().get(n.tile), own, label))));
  }

  private static Tile labeled(Tile t, List<BlockPos> spots, String label) {
    Map<BlockPos, CompoundTag> marks = new HashMap<>(t.marks());
    for (BlockPos spot : spots) {
      if (label.isEmpty()) {
        marks.remove(spot);
        continue;
      }
      CompoundTag mark = marks.containsKey(spot) ? marks.get(spot).copy() : new CompoundTag();
      mark.putString(Tile.LABEL, label);
      marks.put(spot, mark);
    }
    return new Tile(t.size(), t.blocks(), marks, t.about());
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
              .tiles()
              .forEach(
                  (n, t) -> {
                    if (!t.equals(open.saved.tiles().get(n))) unsaved.add(new Name(id, n));
                  });
          if (!open.now.equals(open.saved)) unsavedPacks.add(id);
          if (!open.undo.isEmpty()) undo.add(id);
          if (!open.redo.isEmpty()) redo.add(id);
        });
    shown = new Shown(now, places, unsaved, unsavedPacks, undo, redo);
  }

  /** Writes what changed in one pack to the project, and nothing else. */
  void save(String pack) {
    look();
    Open open = packs.get(pack);
    try {
      write(project, pack, open.saved, open.now);
      open.saved = open.now;
      keep();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    show();
  }

  private static void write(Path root, String pack, PackState was, PackState now)
      throws IOException {
    if (was == null || !now.pack().equals(was.pack())) {
      Files.createDirectories(json(root, pack).getParent());
      Files.writeString(json(root, pack), now.pack() + "\n");
    }
    for (var e : now.tiles().entrySet())
      if (was == null || !e.getValue().equals(was.tiles().get(e.getKey())))
        e.getValue().write(file(root, pack, e.getKey()));
    for (var e : now.layouts().entrySet())
      if (was == null || !e.getValue().equals(was.layouts().get(e.getKey()))) {
        Path f = file(root, pack, e.getKey());
        Files.createDirectories(f.getParent());
        NbtIo.writeCompressed(e.getValue(), f);
      }
    if (was == null) return;
    Set<String> kept = new HashSet<>(now.tiles().keySet());
    kept.addAll(now.layouts().keySet());
    delete(root, pack, was, kept);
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
        // Leftovers would come back as tiles the next time something isn't saved.
        delete(drafts, e.getKey(), was, Set.of());
      }
    }
    int[] v =
        places.values().stream()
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
