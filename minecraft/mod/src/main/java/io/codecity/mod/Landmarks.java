package io.codecity.mod;

import io.codecity.core.layout.LayoutEngine;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Heading;
import io.codecity.core.settings.SettingsLoader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.Waypoint;
import net.minecraft.world.waypoints.WaypointStyleAssets;

/** Puts the gem and the biggest folders on the game's own locator bar. */
@Environment(EnvType.CLIENT)
public final class Landmarks {
  private static final String PART = "Landmarks";
  /** As the game's bar: how far aside something can be and still be on it, and a marker's size. */
  private static final double SIDE = 60;
  private static final int MARKER = 9;
  private static final int WHITE = 0xFFFFFFFF;

  /** How far the picture by a name is from it. */
  private static final int GAP = 3;

  /** Something to find your way by. */
  private record Landmark(
      UUID id, String name, Vec3 at, String marker, String picture, int color) {
    static Landmark of(
        String key, String name, Vec3 at, String marker, String picture, int color) {
      UUID id = UUID.nameUUIDFromBytes(("codecity:" + key).getBytes(StandardCharsets.UTF_8));
      return new Landmark(id, name, at, marker, picture, color);
    }

    private TrackedWaypoint waypoint() {
      Waypoint.Icon icon = new Waypoint.Icon();
      Identifier style = CodeCityMod.id(marker);
      icon.style = ResourceKey.create(WaypointStyleAssets.ROOT_ID, style);
      // Without this the game draws it clear.
      icon.color = Optional.of(ARGB.opaque(color));
      return TrackedWaypoint.setPosition(id, icon, BlockPos.containing(at));
    }
  }

  private static List<Landmark> shown = List.of();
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
    if (by != shownBy) shown = List.of();
    shownBy = by;
    if (by == null) return;
    List<Landmark> now = inCity(mc.getCameraEntity());
    if (now.equals(shown)) return;
    shown.forEach(l -> by.getWaypointManager().untrackWaypoint(l.waypoint()));
    now.forEach(l -> by.getWaypointManager().trackWaypoint(l.waypoint()));
    shown = now;
  }

  private static List<Landmark> inCity(Entity eye) {
    CityIcons city = IconRenderer.here();
    if (city == null || eye == null || !SettingsLoader.landmarks()) return List.of();
    List<Landmark> out = new ArrayList<>();
    CityIcons.Gem gem = city.gem();
    // The gem's own colors, the first for the gem and one each for the folders.
    List<Integer> colors = SettingsLoader.gem().faces();
    out.add(Landmark.of("", gem.name(), new Vec3(gem.x(), gem.y(), gem.z()), "gem", "gem",
            colors.getFirst()));
    List<CityIcons.Street> biggest =
        city.streets().stream()
            .filter(s -> !s.path().equals(LayoutEngine.ROOT_PATH))
            .sorted(Comparator.comparingInt((CityIcons.Street s) -> -s.facts().files()))
            .limit(SettingsLoader.landmarkFolders())
            .toList();
    BlockPos here = eye.blockPosition();
    for (int i = 0; i < biggest.size(); i++) {
      CityIcons.Street s = biggest.get(i);
      // Nobody needs the way to where they are.
      if (s.road().contains(here.getX(), here.getZ())) continue;
      out.add(
          Landmark.of(
              s.path(), s.name(), nearest(s, here), "folder", "folder_0",
              colors.get(1 + i % (colors.size() - 1))));
    }
    return out;
  }

  /** The bit of a street's road that is closest to someone. */
  private static Vec3 nearest(CityIcons.Street s, BlockPos to) {
    BlockRect r = s.road();
    return new Vec3(
        Math.clamp(to.getX(), r.minX(), r.maxX() - 1) + 0.5, s.ground(),
        Math.clamp(to.getZ(), r.minZ(), r.maxZ() - 1) + 0.5);
  }

  /** The game only shows markers, so the one you face the most gets its name. */
  private static void name(GuiGraphicsExtractor g) {
    Minecraft mc = Minecraft.getInstance();
    Entity eye = mc.getCameraEntity();
    if (eye == null || shown.isEmpty() || !SettingsLoader.landmarkNames()) return;
    Vec3 from = eye.getEyePosition(1);
    double yaw = eye.getViewYRot(1);
    Landmark facing = null;
    double least = Math.min(SIDE, SettingsLoader.landmarkNameWithin());
    for (Landmark l : shown) {
      double turn = turn(l, from, yaw);
      if (Math.abs(turn) >= Math.abs(least)) continue;
      facing = l;
      least = turn;
    }
    if (facing == null) return;
    Font font = mc.font;
    long away = Math.round(Math.hypot(facing.at.x - from.x, facing.at.z - from.z));
    String says = facing.name + "  " + away + " blocks";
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

  private static double turn(Landmark l, Vec3 from, double yaw) {
    return Heading.turn(l.at.x - from.x, l.at.z - from.z, yaw);
  }

  /** How many are on the bar. */
  static int count() {
    return shown.size();
  }
}
