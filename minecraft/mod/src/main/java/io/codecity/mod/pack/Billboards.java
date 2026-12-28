package io.codecity.mod.pack;

import io.codecity.core.layout.Facing;
import io.codecity.core.pack.Choose;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.WallSpace;
import io.codecity.core.render.WallSpace.Place;
import io.codecity.core.settings.PictureSettings;
import io.codecity.mod.pack.Building.Use;
import io.codecity.mod.pack.BuildingPack.Made;
import io.codecity.mod.pack.BuildingPack.Wanted;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Sets a pack's picture frames into a finished building, one in each side with room. */
final class Billboards {
  /** The front gets the first pick of the room at its corners. */
  private static final List<Facing> SIDES =
      List.of(Facing.SOUTH, Facing.EAST, Facing.WEST, Facing.NORTH);

  private final BuildingPack pack;
  private final Wanted file;
  private final Optional<String> palette;
  private final Builder builder;
  private final double shape;
  private final PictureSettings as;
  private final Map<BlockPos, BlockState> blocks;
  private final Set<BlockPos> taken = new HashSet<>();
  private final List<Hung> pictures = new ArrayList<>();
  private final int tall;

  private Billboards(
      BuildingPack pack, Made made, Wanted file, Optional<String> palette, Builder builder,
      double shape, PictureSettings as) {
    this.pack = pack;
    this.file = file;
    this.palette = palette;
    this.builder = builder;
    this.shape = shape;
    this.as = as;
    blocks = new HashMap<>(made.blocks());
    tall = blocks.keySet().stream().mapToInt(BlockPos::getY).max().orElse(0) + 1;
  }

  /**
   * The building with its frames.
   *
   * @param shape how tall the picture is, for each block it is wide
   */
  static Made on(
      BuildingPack pack, Made made, Wanted file, Optional<String> palette, Builder builder,
      double shape, PictureSettings as) {
    Billboards all = new Billboards(pack, made, file, palette, builder, shape, as);
    Set<BlockPos> before = Held.loose(all.blocks);
    List<String> frames = all.frames();
    for (Facing side : SIDES)
      for (String name : frames) if (all.hang(name, side)) break;
    // A plant that grew where a frame is now would leave its ends in the air.
    Set<BlockPos> loose = Held.loose(all.blocks);
    loose.removeAll(before);
    loose.removeAll(all.taken);
    loose.forEach(p -> all.blocks.put(p, Blocks.AIR.defaultBlockState()));
    return new Made(
        made.building(), made.palette(), made.at(), made.size(), all.blocks,
        List.copyOf(all.pictures));
  }

  /** The file's own frame first, then the others in case it doesn't fit. */
  private List<String> frames() {
    List<String> left =
        new ArrayList<>(
            pack.buildings().entrySet().stream()
                .filter(e -> e.getValue().use() == Use.BILLBOARD)
                .map(Map.Entry::getKey)
                .sorted()
                .toList());
    List<String> out = new ArrayList<>();
    for (Optional<String> next;
        (next = Choose.one(left, n -> pack.buildings().get(n).frequency(), file.file(), 3))
            .isPresent(); ) {
      out.add(next.get());
      left.remove(next.get());
    }
    return out;
  }

  private boolean hang(String name, Facing side) {
    int plot = file.plot();
    Turned from = new Turned(new BlockRect(0, 0, plot, plot), side);
    var frame = pack.frame(name);
    int bottom = (int) Math.round(as.bottom() * BlockGrid.BLOCKS_PER_FLOOR);
    int widest = (int) Math.round(plot * (1 - 2 * as.margin()));
    Optional<Place> found =
        WallSpace.find(
            depths(from, frame.deep()), plot, widest, w -> high(name, frame, w), bottom,
            as.uneven());
    found.ifPresent(p -> put(name, frame, p, from));
    return found.isPresent();
  }

  /** How tall the frame has to be at this width, or 0 if it can't be that wide. */
  private int high(String name, BuildingPack.Frame frame, int wide) {
    int picture = wide - frame.beside();
    if (picture < 1) return 0;
    int high = Math.max(1, (int) Math.round(picture * shape)) + frame.over();
    return pack.covers(name, ground(wide, high)) ? high : 0;
  }

  private BuildingPack.Ground ground(int wide, int high) {
    return new BuildingPack.Ground(wide, high, file.age(), file.file());
  }

  /**
   * How far in the first block is that a frame can't go through, up to the middle. Where there is
   * none, or another side's frame is close behind, it says the whole way through.
   */
  private int[][] depths(Turned from, int thick) {
    int plot = file.plot();
    int[][] out = new int[plot][tall];
    for (int a = 0; a < plot; a++)
      for (int u = 0; u < tall; u++) {
        int d = 0;
        while (d < plot / 2 && !stops(at(from, a, u, d))) d++;
        boolean free = d < plot / 2;
        for (int i = 0; i < d + thick; i++) free &= !taken.contains(at(from, a, u, i));
        out[a][u] = free ? d : plot;
      }
    return out;
  }

  private BlockPos at(Turned from, int along, int up, int depth) {
    return from.place(new BlockPos(along, up, file.plot() - 1 - depth));
  }

  /** Not plants or cobwebs, which may grow in front of one. */
  private boolean stops(BlockPos at) {
    BlockState s = blocks.get(at);
    return s != null
        && !(s.getBlock() instanceof LeavesBlock)
        && !s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
  }

  /** It comes out of the wall as far as the plot has room, and goes into it for the rest. */
  private void put(String name, BuildingPack.Frame frame, Place p, Turned from) {
    int outer = Math.max(0, p.depth() - (frame.deep() - 1));
    for (int a = p.left(); a < p.left() + p.wide(); a++)
      for (int u = p.bottom(); u < p.bottom() + p.high(); u++)
        for (int d = 0; d < outer + frame.deep(); d++) {
          BlockPos at = at(from, a, u, d);
          if (!stops(at)) blocks.remove(at);
        }
    var made = pack.frame(name, ground(p.wide(), p.high()), file, palette, builder);
    int back = outer + frame.deep() - 1;
    made.blocks()
        .forEach(
            (b, state) -> {
              BlockPos to =
                  at(from, p.left() + b.getX(), p.bottom() + b.getY(), back - b.getZ());
              blocks.put(to, state.rotate(from.turn()));
              taken.add(to);
            });
    BoundingBox on = made.picture();
    pictures.add(
        new Hung(
            at(from, p.left() + on.minX(), p.bottom() + on.minY(), back - on.maxZ()),
            from.turn().rotate(Direction.SOUTH), on.getXSpan(), on.getYSpan()));
  }
}
