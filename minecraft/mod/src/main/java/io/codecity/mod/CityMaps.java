package io.codecity.mod;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import io.codecity.core.city.CityStreet;
import io.codecity.core.pack.Badge;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.Relief;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.mod.pack.AirNames;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * Each city's map, an ordinary Minecraft map with the whole city on it, so it still shows in an item
 * frame or far from the city.
 */
public final class CityMaps {
  private static final int SIZE = 128;
  private static final Map<Integer, Byte> NEAREST = new ConcurrentHashMap<>();

  /** Slow for a big city, and the same for everyone who comes to it. */
  private static final LoadingCache<CityDrawing, CityMap> MAPS =
      CacheBuilder.newBuilder().weakKeys().build(CacheLoader.from(CityMaps::draw));
  private static final LoadingCache<CityMap, byte[]> PICTURES =
      CacheBuilder.newBuilder().weakKeys().build(CacheLoader.from(CityMaps::paint));

  private CityMaps() {}

  /** Counted down from the top, far from the numbers a world gives its own maps. */
  static MapId id(ResourceKey<Level> world) {
    return new MapId(Integer.MAX_VALUE - 1 - CityWorlds.number(world));
  }

  static CityMapSent of(ResourceKey<Level> world, CityDrawing drawing) {
    return new CityMapSent(world, id(world), MAPS.getUnchecked(drawing));
  }

  private static CityMap draw(CityDrawing drawing) {
    // You can walk past the land that is the city's own, and the map goes along.
    Relief relief = drawing.ground().relief((int) SettingsLoader.mapDistance());
    Map<CityStreet, CityStreets.Entrance> streets = new HashMap<>();
    drawing.streets().entrances().forEach(e -> streets.put(e.street().street(), e));
    return CityMap.of(
        drawing.city(), b -> era(drawing.buildings().badge(b)), CityMaps::leaves,
        s -> streets.containsKey(s) ? era(streets.get(s).badge()) : era(Badge.NONE),
        s -> streets.containsKey(s) ? streets.get(s).wear() : 0, relief);
  }

  private static int era(Badge badge) {
    return badge.color().isEmpty() ? SettingsLoader.fileCardBar() : Integer.decode(badge.color());
  }

  /** The game's own map color for a tree's leaves, or for the snow on them. */
  private static int leaves(CityTree t) {
    TreeLook look = SettingsLoader.trees();
    boolean snowy = look.form(t.grown(), t.when()).snow() >= 0.5;
    Block shows = Block.byItem(
            AirNames.item(snowy ? look.litter(t.when(), 0.5) : look.leaves(t.when())));
    return shows.defaultMapColor().col;
  }

  /** The city's picture in the colors a Minecraft map has. */
  static byte[] picture(CityMap map) {
    return PICTURES.getUnchecked(map).clone();
  }

  private static byte[] paint(CityMap map) {
    int[] dots = map.picture(SIZE, CityMap.GRASS);
    byte[] colors = new byte[dots.length];
    for (int i = 0; i < dots.length; i++)
      colors[i] = NEAREST.computeIfAbsent(dots[i], CityMaps::nearest);
    return colors;
  }

  private static byte nearest(int rgb) {
    byte best = 0;
    long least = Long.MAX_VALUE;
    for (int id = 1; id < 64; id++) {
      MapColor color = MapColor.byId(id);
      if (color == MapColor.NONE) continue;
      for (MapColor.Brightness b : MapColor.Brightness.values()) {
        long off = 0;
        int has = color.calculateARGBColor(b);
        for (int shift = 0; shift <= 16; shift += 8) {
          long d = (rgb >> shift & 255) - (has >> shift & 255);
          off += d * d;
        }
        if (off >= least) continue;
        least = off;
        best = color.getPackedId(b);
      }
    }
    return best;
  }

  /** Every map of the city, wherever it is, shows this picture from now on. */
  static void save(ServerPlayer player, ResourceKey<Level> world, byte[] picture) {
    MapItemSavedData saved = player.level().getMapData(id(world));
    if (saved != null
        && saved.dimension.equals(world)
        && Arrays.equals(saved.colors, picture)) return;
    MapItemSavedData fresh =
        MapItemSavedData.createFresh(0, 0, (byte) 0, false, false, world).locked();
    fresh.colors = picture;
    fresh.setDirty();
    player.level().setMapData(id(world), fresh);
  }

  /** Whether it's a city's map, not one of the game's own. */
  public static boolean isOne(ItemStack item) {
    return isOne(item.get(DataComponents.MAP_ID));
  }

  static boolean isOne(MapId id) {
    return id != null && id.id() > Integer.MAX_VALUE / 2;
  }

  /**
   * Turns the map a player carries to where they are now.
   *
   * @param gives whether they get one if they have none
   */
  static void turn(ServerPlayer player, MapId id, String city, boolean gives) {
    boolean has = false;
    for (ItemStack item : player.getInventory())
      if (isOne(item)) {
        show(item, id, city);
        has = true;
      }
    if (has || !gives || !SettingsLoader.givesMap()) return;
    ItemStack map = new ItemStack(Items.FILLED_MAP);
    show(map, id, city);
    map.set(
        DataComponents.LORE,
        new ItemLore(
            List.of(
                Component.literal(
                        (SettingsLoader.mapReveal() > 0 ? "Fills in as you walk. " : "")
                            + "Right-click for all of it")
                    .withStyle(ChatFormatting.GRAY))));
    player.getInventory().add(map);
  }

  private static void show(ItemStack map, MapId id, String city) {
    map.set(DataComponents.MAP_ID, id);
    map.set(DataComponents.ITEM_NAME, Component.literal("Map of " + city));
  }
}
