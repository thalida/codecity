package io.codecity.mod;

import com.mojang.datafixers.util.Either;
import io.codecity.core.amount.Scale;
import io.codecity.core.facts.Landmark;
import io.codecity.core.facts.Says;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Grounds;
import io.codecity.core.render.Heading;
import io.codecity.core.settings.SettingsLoader;
import io.netty.buffer.ByteBuf;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.PartialTickSupplier;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.Waypoint;
import net.minecraft.world.waypoints.WaypointStyleAssets;

/**
 * Puts the repo and the streets around someone on the game's own locator bar. The street straight
 * ahead is in the middle; the others are where the bit of them that is closest is.
 */
@Environment(EnvType.CLIENT)
public final class Landmarks {
  private static final String PART = "Landmarks";
  /** As the game's bar: how far aside something can be and still be on it, and a marker's size. */
  private static final double SIDE = 60;
  private static final int MARKER = 9;
  private static final int WHITE = 0xFFFFFFFF;

  /** What the portal goes by, which no folder does. */
  static final String PORTAL = "";

  /** Goes before the path of a street for the way to its own start. */
  private static final String START = "start:";

  /** How far the picture by a name is from it. */
  private static final int GAP = 3;

  /** How often to look for the folders around someone again, in ticks. */
  private static final int LOOKS_EVERY = 10;

  /** Something to find your way by. */
  private static final class Waymark extends TrackedWaypoint {
    final String path;
    final String name;
    final String picture;
    final int color;
    final Grounds ground;
    final double y;
    /** How much of it there is to see, from 0 to 1. */
    double clear;
    /** How far over to the middle it is, from 0 to 1, now and a tick ago. */
    double middle;
    double before;

    Waymark(String path, String name, String style, String picture, int color, Grounds ground,
        double y) {
      UUID id = UUID.nameUUIDFromBytes(("codecity:" + path).getBytes(StandardCharsets.UTF_8));
      super(Either.left(id), new Waypoint.Icon(), null);
      this.path = path;
      this.name = name;
      this.picture = picture;
      this.color = color;
      this.ground = ground;
      this.y = y;
      icon().style = ResourceKey.create(WaypointStyleAssets.ROOT_ID, CodeCityMod.id(style));
    }

    void fade(double by) {
      clear = Math.clamp(clear + by, 0, 1);
      icon().color = Optional.of(ARGB.color((int) (255 * clear), color));
    }

    /** @param by how much farther over it goes, or less than 0 to go back */
    void slide(double by) {
      before = middle;
      middle = Math.clamp(middle + by, 0, 1);
    }

    /** How far aside its marker is, in degrees. */
    double turn(Vec3 from, double yaw, double part) {
      double over = Mth.smoothstep((float) Mth.lerp(part, before, middle));
      return Heading.turn(ground.closest(from.x, from.z), from.x, from.z, yaw) * (1 - over);
    }

    double away(Vec3 from) {
      return ground.away(from.x, from.z);
    }

    /** The bit of it that is closest to someone. */
    private Vec3 nearest(Vec3 to) {
      BlockRect r = ground.closest(to.x, to.z);
      return new Vec3(
          Math.clamp(to.x, r.minX(), r.maxX()), y, Math.clamp(to.z, r.minZ(), r.maxZ()));
    }

    /** Where its marker points, which for the one ahead is the spot someone faces. */
    private Vec3 spot(Entity eye) {
      Vec3 from = eye.getEyePosition(1);
      double yaw = eye.getViewYRot(1);
      var far = path.equals(ahead) ? ground.ahead(from.x, from.z, yaw) : OptionalDouble.empty();
      if (far.isEmpty()) return nearest(from);
      double look = Math.toRadians(yaw);
      return new Vec3(
          from.x - Math.sin(look) * far.getAsDouble(), y,
          from.z + Math.cos(look) * far.getAsDouble());
    }

    @Override
    public double yawAngleToCamera(Level level, Camera camera, PartialTickSupplier part) {
      Entity eye = Minecraft.getInstance().getCameraEntity();
      return turn(camera.position(), camera.yaw(), eye == null ? 1 : part.apply(eye));
    }

    @Override
    public PitchDirection pitchDirectionToCamera(
        Level level, Projector projector, PartialTickSupplier part) {
      Entity eye = Minecraft.getInstance().getCameraEntity();
      if (eye == null) return PitchDirection.NONE;
      BlockPos at = BlockPos.containing(spot(eye));
      return TrackedWaypoint.setPosition(id().left().orElseThrow(), icon(), at)
          .pitchDirectionToCamera(level, projector, part);
    }

    /**
     * The game draws the closest one over the others, which has to be the one ahead. Only the way
     * out of a street goes over that, or nobody would see it when both are the same way.
     */
    @Override
    public double distanceSquared(Entity eye) {
      if (path.startsWith(START)) return -1;
      return eye.position().distanceToSqr(nearest(eye.position())) * (1 - middle);
    }

    @Override
    public void update(TrackedWaypoint other) {}

    /** Only servers send these, and this one never leaves the game it is in. */
    @Override
    public void writeContents(ByteBuf to) {
      throw new UnsupportedOperationException();
    }
  }

  /** Those on the bar, by their path, along with those still on their way out. */
  private static final Map<String, Waymark> SHOWN = new HashMap<>();
  private static Set<String> wanted = Set.of();
  /** The streets someone is on, which is more than one where they meet. */
  private static Set<String> under = Set.of();
  /** The street straight ahead, or null, and how far it was when someone last faced it. */
  private static String ahead;
  private static double far;
  /** What is ahead right now, which takes over once it stays there. */
  private static String next;
  private static int ticks;
  private static CityIcons shownIn;
  private static ClientPacketListener shownBy;

  private Landmarks() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(mc -> Safely.run(PART, () -> update(mc)));
    HudElementRegistry.attachElementAfter(
        VanillaHudElements.INFO_BAR, CodeCityMod.id("landmark_name"),
        g -> Safely.run(PART, () -> name(g)));
  }

  static void update(Minecraft mc) {
    ClientPacketListener by = mc.getConnection();
    CityIcons city = IconRenderer.here();
    if (by != shownBy || city != shownIn) {
      if (by != null && by == shownBy)
        SHOWN.values().forEach(l -> by.getWaypointManager().untrackWaypoint((TrackedWaypoint) l));
      SHOWN.clear();
      wanted = Set.of();
      ahead = null;
      next = null;
    }
    shownBy = by;
    shownIn = city;
    Entity eye = mc.getCameraEntity();
    if (by == null || city == null || eye == null) return;
    boolean moved = face(city, eye);
    Set<String> on = new HashSet<>();
    for (CityIcons.Street s : city.streets()) if (isOn(s, eye)) on.add(s.path());
    moved |= !on.equals(under);
    under = on;
    if (!SettingsLoader.landmarks() || CityWorlds.isLobby(mc.level)) wanted = Set.of();
    else if (moved || wanted.isEmpty() || eye.tickCount % LOOKS_EVERY == 0) choose(by, city, eye);
    double fade = step(SettingsLoader.landmarkFade());
    double slide = step(SettingsLoader.landmarkSlide());
    SHOWN.entrySet().removeIf(
        e -> {
          boolean stays = wanted.contains(e.getKey());
          e.getValue().fade(stays ? fade : -fade);
          e.getValue().slide(e.getKey().equals(ahead) ? slide : -slide);
          boolean gone = !stays && e.getValue().clear == 0;
          if (gone) by.getWaypointManager().untrackWaypoint((TrackedWaypoint) e.getValue());
          return gone;
        });
  }

  /** How much of something that takes so many seconds happens in a tick. */
  private static double step(double seconds) {
    double all = seconds * SharedConstants.TICKS_PER_SECOND;
    return all == 0 ? 1 : 1 / all;
  }

  /** Looks for the street straight ahead, and says whether that is another one now. */
  private static boolean face(CityIcons city, Entity eye) {
    CityIcons.Street now = straightAhead(city, eye);
    String path = now == null ? null : now.path();
    ticks = Objects.equals(path, next) ? ticks + 1 : 0;
    next = path;
    if (path != null && path.equals(ahead)) far = far(now, eye);
    boolean stays = ticks >= SettingsLoader.hover().delay() * SharedConstants.TICKS_PER_SECOND;
    if (!stays || Objects.equals(path, ahead)) return false;
    ahead = path;
    if (now != null) far = far(now, eye);
    return true;
  }

  private static double far(CityIcons.Street s, Entity eye) {
    return s.grounds().ahead(eye.getX(), eye.getZ(), eye.getViewYRot(1)).orElse(0);
  }

  /**
   * The first street someone would come to by walking on, or null. Over the entrances that is the
   * one they point at, if they do, as on its card.
   */
  private static CityIcons.Street straightAhead(CityIcons city, Entity eye) {
    CityIcons.Street seen = FileCard.street();
    boolean flying = eye instanceof Player p && isAloft(p);
    double yaw = eye.getViewYRot(1);
    if (flying && seen != null && seen.isOver(eye.getEyePosition(1)) && !isOn(seen, eye)
        && seen.grounds().ahead(eye.getX(), eye.getZ(), yaw).isPresent()) return seen;
    CityIcons.Street first = null;
    double least = Double.POSITIVE_INFINITY;
    for (CityIcons.Street s : city.streets()) {
      if (isOn(s, eye)) continue;
      double away =
          s.grounds().ahead(eye.getX(), eye.getZ(), yaw).orElse(Double.POSITIVE_INFINITY);
      if (away >= least) continue;
      first = s;
      least = away;
    }
    return first;
  }

  private static boolean isOn(CityIcons.Street s, Entity eye) {
    return s.grounds().isOn(eye.getX(), eye.getZ());
  }

  /**
   * The repo, the street ahead, and those that are the closest for how much is in them. Someone
   * who is at the repo already, which is its main street, gets the way to the portal instead.
   */
  private static void choose(ClientPacketListener by, CityIcons city, Entity eye) {
    // The gem's own colors, the first for the gem and the rest for streets.
    List<Integer> colors = SettingsLoader.gem().faces();
    Set<String> now = new HashSet<>();
    Optional<CityIcons.Street> main =
        city.streets().stream().filter(CityIcons.Street::isMain).findFirst();
    if (main.isPresent() && isOn(main.get(), eye)) portal(by, city, main.get()).ifPresent(now::add);
    else
      main.ifPresent(
          s -> {
            now.add(s.path());
            show(by, s.path(), () ->
                new Waymark(
                    s.path(), s.name(), "gem", "gem", colors.getFirst(), s.grounds(), s.ground()));
          });
    if (SettingsLoader.landmarkStarts()) start(by, city, eye).ifPresent(now::add);
    double reach = reach(city);
    BlockPos here = eye.blockPosition();
    city.streets().stream()
        .filter(s -> !s.isMain() && !isOn(s, eye))
        .sorted(
            Comparator.comparingDouble(
                s ->
                    s.path().equals(ahead)
                        ? -1
                        : s.road().distance(here.getX(), here.getZ())
                            / city.amounts().street(s.facts()).between(1, reach)))
        .limit(SettingsLoader.landmarkFolders())
        .forEach(
            s -> {
              now.add(s.path());
              show(by, s.path(), () ->
                  new Waymark(s.path(), s.name(), "folder", "folder_0", rarest(colors),
                      s.grounds(), s.ground()));
            });
    wanted = now;
  }

  /**
   * How many times as near the biggest folder counts as the smallest: as many usual streets as fit
   * along the city, so it shows from the other end of it.
   */
  private static double reach(CityIcons city) {
    BlockRect all =
        city.streets().stream().map(CityIcons.Street::road).reduce(BlockRect::union).orElseThrow();
    double usual =
        Scale.of(city.streets().stream().mapToDouble(s -> longer(s.road()))).usual();
    return Math.max(1, longer(all) / usual);
  }

  private static int longer(BlockRect r) {
    return Math.max(r.maxX() - r.minX(), r.maxZ() - r.minZ());
  }

  private static Optional<String> portal(
      ClientPacketListener by, CityIcons city, CityIcons.Street main) {
    return city.finds().stream()
        .filter(f -> f.kind() == Landmark.PORTAL)
        .findFirst()
        .map(
            f -> {
              show(by, PORTAL, () ->
                  new Waymark(
                      PORTAL, f.kind().says(), "portal", "portal", f.kind().color(),
                      Grounds.of(f.at()), main.ground()));
              return PORTAL;
            });
  }

  /**
   * Shows the way to the entrance of the street someone is on, the smaller one where two meet. The
   * main street has the portal for that.
   */
  private static Optional<String> start(ClientPacketListener by, CityIcons city, Entity eye) {
    return city.streets().stream()
        .filter(s -> !s.isMain() && isOn(s, eye))
        .min(Comparator.comparingLong(s -> s.road().area()))
        .map(
            s -> {
              String key = START + s.path();
              int x = Mth.floor(s.x());
              int z = Mth.floor(s.z());
              show(by, key, () ->
                  new Waymark(
                      key, s.name() + " entrance", "gate", "gate", 0xFFFFFF,
                      Grounds.of(new BlockRect(x, z, x + 1, z + 1)), s.ground()));
              return key;
            });
  }

  /** The color that the fewest folders on the bar have, so neighbors differ. */
  private static int rarest(List<Integer> colors) {
    return colors.stream()
        .skip(1)
        .min(
            Comparator.comparingLong(
                c -> SHOWN.values().stream().filter(l -> l.color == c).count()))
        .orElse(colors.getFirst());
  }

  private static void show(ClientPacketListener by, String key, Supplier<Waymark> made) {
    if (SHOWN.containsKey(key)) return;
    Waymark one = made.get();
    one.fade(0);
    if (key.equals(ahead)) one.slide(1);
    one.before = one.middle;
    SHOWN.put(key, one);
    by.getWaypointManager().trackWaypoint((TrackedWaypoint) one);
  }

  /** The one ahead, or else the one closest to the middle, or null. */
  private static Waymark facing(Vec3 from, double yaw) {
    Waymark first = ahead == null ? null : SHOWN.get(ahead);
    if (first != null) return first;
    double within = Math.min(SIDE, SettingsLoader.landmarkNameWithin());
    return SHOWN.values().stream()
        .filter(l -> wanted.contains(l.path) && Math.abs(l.turn(from, yaw, 1)) < within)
        .min(Comparator.comparingDouble(l -> Math.abs(l.turn(from, yaw, 1))))
        .orElse(null);
  }

  /** The game only shows markers, so the one someone faces gets its name. */
  private static void name(GuiGraphicsExtractor g) {
    Minecraft mc = Minecraft.getInstance();
    Entity eye = mc.getCameraEntity();
    if (eye == null || SHOWN.isEmpty() || !SettingsLoader.landmarkNames()) return;
    if (CityTitle.isShown()) return;
    Vec3 from = eye.getEyePosition(1);
    double yaw = eye.getViewYRot(1);
    Waymark facing = facing(from, yaw);
    if (facing == null) return;
    boolean first = facing.path.equals(ahead);
    double least = first ? 0 : facing.turn(from, yaw, 1);
    Font font = mc.font;
    long away = Math.round(first ? far : facing.away(from));
    String says = away == 0 ? facing.name : facing.name + "  " + Says.count((int) away, "block");
    int half = (MARKER + GAP + font.width(says)) / 2;
    int middle = g.guiWidth() / 2 + (int) (least * (ContextualBar.WIDTH - MARKER) / 2 / SIDE);
    ContextualBar bar = ContextualBar.EMPTY;
    int y = bar.top(mc.getWindow()) - font.lineHeight - 3;
    // Hearts and food are right over the bar.
    if (mc.gameMode != null && mc.gameMode.canHurtPlayer()) y -= 2 * MARKER + 2;
    g.blitSprite(
        GuiPipeline.TEXTURED, CodeCityMod.id("hud/locator_bar_dot/" + facing.picture),
        middle - half, y - (MARKER - font.lineHeight) / 2 - 1, MARKER, MARKER,
        ARGB.opaque(facing.color));
    g.text(font, says, middle - half + MARKER + GAP, y, WHITE, true);
  }

  /** The path of the street the bar has in the middle, or null. */
  static String ahead() {
    return ahead;
  }

  /** How many blocks away the bar says that is. */
  static double far() {
    return far;
  }

  /** The paths of all that are staying on the bar. */
  static Set<String> marked() {
    return wanted;
  }

  /** Whether someone looks at the city from the air. */
  static boolean isAloft(Player player) {
    return player.getAbilities().flying || player.isFallFlying();
  }
}
