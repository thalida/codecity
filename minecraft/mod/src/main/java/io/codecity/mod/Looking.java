package io.codecity.mod;

import io.codecity.core.settings.GemLook;
import io.codecity.core.settings.SettingsLoader;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Knows once what someone looks at. Its card, its outline, its allays and the bar all ask here. */
@Environment(EnvType.CLIENT)
final class Looking {
  private static Object about;
  /** What someone looks at, which gets picked once that stays the same for long enough. */
  private static Object next;
  /** What was in view on arrival, which doesn't count until someone has looked away from it. */
  private static Object greeted;
  private static int ticks;
  private static List<CityIcons.Icon> seenIn = List.of();

  private Looking() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(
        mc -> Safely.run("What someone looks at", () -> look(mc)));
  }

  private static void look(Minecraft mc) {
    List<CityIcons.Icon> city = IconRenderer.inCity();
    boolean flying = mc.player != null && Landmarks.isAloft(mc.player);
    double most = SettingsLoader.lookDistance(flying);
    Entity eye = mc.getCameraEntity();
    if (city != seenIn || most == 0 || eye == null || city.isEmpty()) {
      seenIn = city;
      next = null;
      about = null;
      greeted = null;
      return;
    }
    Object now = target(city, eye, most, flying);
    // The city's name comes first, and on its own.
    if (CityTitle.isShown()) greeted = now;
    else if (now == null || !now.equals(greeted)) greeted = null;
    if (greeted != null) now = null;
    ticks = now == next ? ticks + 1 : 0;
    next = now;
    // The last one stays until then, so nothing flickers as someone looks around.
    if (ticks < SettingsLoader.hover().delay() * SharedConstants.TICKS_PER_SECOND) return;
    about = now;
  }

  /** What someone looks at, or else the street they're on if asked, or null. */
  private static Object target(
      List<CityIcons.Icon> city, Entity eye, double most, boolean flying) {
    Vec3 from = eye.getEyePosition(1);
    HitResult hit = eye.pick(most, 1, false);
    BlockPos at =
        hit.getType() == HitResult.Type.BLOCK ? ((BlockHitResult) hit).getBlockPos() : null;
    Vec3 to = hit.getLocation();
    Vec3 creature = creature(eye, from, to);
    if (creature != null) {
      to = creature;
      at = null;
    }
    CityIcons.Street gem = gem(from, to);
    if (gem != null) return gem;
    CityIcons.Icon file = at == null ? null : file(city, at);
    CityIcons.Street street = street(from, to, at);
    // Whichever is nearer, and a street's name hangs in front of the buildings on it.
    CityForest.Standing tree = file != null || at == null ? null : Allays.at(at);
    boolean sign = street != null && isSign(street, from, to);
    if (tree != null && !sign) return tree;
    if (file != null && !sign) return file;
    boolean byRoad = street == null && at != null && flying && SettingsLoader.fileCardOfRoads();
    if (byRoad) return road(at);
    return street == null && SettingsLoader.fileCardOfGroundName()
        ? GroundNameRenderer.readOnFoot()
        : street;
  }

  /** Where someone's look meets a player, an animal or what they ride, or null if none is there. */
  private static Vec3 creature(Entity eye, Vec3 from, Vec3 to) {
    return eye
        .level()
        .getEntities(eye, new AABB(from, to), e -> e.isPickable() && !e.isInvisible())
        .stream()
        .map(Entity::getBoundingBox)
        .filter(box -> !box.contains(from))
        .flatMap(box -> box.clip(from, to).stream())
        .min(Comparator.comparingDouble(from::distanceToSqr))
        .orElse(null);
  }

  /** The main street if someone looks at the gem, as both stand for the repo, or null. */
  private static CityIcons.Street gem(Vec3 eye, Vec3 to) {
    CityIcons.Gem gem = IconRenderer.here().gem();
    GemLook look = SettingsLoader.gem();
    double radius = look.radius(gem.street());
    Vec3 middle = new Vec3(gem.x(), gem.y() + radius + gem.street() * look.lift(), gem.z());
    if (!AABB.ofSize(middle, 2 * radius, 2 * radius, 2 * radius).clip(eye, to).isPresent())
      return null;
    return IconRenderer.streets().stream()
        .filter(CityIcons.Street::isMain)
        .findFirst()
        .orElse(null);
  }

  /** The street whose ground someone points at, or null. Where two meet, it's the smaller one. */
  private static CityIcons.Street road(BlockPos at) {
    return IconRenderer.streets().stream()
        .filter(s -> s.grounds().isOn(at.getX(), at.getZ()))
        .min(Comparator.comparingLong(s -> s.road().area()))
        .orElse(null);
  }

  /** What someone has looked at for long enough, or null. */
  static Object at() {
    return about;
  }

  /** The file someone looks at, or null. */
  static CityIcons.Icon file() {
    return about instanceof CityIcons.Icon file ? file : null;
  }

  /** The folder someone looks at, or null. */
  static CityIcons.Street street() {
    return about instanceof CityIcons.Street street ? street : null;
  }

  /** The tree someone looks at, or null. */
  static CityForest.Standing tree() {
    return about instanceof CityForest.Standing standing ? standing : null;
  }

  private static CityIcons.Icon file(List<CityIcons.Icon> city, BlockPos at) {
    // Mostly the same one as a moment ago, and a city can have very many.
    if (about instanceof CityIcons.Icon last && isOf(last, at)) return last;
    for (CityIcons.Icon i : city) if (isOf(i, at)) return i;
    return null;
  }

  /** Whether a block is part of a building, not of the ground around it. */
  private static boolean isOf(CityIcons.Icon file, BlockPos at) {
    return file.base().contains(at.getX(), at.getZ())
        && Outline.stands(Minecraft.getInstance().level, at, Mth.floor(file.doorY()));
  }

  private static CityIcons.Street street(Vec3 eye, Vec3 to, BlockPos at) {
    return IconRenderer.streets().stream()
        .filter(s -> isSign(s, eye, to) || at != null && isEntrance(s, at))
        .min(Comparator.comparingDouble(s -> eye.distanceToSqr(s.x(), s.y(), s.z())))
        .orElse(null);
  }

  private static boolean isSign(CityIcons.Street s, Vec3 eye, Vec3 to) {
    // Measuring a name is slow, and most of a city's streets are far past what someone looks at.
    double away = eye.distanceTo(new Vec3(s.x(), s.y(), s.z()));
    return away - s.width() - s.deep() <= eye.distanceTo(to)
        && StreetNameRenderer.isSeen(s, eye, to);
  }

  /** Whether a block is part of what stands at the start of a street, not the ground there. */
  private static boolean isEntrance(CityIcons.Street s, BlockPos at) {
    return at.getY() > s.ground()
        && at.getY() <= s.y()
        && s.entrance().contains(at.getX(), at.getZ());
  }
}
