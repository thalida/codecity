package io.codecity.editor;

import io.codecity.core.pack.PackDraft;
import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.BuildingPack;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/**
 * Everything in a pack at one moment. It never changes, so undo is going back to an earlier one, and
 * the menus can read it while the world moves on.
 */
record PackState(Map<String, Building> buildings, String pack) {
  PackState {
    buildings = java.util.Collections.unmodifiableMap(new TreeMap<>(buildings));
  }

  /** What a pack that has never been saved has in the project. */
  static final PackState NOTHING = new PackState(Map.of(), "");

  PackDraft draft() {
    return PackDraft.read(pack);
  }

  BuildingPack made() {
    return new BuildingPack(buildings, draft());
  }

  PackState edit(Consumer<PackDraft> change) {
    PackDraft draft = draft();
    change.accept(draft);
    return new PackState(buildings, draft.write());
  }

  PackState with(String name, Building building) {
    Map<String, Building> next = new TreeMap<>(buildings);
    if (building == null) next.remove(name);
    else next.put(name, building);
    return new PackState(next, pack);
  }

  PackState rename(String from, String to) {
    if (buildings.containsKey(to)) throw new IllegalArgumentException(to + " is already used");
    return with(to, buildings.get(from)).with(from, null);
  }

  /** Renames a label wherever it is: in the list, palettes and on blocks. */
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
    Map<String, Building> all = new HashMap<>();
    buildings.forEach((name, b) -> all.put(name, relabel(b, now)));
    return new PackState(all, pack);
  }

  private static Building relabel(Building b, UnaryOperator<String> now) {
    Map<BlockPos, CompoundTag> marks = new HashMap<>();
    b.marks()
        .forEach(
            (at, mark) -> {
              CompoundTag next = mark.copy();
              String label = mark.getStringOr(Building.LABEL, null);
              if (label != null) {
                // The rest of a mark only says how its label behaves, so it goes with it.
                if (now.apply(label) == null) return;
                next.putString(Building.LABEL, now.apply(label));
              }
              marks.put(at, next);
            });
    return new Building(b.size(), b.ground(), b.blocks(), marks, b.about());
  }
}
