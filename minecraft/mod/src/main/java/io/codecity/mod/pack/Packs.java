package io.codecity.mod.pack;

import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.pack.Choose;
import io.codecity.core.pack.Eras;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.PackDraft.Ages;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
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
 * The packs cities are built from, by the file ages each is for, oldest first. A pack without ages
 * isn't used.
 */
public record Packs(List<Ages> ages, List<List<BuildingPack>> styles) {
  private static final Logger LOG = LoggerFactory.getLogger("CodeCity");
  private static final String PACK = "codecity/pack";
  private static final String JSON = ".json";
  private static final String NBT = ".nbt";
  private static final Comparator<Ages> OLDEST_FIRST =
      Comparator.comparingInt(Ages::from).thenComparingInt(Ages::to).reversed();

  /** Reads every pack in the game's data. One that can't be read is left out. */
  public static Packs read(ResourceManager data, HolderGetter<Block> blocks) {
    Map<Ages, List<BuildingPack>> found = new TreeMap<>(OLDEST_FIRST);
    new TreeMap<>(data.listResources(PACK, id -> id.getPath().endsWith(JSON)))
        .forEach(
            (id, file) -> {
              try {
                BuildingPack pack = pack(data, blocks, id, file);
                pack.draft()
                    .ages()
                    .ifPresent(a -> found.computeIfAbsent(a, k -> new ArrayList<>()).add(pack));
              } catch (IOException | RuntimeException e) {
                LOG.error("Can't read the building pack {}", id, e);
              }
            });
    return new Packs(List.copyOf(found.keySet()), List.copyOf(found.values()));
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

  /** Which of these styles each file and folder of a city gets. */
  public Eras eras(City city) {
    return new Eras(city.buildings().stream().map(b -> b.facts().created()).toList(), ages);
  }

  /** The pack for a file in this style. Packs for the same ages share its files evenly. */
  public BuildingPack pack(int style, long file) {
    return Choose.one(styles.get(style), p -> 1, file, 4).orElseThrow();
  }
}
