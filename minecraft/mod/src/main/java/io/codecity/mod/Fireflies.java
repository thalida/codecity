package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.AuthorColors;
import io.codecity.core.render.Trees;
import io.codecity.core.scan.Author;
import io.codecity.core.settings.FireflyLook;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.tree.CityTree;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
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
  /** How far the path of one can lean, in degrees. */
  private static final double TILT = 30;
  /** How much of the hue is left at the brightest. */
  private static final double WHITEST = 0.6;
  /** Its light is only this strong at its middle, so its own color stays clear. */
  private static final double HALO = 0.6;

  /** The last one a server told of, or null. */
  private static CityForest forest;
  private static final Map<String, Author> AUTHORS = new HashMap<>();
  private static final Map<CityTree, CityForest.Standing> STANDING = new HashMap<>();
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

  private static void draw(LevelSubmitContext frame) {
    FireflyLook look = SettingsLoader.fireflies();
    if (!look.shown() || near.isEmpty()) return;
    var camera = frame.levelState().cameraRenderState;
    double now = Util.getMillis() / 1000.0;
    var shown = Nearest.of(near, Fireflies::middle, t -> true, camera.pos, look.trees());
    Vector3f right = camera.orientation.transform(new Vector3f(0.5f, 0, 0));
    Vector3f up = camera.orientation.transform(new Vector3f(0, 0.5f, 0));
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(), RenderTypes.debugQuads(),
            (p, to) -> {
              for (var n : shown)
                for (String who : n.what().tree().commit().authors())
                  one(p, to, look, now, n, who, right, up);
            });
  }

  private static void one(
      PoseStack.Pose p, VertexConsumer to, FireflyLook look, double now,
      Nearest<CityForest.Standing> near, String who, Vector3f right, Vector3f up) {
    CityTree tree = near.what().tree();
    SplittableRandom own = new SplittableRandom(tree.seed() * 31 + who.hashCode());
    double phase = own.nextDouble(2 * Math.PI);
    double out = tree.width() / 2 * (look.near() + (look.far() - look.near()) * own.nextDouble());
    double high = tree.height() * (look.low() + (look.high() - look.low()) * own.nextDouble());
    double tilt = Math.toRadians(own.nextDouble(-TILT, TILT));
    double way = own.nextDouble(2 * Math.PI);
    double turn = phase + now * look.speed() * (own.nextBoolean() ? 1 : -1);
    double y =
        high - tree.height() / 2
            + Math.sin(turn - way) * Math.sin(tilt) * out
            + Math.sin(now * look.bobSpeed() + phase) * look.bob();
    // Never into the ground, however far its path leans.
    y = Math.max(y, 1 - tree.height() / 2);
    Vector3f at =
        new Vector3f(near.at()).add(
            (float) (Math.cos(turn) * out), (float) y, (float) (Math.sin(turn) * out));
    var hover = SettingsLoader.hover();
    double lit = Hover.of(near.what());
    Author author = author(who);
    double size =
        look.size((double) author.commits() / Math.max(1, busiest)) * hover.size(lit);
    double light = look.light(now, phase) * (1 + lit * hover.bright());
    double clear = near.clear() * Math.clamp(light, 0, 1);
    int color = color(who);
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
