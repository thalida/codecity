package io.codecity.mod;

import io.codecity.core.amount.Fade;
import io.codecity.core.amount.Scale;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.city.FileIcons;
import io.codecity.core.facts.Amounts;
import io.codecity.core.facts.Eras;
import io.codecity.core.facts.FileFacts;
import io.codecity.core.facts.FolderFacts;
import io.codecity.core.facts.Kind;
import io.codecity.core.facts.Landmark;
import io.codecity.core.facts.Work;
import io.codecity.core.pack.Air;
import io.codecity.core.pack.Badge;
import io.codecity.core.pack.Timeline;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.CityMap;
import io.codecity.core.render.Grounds;
import io.codecity.core.settings.SettingsLoader;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * Tells a player's game which icons and street names float in the city they're in.
 *
 * @param repo where its files are from
 * @param branch null for the repo's usual one
 * @param today the day its cards count from, which is when its repo was scanned
 * @param eras every one its packs have
 * @param sign the name over the way to somewhere else
 * @param finds what the map marks
 * @param amounts from the smallest to the biggest of everything in the repo
 */
public record CityIcons(
    ResourceKey<Level> world, String repo, String branch, long today, List<Icon> icons,
    List<Street> streets, Gem gem, Timeline eras, Sign sign, List<Find> finds,
    Amounts amounts)
    implements CustomPacketPayload {
  private static final StreamCodec<ByteBuf, Scale> SCALE =
      StreamCodec.composite(
          ByteBufCodecs.DOUBLE, Scale::low,
          ByteBufCodecs.DOUBLE, Scale::usual,
          ByteBufCodecs.DOUBLE, Scale::high,
          Scale::new);
  static final StreamCodec<ByteBuf, Amounts> AMOUNTS =
      StreamCodec.composite(
          SCALE, Amounts::bytes,
          SCALE, Amounts::lines,
          SCALE, Amounts::inside,
          SCALE, Amounts::beside,
          SCALE, Amounts::changed,
          SCALE, Amounts::commits,
          Amounts::new);

  private static final StreamCodec<ByteBuf, BlockRect> BASE =
      StreamCodec.composite(
          ByteBufCodecs.VAR_INT, BlockRect::minX,
          ByteBufCodecs.VAR_INT, BlockRect::minZ,
          ByteBufCodecs.VAR_INT, BlockRect::maxX,
          ByteBufCodecs.VAR_INT, BlockRect::maxZ,
          BlockRect::new);
  private static final StreamCodec<ByteBuf, Work> WORK =
      StreamCodec.composite(
          known(ByteBufCodecs.VAR_INT), Work::weeks,
          ByteBufCodecs.VAR_INT, Work::style,
          ByteBufCodecs.DOUBLE, Work::part,
          ByteBufCodecs.VAR_INT, Work::left,
          ByteBufCodecs.DOUBLE, Work::wear,
          known(ByteBufCodecs.VAR_LONG), Work::edited,
          known(ByteBufCodecs.VAR_LONG), Work::usual,
          Work::new);

  private static final StreamCodec<ByteBuf, FileFacts> FILE =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, FileFacts::path,
          ByteBufCodecs.idMapper(i -> Kind.values()[i], Kind::ordinal), FileFacts::kind,
          ByteBufCodecs.STRING_UTF8, FileFacts::icon,
          ByteBufCodecs.STRING_UTF8, FileFacts::color,
          known(ByteBufCodecs.VAR_LONG), FileFacts::bytes,
          known(ByteBufCodecs.VAR_INT), FileFacts::lines,
          known(ByteBufCodecs.VAR_INT), FileFacts::wide,
          known(ByteBufCodecs.VAR_INT), FileFacts::high,
          known(ByteBufCodecs.VAR_LONG), FileFacts::created,
          WORK, FileFacts::work,
          FileFacts::new);

  private static final StreamCodec<ByteBuf, FolderFacts> FOLDER =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, FolderFacts::path,
          ByteBufCodecs.STRING_UTF8, FolderFacts::name,
          ByteBufCodecs.VAR_INT, FolderFacts::depth,
          ByteBufCodecs.VAR_INT, FolderFacts::inside,
          ByteBufCodecs.VAR_INT, FolderFacts::folders,
          ByteBufCodecs.VAR_INT, FolderFacts::beside,
          WORK, FolderFacts::work,
          FolderFacts::new);

  private static final StreamCodec<ByteBuf, Air.Drift> DRIFT =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, Air.Drift::particle,
          ByteBufCodecs.BOOL, Air.Drift::worn,
          Air.Drift::new);

  private static final StreamCodec<ByteBuf, Air.Touch> TOUCH =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, Air.Touch::blocks,
          ByteBufCodecs.STRING_UTF8, Air.Touch::sound,
          ByteBufCodecs.STRING_UTF8, Air.Touch::particle,
          Air.Touch::new);

  private static final StreamCodec<ByteBuf, Air.Arrival> ARRIVAL =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, Air.Arrival::sound,
          ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.VAR_INT),
          a -> new ArrayList<>(a.notes()),
          ByteBufCodecs.DOUBLE, Air.Arrival::apart,
          ByteBufCodecs.DOUBLE, Air.Arrival::fades,
          Air.Arrival::new);

  private static final StreamCodec<ByteBuf, Air> AIR =
      StreamCodec.composite(
          ByteBufCodecs.collection(ArrayList::new, DRIFT), a -> new ArrayList<>(a.drifts()),
          ByteBufCodecs.STRING_UTF8, Air::music,
          ByteBufCodecs.STRING_UTF8, Air::light,
          ByteBufCodecs.collection(ArrayList::new, TOUCH), a -> new ArrayList<>(a.touches()),
          ARRIVAL, Air::arrival,
          Air::new);

  private static final StreamCodec<ByteBuf, Badge> BADGE =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, Badge::era, ByteBufCodecs.STRING_UTF8, Badge::icon,
          ByteBufCodecs.STRING_UTF8, Badge::color,
          ByteBufCodecs.VAR_INT, Badge::at,
          Badge::new);

  private static final StreamCodec<ByteBuf, Timeline> TIMELINE =
      StreamCodec.composite(
          ByteBufCodecs.collection(ArrayList::new, BADGE), t -> new ArrayList<>(t.badges()),
          ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.VAR_INT),
          t -> new ArrayList<>(t.eras().from()),
          (badges, from) -> new Timeline(badges, new Eras(from)));

  private static final StreamCodec<ByteBuf, Grounds> GROUNDS =
      ByteBufCodecs.collection(ArrayList::new, BASE)
          .map(Grounds::new, g -> new ArrayList<>(g.parts()));

  /** Something that is null when nobody knows it. */
  static <T> StreamCodec<ByteBuf, T> known(StreamCodec<ByteBuf, T> is) {
    return ByteBufCodecs.optional(is).map(o -> o.orElse(null), Optional::ofNullable);
  }

  /**
   * One building and its file. The place is right over its upper part.
   *
   * @param doorX where its front door meets the street, on the ground
   * @param base its plot
   * @param built whether its building could be made
   */
  public record Icon(
      float x, float y, float z, float doorX, float doorY, float doorZ, BlockRect base,
      FileFacts facts, Badge badge, boolean built) {
    static final StreamCodec<ByteBuf, Icon> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.FLOAT, Icon::x,
            ByteBufCodecs.FLOAT, Icon::y,
            ByteBufCodecs.FLOAT, Icon::z,
            ByteBufCodecs.FLOAT, Icon::doorX,
            ByteBufCodecs.FLOAT, Icon::doorY,
            ByteBufCodecs.FLOAT, Icon::doorZ,
            BASE, Icon::base,
            FILE, Icon::facts,
            BADGE, Icon::badge,
            ByteBufCodecs.BOOL, Icon::built,
            Icon::new);
  }

  /**
   * One street, and the names over its entrance.
   *
   * @param y the top of the entrance
   * @param width how wide the street is
   * @param deep how far the entrance sticks out from under its top, to either side
   * @param out the name of the one it comes out on
   * @param way the direction out, as an angle around the vertical
   * @param grounds its road, and for the main street the ground people arrive on too
   * @param ground right on top of its road
   * @param air what its style fills the air with
   */
  public record Street(
      float x, float y, float z, float width, float deep, String out, float way,
      Grounds grounds, float ground, FolderFacts facts, Air air, Badge badge) {
    /** Whether it's the main street, which stands for the whole repo, as the gem does. */
    boolean isMain() {
      return facts.isRepo();
    }

    String path() {
      return facts.path();
    }

    String name() {
      return facts.name();
    }

    BlockRect road() {
      return grounds.main();
    }

    /** What its card calls it. */
    String kind() {
      return isMain() ? "Repo root" : "Folder";
    }

    /** The one on its card and in front of its name. */
    String icon() {
      return isMain() ? FileIcons.GEM : FileIcons.FOLDER;
    }

    /** The one someone is on or closest to, at any height. Where two meet it is the smaller one. */
    static Optional<Street> nearest(List<Street> all, Vec3 at) {
      return all.stream()
          .min(
              Comparator.comparingDouble((Street s) -> s.grounds.away(at.x, at.z))
                  .thenComparingLong(s -> s.road().area()));
    }

    /** Whether someone is on its ground, at any height. */
    boolean isOn(Vec3 at) {
      return grounds.isOn(at.x, at.z);
    }

    /** How many blocks it is to someone standing on the closest bit of it, up and down too. */
    double away(Vec3 from) {
      double off = Math.abs(from.y - ground) - Player.DEFAULT_EYE_HEIGHT;
      return Math.hypot(grounds.away(from.x, from.z), Math.max(0, off));
    }

    /** How much someone here is on it, from 0 as far off as its air reaches to 1. */
    double near(Vec3 from) {
      return Fade.far(away(from), 0, SettingsLoader.streetAirReach());
    }

    /** Whether someone is up over its entrance's top, or as high over a street without any. */
    boolean isOver(Vec3 eye) {
      return eye.y > Math.max(y, ground + width);
    }

    /** The ground of what stands at its start. */
    BlockRect entrance() {
      BlockRect road = road();
      double half = width / 2;
      return new BlockRect(
          Math.max(road.minX(), (int) Math.ceil(x - half - 0.5)),
          Math.max(road.minZ(), (int) Math.ceil(z - half - 0.5)),
          Math.min(road.maxX(), (int) Math.floor(x + half - 0.5) + 1),
          Math.min(road.maxZ(), (int) Math.floor(z + half - 0.5) + 1));
    }

    /** Whether someone is past its entrance. */
    boolean isIn(Vec3 at) {
      return (at.x - x) * Math.sin(way) + (at.z - z) * Math.cos(way) < 0;
    }

    /** Whether someone here is under its entrance, or right in front of it or behind it. */
    boolean isUnder(Vec3 at) {
      double aside = (at.x - x) * Math.cos(way) - (at.z - z) * Math.sin(way);
      return Math.abs(aside) <= width / 2 && at.y >= ground - 1 && at.y < y;
    }

    static final StreamCodec<ByteBuf, Street> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.FLOAT, Street::x,
            ByteBufCodecs.FLOAT, Street::y,
            ByteBufCodecs.FLOAT, Street::z,
            ByteBufCodecs.FLOAT, Street::width,
            ByteBufCodecs.FLOAT, Street::deep,
            ByteBufCodecs.STRING_UTF8, Street::out,
            ByteBufCodecs.FLOAT, Street::way,
            GROUNDS, Street::grounds,
            ByteBufCodecs.FLOAT, Street::ground,
            FOLDER, Street::facts,
            AIR, Street::air,
            BADGE, Street::badge,
            Street::new);
  }

  /**
   * Where the city's gem hangs.
   *
   * @param y the top of the gate under it
   * @param street how wide the main street is
   * @param name the city's, floating over it
   * @param landing the ground people arrive on
   */
  public record Gem(float x, float y, float z, float street, String name, BlockRect landing) {
    static final StreamCodec<ByteBuf, Gem> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.FLOAT, Gem::x,
            ByteBufCodecs.FLOAT, Gem::y,
            ByteBufCodecs.FLOAT, Gem::z,
            ByteBufCodecs.FLOAT, Gem::street,
            ByteBufCodecs.STRING_UTF8, Gem::name,
            BASE, Gem::landing,
            Gem::new);
  }

  /**
   * A name that floats over something, right above the middle of its top.
   *
   * @param wide how wide a street would be for its name to be this big
   */
  public record Sign(String name, float x, float y, float z, float wide) {
    static final StreamCodec<ByteBuf, Sign> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Sign::name,
            ByteBufCodecs.FLOAT, Sign::x,
            ByteBufCodecs.FLOAT, Sign::y,
            ByteBufCodecs.FLOAT, Sign::z,
            ByteBufCodecs.FLOAT, Sign::wide,
            Sign::new);

    static Sign over(BoundingBox what, String name, float wide) {
      return new Sign(
          name, (what.minX() + what.maxX() + 1) / 2f, what.maxY() + 1,
          (what.minZ() + what.maxZ() + 1) / 2f, wide);
    }
  }

  /**
   * @param of the path of the file or folder it is, the number of the commit, or empty
   * @param at the ground it takes up, which is a tree's whole crown or a street's road
   */
  public record Find(Landmark kind, String of, BlockRect at) {
    static final StreamCodec<ByteBuf, Find> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.idMapper(i -> Landmark.values()[i], Landmark::ordinal), Find::kind,
            ByteBufCodecs.STRING_UTF8, Find::of,
            BASE, Find::at,
            Find::new);
  }

  static final Type<CityIcons> TYPE = new Type<>(CodeCityMod.id("icons"));
  static final StreamCodec<ByteBuf, CityIcons> CODEC =
      StreamCodec.composite(
          ResourceKey.streamCodec(Registries.DIMENSION), CityIcons::world,
          ByteBufCodecs.STRING_UTF8, CityIcons::repo,
          known(ByteBufCodecs.STRING_UTF8), CityIcons::branch,
          ByteBufCodecs.VAR_LONG, CityIcons::today,
          ByteBufCodecs.collection(ArrayList::new, Icon.CODEC), CityIcons::icons,
          ByteBufCodecs.collection(ArrayList::new, Street.CODEC), CityIcons::streets,
          Gem.CODEC, CityIcons::gem,
          TIMELINE, CityIcons::eras,
          Sign.CODEC, CityIcons::sign,
          ByteBufCodecs.collection(ArrayList::new, Find.CODEC), CityIcons::finds,
          AMOUNTS, CityIcons::amounts,
          CityIcons::new);
  /** Sent in parts, and room for a few million files. */
  static final int MOST_BYTES = 1 << 27;

  static CityIcons of(ServerLevel level, CityDrawing drawing) {
    ResourceKey<Level> world = level.dimension();
    Sign sign =
        MapRoom.sign(level.getServer(), drawing.city().plaza(), !CityWorlds.isCity(world));
    return new CityIcons(
        world,
        drawing.city().repo().url(),
        drawing.city().repo().branch(),
        drawing.city().facts().today(),
        drawing.city().buildings().stream()
            .map(b -> icon(drawing.city().file(b), b, drawing.buildings()))
            .toList(),
        drawing.streets().entrances().stream().map(e -> street(e, drawing.city())).toList(),
        gem(drawing, sign),
        drawing.eras(),
        sign,
        finds(level, drawing),
        drawing.city().facts().amounts());
  }

  /** Which landmarks a file, a folder or a commit is, by its path or number. */
  List<Landmark> finds(String of) {
    return finds.stream().filter(f -> f.of.equals(of)).map(Find::kind).toList();
  }

  private static List<Find> finds(ServerLevel level, CityDrawing drawing) {
    City city = drawing.city();
    Map<String, BlockRect> at = new HashMap<>();
    city.buildings().forEach(b -> at.put(b.path(), b.base()));
    city.trees().forEach(t -> at.put(t.commit(), CityMap.Tree.crown(t)));
    drawing.streets().entrances().forEach(e -> at.put(e.facts().path(), e.street().road()));
    List<Find> out = new ArrayList<>();
    city.facts().landmarks()
        .forEach(
            (kind, of) -> {
              // Commits have none where no trees are shown.
              if (at.containsKey(of)) out.add(new Find(kind, of, at.get(of)));
            });
    if (CityWorlds.isCity(level.dimension()))
      out.add(
          new Find(Landmark.PORTAL, "", MapRoom.wayBack(level.getServer(), city.plaza())));
    return out;
  }

  /** Over the gate of the main street, as high as that street is wide if it has none, or under the lobby's dome. */
  private static Gem gem(CityDrawing drawing, Sign atlas) {
    City city = drawing.city();
    return drawing.streets().entrances().stream()
        .filter(e -> e.street().from() == null)
        .findFirst()
        .map(
            e -> {
              int wide = e.street().street().width();
              boolean open = e.top().y <= CityBuildings.STREET;
              double y = open ? CityBuildings.STREET + wide : e.top().y;
              return new Gem(
                  (float) e.top().x, (float) y, (float) e.top().z, wide, city.name(),
                  city.plaza());
            })
        // Halfway from the atlas to the top of the dome, among the candles, see lobby.py.
        .orElseGet(
            () -> {
              double middle = (atlas.y() + drawing.top()) / 2;
              double low = middle - SettingsLoader.gem().radius(0);
              return new Gem(atlas.x(), (float) low, atlas.z(), 0, "", city.plaza());
            });
  }

  private static Street street(CityStreets.Entrance e, City city) {
    CityStreet own = e.street().street();
    CityStreet from = e.street().from();
    double way =
        switch (e.street().entrance()) {
          case SOUTH -> 0;
          case EAST -> Math.PI / 2;
          case NORTH -> Math.PI;
          case WEST -> -Math.PI / 2;
        };
    BlockRect road = e.street().road();
    return new Street(
        (float) e.top().x, (float) e.top().y, (float) e.top().z, own.width(), (float) e.out(),
        city.folder(from == null ? own : from).name(), (float) way,
        from == null ? Grounds.of(road, city.plaza()) : Grounds.of(road), CityBuildings.STREET,
        e.facts(), e.air(), e.badge());
  }

  private static Icon icon(FileFacts file, CityBuilding b, CityBuildings buildings) {
    Vec3 top = buildings.top(b);
    Vec3 door = buildings.door(b);
    return new Icon(
        (float) top.x,
        (float) top.y,
        (float) top.z,
        (float) door.x,
        (float) door.y,
        (float) door.z,
        b.base(),
        file,
        buildings.badge(b),
        file.isEmpty() || buildings.has(b));
  }

  @Override
  public Type<CityIcons> type() {
    return TYPE;
  }
}
