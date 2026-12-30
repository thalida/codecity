package io.codecity.mod;

import com.mojang.datafixers.util.Either;
import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Heading;
import io.codecity.core.settings.SettingsLoader;
import io.netty.buffer.ByteBuf;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.PartialTickSupplier;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.Waypoint;
import net.minecraft.world.waypoints.WaypointStyleAssets;

/** Puts the gem and the folders around someone on the game's own locator bar. */
@Environment(EnvType.CLIENT)
public final class Landmarks {
  private static final String PART = "Landmarks";
  /** As the game's bar: how far aside something can be and still be on it, and a marker's size. */
  private static final double SIDE = 60;
  private static final int MARKER = 9;
  private static final int WHITE = 0xFFFFFFFF;

  /** What the gem goes by, which no folder does. */
  private static final String GEM = "";

  /** How far the picture by a name is from it. */
  private static final int GAP = 3;

  /** How often to look for the folders around someone again, in ticks. */
  private static final int LOOKS_EVERY = 10;

  /** Something to find your way by. */
  private static final class Landmark extends TrackedWaypoint {
    final String path;
    final String name;
    final String picture;
    final int color;
    final BlockRect ground;
    final double y;
    /** How much of it there is to see, from 0 to 1. */
    double clear;

    Landmark(String path, String name, String style, String picture, int color, BlockRect ground,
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

    /** How far to turn to look at any part of it. */
    double turn(Vec3 from, double yaw) {
      return Heading.turn(ground, from.x, from.z, yaw);
    }

    double away(Vec3 from) {
      return ground.distance(Mth.floor(from.x), Mth.floor(from.z));
    }

    /** The bit of it that is closest to someone. */
    private Vec3 nearest(Vec3 to) {
      return new Vec3(
          Math.clamp(to.x, ground.minX(), ground.maxX()), y,
          Math.clamp(to.z, ground.minZ(), ground.maxZ()));
    }

    @Override
    public double yawAngleToCamera(Level level, Camera camera, PartialTickSupplier part) {
      return turn(camera.position(), camera.yaw());
    }

    @Override
    public PitchDirection pitchDirectionToCamera(
        Level level, Projector projector, PartialTickSupplier part) {
      Entity eye = Minecraft.getInstance().getCameraEntity();
      if (eye == null) return PitchDirection.NONE;
      BlockPos at = BlockPos.containing(nearest(eye.getEyePosition(1)));
      return TrackedWaypoint.setPosition(id().left().orElseThrow(), icon(), at)
          .pitchDirectionToCamera(level, projector, part);
    }

    @Override
    public double distanceSquared(Entity eye) {
      return eye.position().distanceToSqr(nearest(eye.position()));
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
  private static final Map<String, Landmark> SHOWN = new HashMap<>();
  private static Set<String> wanted = Set.of();
  private static CityIcons shownIn;
  private static ClientPacketListener shownBy;

  private Landmarks() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(mc -> Safely.run(PART, () -> update(mc)));
    HudElementRegistry.attachElementAfter(
        VanillaHudElements.INFO_BAR, CodeCityMod.id("landmark_name"),
        g -> Safely.run(PART, () -> name(g)));
  }

  private static void update(Minecraft mc) {
    ClientPacketListener by = mc.getConnection();
    CityIcons city = IconRenderer.here();
    if (by != shownBy || city != shownIn) {
      if (by != null && by == shownBy)
        SHOWN.values().forEach(l -> by.getWaypointManager().untrackWaypoint((TrackedWaypoint) l));
      SHOWN.clear();
      wanted = Set.of();
    }
    shownBy = by;
    shownIn = city;
    Entity eye = mc.getCameraEntity();
    if (by == null || city == null || eye == null) return;
    if (!SettingsLoader.landmarks()) wanted = Set.of();
    else if (wanted.isEmpty() || eye.tickCount % LOOKS_EVERY == 0) choose(by, city, eye);
    double fade = SettingsLoader.landmarkFade() * SharedConstants.TICKS_PER_SECOND;
    double step = fade == 0 ? 1 : 1 / fade;
    SHOWN.entrySet().removeIf(
        e -> {
          boolean stays = wanted.contains(e.getKey());
          e.getValue().fade(stays ? step : -step);
          boolean gone = !stays && e.getValue().clear == 0;
          if (gone) by.getWaypointManager().untrackWaypoint((TrackedWaypoint) e.getValue());
          return gone;
        });
  }

  /** The gem, and the folders that are the closest for how much is in them. */
  private static void choose(ClientPacketListener by, CityIcons city, Entity eye) {
    // The gem's own colors, the first for the gem and the rest for folders.
    List<Integer> colors = SettingsLoader.gem().faces();
    Set<String> now = new HashSet<>();
    CityIcons.Gem gem = city.gem();
    BlockPos at = BlockPos.containing(gem.x(), gem.y(), gem.z());
    now.add(GEM);
    show(by, GEM, () ->
        new Landmark(GEM, gem.name(), "gem", "gem", colors.getFirst(),
            new BlockRect(at.getX(), at.getZ(), at.getX() + 1, at.getZ() + 1), gem.y()));
    double pull = SettingsLoader.landmarkPull();
    BlockPos here = eye.blockPosition();
    city.streets().stream()
        .filter(s -> !s.path().equals(LayoutEngine.ROOT_PATH))
        .sorted(
            Comparator.comparingDouble(
                s ->
                    s.road().distance(here.getX(), here.getZ())
                        / Math.pow(Math.max(1, s.facts().files()), pull)))
        .limit(SettingsLoader.landmarkFolders())
        .forEach(
            s -> {
              now.add(s.path());
              show(by, s.path(), () ->
                  new Landmark(s.path(), s.name(), "folder", "folder_0", rarest(colors),
                      s.road(), s.ground()));
            });
    wanted = now;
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

  private static void show(ClientPacketListener by, String key, Supplier<Landmark> made) {
    if (SHOWN.containsKey(key)) return;
    Landmark one = made.get();
    one.fade(0);
    SHOWN.put(key, one);
    by.getWaypointManager().trackWaypoint((TrackedWaypoint) one);
  }

  /** The game only shows markers, so the one you face the most gets its name. */
  private static void name(GuiGraphicsExtractor g) {
    Minecraft mc = Minecraft.getInstance();
    Entity eye = mc.getCameraEntity();
    if (eye == null || SHOWN.isEmpty() || !SettingsLoader.landmarkNames()) return;
    Vec3 from = eye.getEyePosition(1);
    double yaw = eye.getViewYRot(1);
    Landmark facing = null;
    double least = 0;
    double within = Math.min(SIDE, SettingsLoader.landmarkNameWithin());
    // Of all in the middle, the closest, which the game draws over the others too.
    for (Landmark l : SHOWN.values()) {
      double turn = l.turn(from, yaw);
      if (!wanted.contains(l.path) || Math.abs(turn) >= within) continue;
      int more = facing == null ? -1 : Double.compare(Math.abs(turn), Math.abs(least));
      if (more > 0 || more == 0 && l.away(from) >= facing.away(from)) continue;
      facing = l;
      least = turn;
    }
    if (facing == null) return;
    Font font = mc.font;
    long away = Math.round(facing.away(from));
    String says = away == 0 ? facing.name : facing.name + "  " + away + " blocks";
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

  /** How many are on the bar. */
  static int count() {
    return SHOWN.size();
  }
}
