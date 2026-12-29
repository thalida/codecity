package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.AuthorColors;
import io.codecity.core.render.Trees;
import io.codecity.core.scan.Author;
import io.codecity.core.settings.FireflyLook;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.core.tree.Orbit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Circles a firefly around each tree for everyone who worked on its commit, in their own color. */
@Environment(EnvType.CLIENT)
public final class Fireflies {
  private static final String PART = "Fireflies";
  private static final int WHITE = 0xFFFFFFFF;
  /** How often to look for the nearest trees again, in ticks. A forest can have very many. */
  private static final int LOOKS_EVERY = 10;
  /** How many more are kept than are drawn, for whoever is quick in between. */
  private static final double SPARE = 1.2;
  /** How many straight pieces the line along a path is made of. */
  private static final int PIECES = 96;
  /** How much of the hue is left at the brightest. */
  private static final double WHITEST = 0.6;
  /** Its light is only this strong at its middle, so its own color stays clear. */
  private static final double HALO = 0.6;

  /** The last one a server told of, or null. */
  private static CityForest forest;
  private static final Map<String, Author> AUTHORS = new HashMap<>();
  private static final Map<CityTree, CityForest.Standing> STANDING = new HashMap<>();
  private static final Map<CityTree, CompletableFuture<List<Path>>> PATHS = new HashMap<>();
  private static FireflyLook pathsBy;
  private static Trees trees;
  private static int busiest;
  private static List<CityForest.Standing> near = List.of();
  private static Supplier<CityForest> more = () -> null;

  private Fireflies() {}

  static void start() {
    ClientPlayNetworking.registerGlobalReceiver(CityForest.TYPE, (sent, context) -> use(sent));
    ClientTickEvents.END_CLIENT_TICK.register(mc -> Safely.run(PART, () -> look(mc)));
    LevelRenderEvents.COLLECT_SUBMITS.register(at -> Safely.run(PART, () -> draw(at)));
  }

  /** Shows them in more places than cities, wherever that gives any. */
  public static void alsoShow(Supplier<CityForest> there) {
    more = there;
  }

  /** The tree that a block is part of, or null. */
  static CityForest.Standing at(BlockPos at) {
    if (!isHere(forest) || trees == null) return null;
    CityTree tree =
        trees.at(at.getX(), at.getY(), at.getZ(), t -> STANDING.get(t).foot());
    return tree == null ? null : STANDING.get(tree);
  }

  /** The color someone's fireflies have in every city. */
  static int color(String author) {
    return ARGB.opaque(AuthorColors.of(author(author).hue()));
  }

  static boolean isShown() {
    return !near.isEmpty();
  }

  private static Author author(String name) {
    // A scan from before they were counted has none.
    Author known = AUTHORS.get(name);
    return known != null ? known : new Author(name, 0, Math.floorMod(name.hashCode(), 360));
  }

  private static void use(CityForest now) {
    forest = now;
    near = List.of();
    AUTHORS.clear();
    STANDING.clear();
    PATHS.clear();
    now.authors().forEach(a -> AUTHORS.put(a.name(), a));
    now.trees().forEach(t -> STANDING.put(t.tree(), t));
    busiest = now.authors().stream().mapToInt(Author::commits).max().orElse(1);
    trees =
        new Trees(
            now.trees().stream().map(CityForest.Standing::tree).toList(), SettingsLoader.trees());
  }

  private static boolean isHere(CityForest which) {
    var level = Minecraft.getInstance().level;
    return level != null && which != null && level.dimension() == which.world();
  }

  private static void look(Minecraft mc) {
    CityForest other = more.get();
    if (other != null && other != forest) use(other);
    Entity eye = mc.getCameraEntity();
    boolean here = eye != null && isHere(forest) && (other != null || IconRenderer.here() != null);
    if (!here) {
      near = List.of();
      return;
    }
    if (!near.isEmpty() && eye.tickCount % LOOKS_EVERY != 0) return;
    int most = (int) (SettingsLoader.fireflies().trees() * SPARE);
    near =
        Nearest.of(forest.trees(), Fireflies::middle, t -> true, eye.getEyePosition(1), most)
            .stream()
            .map(Nearest::what)
            .toList();
  }

  private static Vec3 middle(CityForest.Standing t) {
    return new Vec3(
        t.tree().x() + 0.5, t.foot() + 1 + t.tree().height() / 2, t.tree().z() + 0.5);
  }

  /** The way one flies: around its tree, starting somewhere, and either way around. */
  private record Path(String who, Orbit orbit, double phase, int way) {
    Vector3f at(double turn) {
      Orbit.Place at = orbit.at(turn);
      return new Vector3f((float) at.x() + 0.5f, (float) at.y(), (float) at.z() + 0.5f);
    }
  }

  private static List<Path> paths(CityTree tree, TreeLook shape, FireflyLook look) {
    var parts = Trees.shape(tree, shape).keySet();
    List<Path> out = new ArrayList<>();
    for (String who : tree.commit().authors()) {
      SplittableRandom own = new SplittableRandom(tree.seed() * 31 + who.hashCode());
      double phase = own.nextDouble(2 * Math.PI);
      double wide = Mth.lerp(own.nextDouble(), look.near(), look.far());
      double high = tree.height() * Mth.lerp(own.nextDouble(), look.low(), look.high());
      double tilt = Math.toRadians(look.tilt() * (2 * own.nextDouble() - 1));
      Orbit orbit = Orbit.around(parts, high, tilt, own.nextDouble(2 * Math.PI));
      out.add(new Path(who, orbit.times(wide), phase, own.nextBoolean() ? 1 : -1));
    }
    return out;
  }

  /** Worked out apart from the game's own work, so nothing stutters, and empty until then. */
  private static List<Path> paths(CityTree tree, FireflyLook look) {
    if (!look.equals(pathsBy)) PATHS.clear();
    pathsBy = look;
    var paths =
        PATHS.computeIfAbsent(
            tree,
            t -> {
              TreeLook shape = SettingsLoader.trees();
              return CompletableFuture.supplyAsync(
                  () -> paths(t, shape, look), Util.backgroundExecutor());
            });
    return paths.isCompletedExceptionally() ? List.of() : paths.getNow(List.of());
  }

  private static void draw(LevelSubmitContext frame) {
    FireflyLook look = SettingsLoader.fireflies();
    if (!look.shown() || near.isEmpty()) return;
    var camera = frame.levelState().cameraRenderState;
    double now = Util.getMillis() / 1000.0;
    var nearest = Nearest.of(near, Fireflies::middle, t -> true, camera.pos, look.trees());
    var shown = Hover.with(nearest, CityForest.Standing.class, Fireflies::middle, camera.pos);
    Vector3f right = camera.orientation.transform(new Vector3f(0.5f, 0, 0));
    Vector3f up = camera.orientation.transform(new Vector3f(0, 0.5f, 0));
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(), RenderTypes.debugQuads(),
            (p, to) -> {
              for (var n : shown) {
                // Its trunk's foot, seen from the eye.
                Vector3f foot =
                    new Vector3f(n.at()).sub(0.5f, (float) n.what().tree().height() / 2, 0.5f);
                double lit = Hover.of(n.what());
                for (Path path : paths(n.what().tree(), look)) {
                  if (lit > 0 && look.line() > 0) line(p, to, look, path, foot, lit);
                  one(p, to, look, now, n, path, foot, right, up);
                }
              }
            });
  }

  /** The whole path of one, in its author's color. */
  private static void line(
      PoseStack.Pose p, VertexConsumer to, FireflyLook look, Path path, Vector3f foot, double lit) {
    int color = ARGB.color((int) (255 * lit), color(path.who));
    Vector3f was = path.at(0).add(foot);
    Vector3f wasOut = side(path, 0, was, look);
    for (int i = 1; i <= PIECES; i++) {
      double turn = 2 * Math.PI * i / PIECES;
      Vector3f at = path.at(turn).add(foot);
      Vector3f out = side(path, turn, at, look);
      for (Vector3f v :
          new Vector3f[] {
            new Vector3f(was).sub(wasOut), new Vector3f(was).add(wasOut),
            new Vector3f(at).add(out), new Vector3f(at).sub(out)
          }) to.addVertex(p, v.x, v.y, v.z).setColor(color);
      was = at;
      wasOut = out;
    }
  }

  /** From the middle of the line to its edge, across what the eye sees of it. */
  private static Vector3f side(Path path, double turn, Vector3f at, FireflyLook look) {
    float step = (float) (2 * Math.PI / PIECES);
    Vector3f along = path.at(turn + step).sub(path.at(turn - step));
    double thick = look.line() * SettingsLoader.hover().ring().grown(at.length());
    Vector3f across = along.cross(at);
    return across.lengthSquared() == 0 ? across : across.normalize((float) thick / 2);
  }

  private static void one(
      PoseStack.Pose p, VertexConsumer to, FireflyLook look, double now,
      Nearest<CityForest.Standing> near, Path path, Vector3f foot, Vector3f right, Vector3f up) {
    double bob = Math.sin(now * look.bobSpeed() + path.phase) * look.bob();
    Vector3f at =
        path.at(path.phase + now * look.speed() * path.way).add(foot).add(0, (float) bob, 0);
    var hover = SettingsLoader.hover();
    double lit = Hover.of(near.what());
    Author author = author(path.who);
    double size =
        look.size((double) author.commits() / Math.max(1, busiest)) * hover.size(lit);
    double light = look.light(now, path.phase) * (1 + lit * hover.bright());
    double clear = near.clear() * Math.clamp(light, 0, 1);
    int color = color(path.who);
    int core = ARGB.srgbLerp((float) Math.clamp((light - 1) / 2, 0, WHITEST), color, WHITE);
    halo(p, to, at, right, up, (float) size, ARGB.color((int) (255 * clear * HALO), color));
    float half = (float) (size / look.glow());
    Vector3f nearer = new Vector3f(at).mul(1 - (float) Math.min(0.5, size / at.length()));
    square(p, to, nearer, right, up, half * nearer.length() / at.length(),
        ARGB.color((int) (255 * near.clear() * Math.clamp(0.35 + light, 0, 1)), core));
  }

  private static void square(
      PoseStack.Pose p, VertexConsumer to, Vector3f at, Vector3f right, Vector3f up, float size,
      int color) {
    corner(p, to, at, right, up, -size, size, color);
    corner(p, to, at, right, up, -size, -size, color);
    corner(p, to, at, right, up, size, -size, color);
    corner(p, to, at, right, up, size, size, color);
  }

  /** Light that is gone at its edge, in eight slices around its middle so it looks round. */
  private static void halo(
      PoseStack.Pose p, VertexConsumer to, Vector3f at, Vector3f right, Vector3f up, float size,
      int color) {
    int none = ARGB.color(0, color);
    for (int i = 0; i < 8; i += 2) {
      corner(p, to, at, right, up, 0, 0, color);
      for (int n = 0; n < 3; n++) {
        double a = (i + n) * Math.PI / 4;
        corner(
            p, to, at, right, up, (float) Math.cos(a) * size, (float) Math.sin(a) * size, none);
      }
    }
  }

  private static void corner(
      PoseStack.Pose p, VertexConsumer to, Vector3f at, Vector3f right, Vector3f up, float x,
      float y, int color) {
    to.addVertex(
            p, at.x + right.x * x + up.x * y, at.y + right.y * x + up.y * y,
            at.z + right.z * x + up.z * y)
        .setColor(color);
  }
}
