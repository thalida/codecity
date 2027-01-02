package io.codecity.mod.pack;

import io.codecity.core.pack.Badge;
import io.codecity.core.pack.Choose;
import io.codecity.core.facts.Eras;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.Timeline;
import io.codecity.core.settings.SettingsLoader;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The packs cities are built from, by their eras, oldest first. A pack without an era isn't used.
 */
public record Packs(List<List<BuildingPack>> styles) {
  private static final Logger LOG = LoggerFactory.getLogger("CodeCity");
  private static final String PACK = "codecity/pack";
  private static final String JSON = ".json";
  private static final String NBT = ".nbt";

  /** Reads every pack in the game's data. One that can't be read is left out. */
  public static Packs read(ResourceManager data, HolderGetter<Block> blocks) {
    Map<Integer, List<BuildingPack>> found = new TreeMap<>();
    new TreeMap<>(data.listResources(PACK, id -> id.getPath().endsWith(JSON)))
        .forEach(
            (id, file) -> {
              try {
                BuildingPack pack = pack(data, blocks, id, file);
                pack.draft()
                    .era()
                    .ifPresent(n -> found.computeIfAbsent(n, k -> new ArrayList<>()).add(pack));
              } catch (IOException | RuntimeException e) {
                LOG.error("Can't read the building pack {}", id, e);
              }
            });
    return new Packs(List.copyOf(found.values()));
  }

  /** In how many weeks a file has to be edited for each. */
  public Eras eras() {
    return isEmpty() ? Timeline.NONE.eras() : Eras.spaced(styles.size(), SettingsLoader.lastEra());
  }

  private static BuildingPack pack(
      ResourceManager data, HolderGetter<Block> blocks, Identifier id, Resource file)
      throws IOException {
    String path = id.getPath();
    String folder =
        "structure" + path.substring(PACK.length(), path.length() - JSON.length()) + "/";
    PackDraft draft;
    try (Reader in = file.openAsReader()) {
      draft = PackDraft.read(in.readAllAsString());
    }
    Map<String, Building> buildings = new TreeMap<>();
    var saved =
        data.listResources(
            folder.substring(0, folder.length() - 1),
            i -> i.getNamespace().equals(id.getNamespace()) && i.getPath().endsWith(NBT));
    for (var e : saved.entrySet()) {
      String name = e.getKey().getPath();
      name = name.substring(folder.length(), name.length() - NBT.length());
      try (InputStream in = e.getValue().open()) {
        buildings.put(
            name, Building.read(NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap()), blocks));
      }
    }
    return new BuildingPack(buildings, draft);
  }

  /** What cards say about every era, where packs that share one take the first one's words. */
  public Timeline timeline() {
    List<Badge> all = new ArrayList<>();
    for (List<BuildingPack> style : styles)
      all.add(style.getFirst().draft().badge(all.size()));
    return isEmpty() ? Timeline.NONE : new Timeline(all, eras());
  }

  public boolean isEmpty() {
    return styles.isEmpty();
  }

  /** The pack for a file in this style. Packs of the same era share its files evenly. */
  public BuildingPack pack(int style, long file) {
    return Choose.one(styles.get(style), p -> 1, file, 4).orElseThrow();
  }
}
