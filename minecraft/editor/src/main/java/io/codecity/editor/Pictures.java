package io.codecity.editor;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Small pictures of blocks and tiles for the menus. */
final class Pictures {
  /** A tile seen flat from its front, or from above if it lies on the ground. */
  private record Flat(Tile of, BlockState[][] seen) {}

  private static final Map<Workshop.Name, Flat> TILES = new HashMap<>();

  private Pictures() {}

  static Block block(String name) {
    return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(name));
  }

  static String name(String block) {
    return block(block).getName().getString();
  }

  /** The block as it looks in an inventory. A few, like potted plants, aren't in any. */
  static void block(GuiGraphicsExtractor g, Block b, int x, int y) {
    ItemStack item = new ItemStack(b);
    if (item.isEmpty()) sprite(g, b.defaultBlockState(), x + 1, y + 1, 14, 14);
    else g.item(item, x, y);
  }

  private static void sprite(GuiGraphicsExtractor g, BlockState s, int x, int y, int w, int h) {
    var look =
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(s);
    int color = 0xFF000000 | s.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col;
    boolean gray = s.is(net.minecraft.tags.BlockTags.LEAVES) || s.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK);
    g.blitSprite(GuiPipeline.TEXTURED, look.sprite(), x, y, w, h, gray ? color : -1);
  }

  static void tile(
      GuiGraphicsExtractor g, Workshop.Name name, Tile tile, int x, int y, int size) {
    Flat flat = TILES.get(name);
    if (flat == null || flat.of != tile) {
      flat = new Flat(tile, flat(tile));
      TILES.put(name, flat);
    }
    g.fill(x, y, x + size, y + size, Look.SKY);
    int wide = flat.seen.length;
    int high = flat.seen[0].length;
    float one = (float) size / Math.max(wide, high);
    float left = x + (size - wide * one) / 2;
    float top = y + (size - high * one) / 2;
    for (int i = 0; i < wide; i++)
      for (int j = 0; j < high; j++) {
        BlockState s = flat.seen[i][j];
        if (s == null) continue;
        AABB shape = shape(s);
        int x0 = Math.round(left + (float) (i + shape.minX) * one);
        int x1 = Math.round(left + (float) (i + shape.maxX) * one);
        int y0 = Math.round(top + (float) (j + 1 - shape.maxY) * one);
        int y1 = Math.round(top + (float) (j + 1 - shape.minY) * one);
        sprite(g, s, x0, y0, Math.max(1, x1 - x0), Math.max(1, y1 - y0));
      }
  }

  private static AABB shape(BlockState s) {
    var shape = s.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    return shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
  }

  private static BlockState[][] flat(Tile t) {
    Vec3i s = t.size();
    boolean above = s.getY() < s.getZ() && !t.kind().equals("Walls");
    BlockState[][] out = new BlockState[s.getX()][above ? s.getZ() : s.getY()];
    // Blocks come lowest and furthest back first, so the ones seen last are in front.
    t.blocks()
        .forEach(
            (p, b) -> {
              if (b.isAir()) return;
              if (above) out[p.getX()][p.getZ()] = b;
              else out[p.getX()][s.getY() - 1 - p.getY()] = b;
            });
    return out;
  }
}
