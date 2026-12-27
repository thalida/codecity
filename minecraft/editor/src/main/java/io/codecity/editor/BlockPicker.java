package io.codecity.editor;

import io.codecity.core.pack.Palette;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Picks a block the way the creative inventory does: by its tabs, or by searching. */
final class BlockPicker implements EditorScreen.PopUp {
  private static final int CELL = 18;
  private static final int ACROSS = 14;
  private static final int DOWN = 9;

  private record Group(String name, Block icon, List<Block> blocks) {}

  private final EditorScreen ui;
  private final Consumer<String> then;
  private final List<Group> groups = new ArrayList<>();
  private Group open;
  private String search = "";

  BlockPicker(EditorScreen ui, Consumer<String> then) {
    this.ui = ui;
    this.then = then;
    Minecraft mc = Minecraft.getInstance();
    CreativeModeTabs.tryRebuildTabContents(
        mc.level.enabledFeatures(), true, mc.level.registryAccess());
    Set<Block> seen = new LinkedHashSet<>();
    for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
      if (tab.getType() != CreativeModeTab.Type.CATEGORY) continue;
      Set<Block> blocks = new LinkedHashSet<>();
      for (var item : tab.getDisplayItems())
        if (item.getItem() instanceof BlockItem b) blocks.add(b.getBlock());
      if (blocks.isEmpty()) continue;
      seen.addAll(blocks);
      groups.add(
          new Group(
              tab.getDisplayName().getString(), blocks.iterator().next(), List.copyOf(blocks)));
    }
    // Potted plants, wall torches and the like are never in an inventory.
    List<Block> rest = new ArrayList<>();
    for (Block b : BuiltInRegistries.BLOCK)
      if (!seen.contains(b) && b != Ground.BLOCK
          && (b == Blocks.AIR || !b.defaultBlockState().isAir())) rest.add(b);
    groups.add(new Group("Not in the inventory", rest.get(1), rest));
    open = groups.getFirst();
    ui.scrollBack("picker");
  }

  @Override
  public void draw() {
    int w = ACROSS * CELL + 24;
    int h = DOWN * CELL + 80;
    int x = (ui.width - w) / 2;
    int y = (ui.height - h) / 2;
    ui.frame(x, y, w, h);
    int at = x + 8;
    for (Group group : groups) {
      boolean on = search.isEmpty() && group == open;
      ui.box(at, y + 8, 22, 20, on ? Look.YELLOW : ui.hovers(at, y + 8, 22, 20) ? Look.ROW_ON : Look.ROW);
      Pictures.block(ui.g, group.icon, at + 3, y + 10);
      ui.tip(group.name, at, y + 8, 22, 20);
      ui.spot(
          at, y + 8, 22, 20, group.name,
          () -> {
            open = group;
            search = "";
            ui.type("Search blocks", "");
            ui.scrollBack("picker");
          });
      at += 24;
    }
    ui.button("\u00d7", x + w - 26, y + 8, 18, Ui.Style.PLAIN, ui::close);
    ui.field(
        "Search blocks", x + 8, y + 34, w - 16, search, "Search all blocks",
        s -> {
          if (!s.equals(search)) ui.scrollBack("picker");
          search = s;
        },
        null);
    List<Block> show = open.blocks;
    if (!search.isBlank()) {
      show = new ArrayList<>();
      for (Group group : groups)
        for (Block b : group.blocks)
          if (Pictures.name(b).toLowerCase().contains(search.strip().toLowerCase())
              && !show.contains(b)) show.add(b);
    }
    int top = ui.scroll("picker", x + 8, y + 58, w - 16, DOWN * CELL);
    int i = 0;
    for (Block b : show) {
      int cx = x + 8 + i % ACROSS * CELL;
      int cy = top + i / ACROSS * CELL;
      i++;
      if (cy < y + 58 - CELL || cy > y + h) continue;
      String name = Pictures.name(b);
      boolean over = ui.hovers(cx, cy, CELL, CELL);
      ui.box(cx, cy, CELL - 1, CELL - 1, over ? 0xFF8A96A6 : Look.FIELD);
      Pictures.block(ui.g, b, cx, cy);
      ui.tip(name, cx, cy, CELL, CELL);
      ui.spot(
          cx, cy, CELL, CELL, name,
          () -> {
            ui.close();
            then.accept(BuiltInRegistries.BLOCK.getKey(b).toShortString());
          });
    }
    ui.endScroll(top + (i + ACROSS - 1) / ACROSS * CELL);
    String says = i == 0 ? "No block is called that" : search.isBlank() ? open.name : "";
    ui.text(says, x + 8, y + h - 15, Look.QUIET);
    ui.button(
        Pictures.name(Palette.WALL), x + w - 138, y + h - 20, 130, Ui.Style.PLAIN,
        () -> {
          ui.close();
          then.accept(Palette.WALL);
        });
  }
}
