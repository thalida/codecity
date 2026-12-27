package io.codecity.editor;

import io.codecity.core.pack.Palette;
import io.codecity.mod.OldLantern;
import io.codecity.mod.pack.Building;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Small pictures of blocks and buildings for the menus. */
final class Pictures {
  /** A building seen flat from its front. */
  private record Flat(Building of, BlockState[][] seen) {}

  private static final Map<Workshop.Name, Flat> FRONTS = new HashMap<>();

  private Pictures() {}

  static Block block(String name) {
    if (name.equals(Palette.WALL)) return block("cyan_concrete");
    return BuiltInRegistries.BLOCK.getValue(Identifier.parse(name.split("\\[")[0]));
  }

  static String name(String block) {
    if (block.equals(Palette.WALL)) return "The file's wall color";
    return name(block(block)) + (isLight(block) ? " " + brightness(block) : "");
  }

  static boolean isLight(String block) {
    return block(block) == Blocks.LIGHT || block(block) == OldLantern.BLOCK;
  }

  /** How bright a palette's light is, from 0 to 15. */
  static int brightness(String light) {
    int at = light.indexOf('=');
    return at < 0 ? block(light).defaultBlockState().getLightEmission() : Ui.number(light.substring(at + 1).replace("]", ""));
  }

  /** Air is how a palette says that nothing goes there. */
  static String name(Block b) {
    return b == Blocks.AIR ? "Nothing" : b.getName().getString();
  }

  /** The block as it looks in an inventory. A few, like potted plants, aren't in any. */
  static void block(GuiGraphicsExtractor g, Block b, int x, int y) {
    if (b == Blocks.AIR) {
      g.outline(x + 2, y + 2, 12, 12, Look.HINT);
      return;
    }
    ItemStack item = new ItemStack(b);
    if (item.isEmpty()) sprite(g, b.defaultBlockState(), x + 1, y + 1, 14, 14);
    else g.item(item, x, y);
  }

  private static void sprite(GuiGraphicsExtractor g, BlockState s, int x, int y, int w, int h) {
    var look =
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(s);
    int color = 0xFF000000 | s.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col;
    boolean gray = s.is(net.minecraft.tags.BlockTags.LEAVES) || s.is(Blocks.GRASS_BLOCK);
    g.blitSprite(GuiPipeline.TEXTURED, look.sprite(), x, y, w, h, gray ? color : -1);
  }

  static void building(
      GuiGraphicsExtractor g, Workshop.Name name, Building of, int x, int y, int size) {
    Flat flat = FRONTS.get(name);
    if (flat == null || flat.of != of) {
      flat = new Flat(of, flat(of));
      FRONTS.put(name, flat);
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

  private static BlockState[][] flat(Building b) {
    BlockState[][] out = new BlockState[b.size().getX()][b.size().getY()];
    // Blocks come lowest and furthest back first, so the ones seen last are in front.
    b.blocks().forEach((p, s) -> out[p.getX()][b.size().getY() - 1 - p.getY()] = s);
    return out;
  }
}
