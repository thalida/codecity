package io.codecity.mod;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import io.codecity.core.city.City;
import io.codecity.core.city.CityStreet;
import io.codecity.core.pack.Badge;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.CityMap.Kind;
import io.codecity.core.render.Relief;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.mod.pack.AirNames;
import io.codecity.mod.pack.Builder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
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
  /** The first city's map. The others are counted down from it, far from the game's own. */
  private static final int FIRST = Integer.MAX_VALUE - 1;
  /** Where a map shows nothing but its paper. */
  private static final int SKY = -1;
  private static final String LENT = "codecity.lent";
  private static final Map<Integer, Byte> NEAREST = new ConcurrentHashMap<>();

  /** Slow for a big city, and the same for everyone who comes to it. */
  private static final Cache<CityDrawing, CityMap> MAPS =
      CacheBuilder.newBuilder().weakKeys().build();
  private static final LoadingCache<CityMap, byte[]> PICTURES =
      CacheBuilder.newBuilder().weakKeys().build(CacheLoader.from(CityMaps::paint));

  private CityMaps() {}

  /** Counted down from the top, far from the numbers a world gives its own maps. */
  static MapId id(ResourceKey<Level> world) {
    return id(CityWorlds.number(world));
  }

  static MapId id(int number) {
    return new MapId(FIRST - number);
  }

  static CityMapSent of(
      MinecraftServer server, ResourceKey<Level> world, CityDrawing drawing) {
    try {
      return new CityMapSent(world, id(world), MAPS.get(drawing, () -> draw(server, drawing)));
    } catch (ExecutionException e) {
      throw new IllegalStateException("The map can't be drawn", e);
    }
  }

  /** Of a saved city that nobody is in, so nothing big is held on to for it. */
  static CityMap of(MinecraftServer server, City city) {
    var blocks = server.registryAccess().lookupOrThrow(Registries.BLOCK);
    return draw(
        server,
        CityDrawing.of(
            city, CodeCityMod.services(server).packs(), new Builder(blocks),
            server.registryAccess()));
  }

  private static CityMap draw(MinecraftServer server, CityDrawing drawing) {
    // You can walk past the land that is the city's own, and the map goes along.
    Relief relief = drawing.ground().relief((int) SettingsLoader.mapDistance());
    Map<CityStreet, CityStreets.Entrance> streets = new HashMap<>();
    drawing.streets().entrances().forEach(e -> streets.put(e.street().street(), e));
    return CityMap.of(
        drawing.city(), drawing.ground().land(), b -> era(drawing.buildings().badge(b)), CityMaps::leaves,
        s -> streets.containsKey(s) ? era(streets.get(s).badge()) : era(Badge.NONE),
        s -> streets.containsKey(s) ? streets.get(s).wear() : 0,
        things(server, drawing), relief);
  }

  /** What else there is in the world that helps someone find their way. */
  private static List<CityMap.Thing> things(MinecraftServer server, CityDrawing drawing) {
    List<CityMap.Thing> out = new ArrayList<>();
    drawing.ground().water().forEach(r -> out.add(new CityMap.Thing(Kind.WATER, r)));
    drawing.ground().falls().forEach(r -> out.add(new CityMap.Thing(Kind.FALLS, r)));
    for (CityStreets.Entrance e : drawing.streets().entrances()) {
      BlockRect at = drawing.gates().get(e.street().street().path());
      if (at != null) out.add(new CityMap.Thing(Kind.GATE, at, era(e.badge())));
    }
    out.add(
        new CityMap.Thing(Kind.PORTAL, MapRoom.wayBack(server, drawing.city().plaza())));
    drawing.ground().benches().forEach(b -> out.add(new CityMap.Thing(Kind.BENCH, b.seat())));
    return out;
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
    int[] dots = map.picture(SIZE, SKY);
    byte[] colors = new byte[dots.length];
    for (int i = 0; i < dots.length; i++)
      if (dots[i] != SKY) colors[i] = NEAREST.computeIfAbsent(dots[i], CityMaps::nearest);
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

  /** A repo's map, which works the same on a wall and in someone's hand. */
  static ItemStack item(MapId id, String repo) {
    ItemStack map = new ItemStack(Items.FILLED_MAP);
    map.set(DataComponents.MAP_ID, id);
    map.set(
        DataComponents.CUSTOM_NAME, Component.literal(repo).withStyle(s -> s.withItalic(false)));
    return map;
  }

  static boolean has(ServerPlayer player, MapId id) {
    return player.getInventory().contains(i -> id.equals(i.get(DataComponents.MAP_ID)));
  }

  /** Puts something in someone's hands, or at their feet if they have no room. */
  static void hand(ServerPlayer player, ItemStack item) {
    player.getInventory().placeItemBackInInventory(item, Prediction.SERVER_ONLY);
  }

  /** Whoever is in a city without its map gets one for as long as they are there. */
  static void lend(ServerPlayer player, MapId id, String repo) {
    if (!SettingsLoader.givesMap() || has(player, id)) return;
    ItemStack map = item(id, repo);
    CompoundTag lent = new CompoundTag();
    lent.putBoolean(LENT, true);
    map.set(DataComponents.CUSTOM_DATA, CustomData.of(lent));
    map.set(
        DataComponents.LORE,
        new ItemLore(
            List.of(
                Component.literal("Yours while you're in this city")
                    .withStyle(ChatFormatting.GRAY))));
    // The other hand stays free for a rocket.
    if (player.getOffhandItem().isEmpty()) player.setItemInHand(InteractionHand.OFF_HAND, map);
    else hand(player, map);
  }

  /** Takes back what was lent anywhere else than where someone is now. */
  static void takeBack(ServerPlayer player) {
    MapId here = id(player.level().dimension());
    var all = player.getInventory();
    for (int i = 0; i < all.getContainerSize(); i++)
      if (isLent(all.getItem(i)) && !here.equals(all.getItem(i).get(DataComponents.MAP_ID)))
        all.setItem(i, ItemStack.EMPTY);
  }

  private static boolean isLent(ItemStack item) {
    CustomData data = item.get(DataComponents.CUSTOM_DATA);
    return isOne(item) && data != null && data.copyTag().contains(LENT);
  }
}
