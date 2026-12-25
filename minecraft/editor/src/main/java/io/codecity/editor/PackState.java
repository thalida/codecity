package io.codecity.editor;

import io.codecity.core.pack.PackDraft;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/**
 * Everything in a pack at one moment. It never changes, so undo is going back to an earlier one, and
 * the menus can read it while the world moves on.
 */
record PackState(Map<String, Tile> tiles, Map<String, CompoundTag> layouts, String pack) {
  PackState {
    tiles = java.util.Collections.unmodifiableMap(new TreeMap<>(tiles));
    layouts = java.util.Collections.unmodifiableMap(new TreeMap<>(layouts));
  }

  /** What a pack that has never been saved has in the project. */
  static final PackState NOTHING = new PackState(Map.of(), Map.of(), "");

  PackDraft draft() {
    return PackDraft.read(pack);
  }

  PackState edit(Consumer<PackDraft> change) {
    PackDraft draft = draft();
    change.accept(draft);
    return new PackState(tiles, layouts, draft.write());
  }

  PackState with(String name, Tile tile) {
    Map<String, Tile> next = new TreeMap<>(tiles);
    if (tile == null) next.remove(name);
    else next.put(name, tile);
    return new PackState(next, layouts, pack);
  }

  PackState renameTile(String from, String to) {
    if (tiles.containsKey(to)) throw new IllegalArgumentException(to + " is already used");
    return with(to, tiles.get(from)).with(from, null);
  }

  /** Renames a label wherever it is: in the list, palettes, layouts, tiles and on blocks. */
  PackState renameLabel(String from, String to) {
    return edit(d -> d.renameLabel(from, to)).relabel(from, to);
  }

  /** Removes a label everywhere. With another to take over, whatever had it gets that one. */
  PackState removeLabel(String label, String instead) {
    if (instead == null) return edit(d -> d.removeLabel(label)).relabel(label, null);
    return edit(d -> d.replaceLabel(label, instead)).relabel(label, instead);
  }

  private PackState relabel(String from, String to) {
    UnaryOperator<String> now = l -> l.equals(from) ? to : l;
    Map<String, Tile> nextTiles = new HashMap<>();
    tiles.forEach((name, t) -> nextTiles.put(name, relabel(t, now)));
    Map<String, CompoundTag> nextLayouts = new HashMap<>();
    layouts.forEach((name, l) -> nextLayouts.put(name, relabel(l, from, to)));
    return new PackState(nextTiles, nextLayouts, pack);
  }

  private static Tile relabel(Tile t, UnaryOperator<String> now) {
    Map<BlockPos, CompoundTag> marks = new HashMap<>();
    t.marks()
        .forEach(
            (at, mark) -> {
              CompoundTag next = mark.copy();
              String label = mark.getStringOr(Tile.LABEL, null);
              if (label != null) {
                // The rest of a mark only says how its label behaves, so it goes with it.
                if (now.apply(label) == null) return;
                next.putString(Tile.LABEL, now.apply(label));
              }
              marks.put(at, next);
            });
    List<String> labels =
        t.labels().stream().map(now).filter(java.util.Objects::nonNull).distinct().toList();
    return new Tile(t.size(), t.blocks(), marks, t.about()).withLabels(labels);
  }

  private static CompoundTag relabel(CompoundTag layout, String from, String to) {
    CompoundTag next = layout.copy();
    for (var t : next.getListOrEmpty("blocks")) {
      CompoundTag labels = labels((CompoundTag) t);
      if (!labels.contains(from)) continue;
      Tag percent = labels.get(from);
      double both = labels.getDoubleOr(from, 0) + labels.getDoubleOr(to == null ? "" : to, 0);
      labels.remove(from);
      if (to == null) continue;
      if (labels.contains(to)) labels.putDouble(to, both);
      else labels.put(to, percent);
    }
    return next;
  }

  private static CompoundTag labels(CompoundTag block) {
    return block.getCompoundOrEmpty("nbt").getCompoundOrEmpty("labels");
  }

  static boolean uses(CompoundTag layout, String label) {
    return layout.getListOrEmpty("blocks").stream()
        .anyMatch(t -> labels((CompoundTag) t).contains(label));
  }

  PackState withLayout(String name, CompoundTag layout) {
    Map<String, CompoundTag> next = new TreeMap<>(layouts);
    if (layout == null) next.remove(name);
    else next.put(name, layout);
    return new PackState(tiles, next, pack);
  }

  static ListTag list(List<String> words) {
    ListTag out = new ListTag();
    for (String w : words) out.add(StringTag.valueOf(w));
    return out;
  }
}
