package io.codecity.mod;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.codecity.core.city.AuthorColors;
import io.codecity.core.city.AuthorShapes;
import io.codecity.core.city.FileIcons;
import io.codecity.core.render.Trees;
import io.codecity.core.scan.Author;
import io.codecity.core.settings.AllayLook;
import io.codecity.core.settings.HoverLook;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.core.tree.Orbit;
import io.codecity.core.tree.Swoop;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.allay.AllayModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.state.AllayRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Flies one of the game's allays around each tree for everyone who worked on its commit, in their
 * own color, with sparkles behind it. They are only drawn, so nothing can happen to them.
 */
@Environment(EnvType.CLIENT)
public final class Allays {
  private static final String PART = "Allays";
  /** How often to look for the nearest trees again, in ticks. A forest can have very many. */
  private static final int LOOKS_EVERY = 10;
  /** How many more are kept than are drawn, for whoever is quick in between. */
  private static final double SPARE = 1.2;
  /** How many straight pieces the ring along a path is made of. */
  private static final int PIECES = 96;
  /** The pictures the game's own sparkles go through as they go out. */
  private static final List<Identifier> GLITTER =
      IntStream.rangeClosed(0, 7)
          .mapToObj(n -> Identifier.withDefaultNamespace("textures/particle/glitter_" + n + ".png"))
          .toList()
          .reversed();
  /** Shapes side by side, each as wide as it is high. */
  private static final Identifier SHAPES = CodeCityMod.id("textures/sparkles.png");
  private static final FileIcons.Spot WHOLE = new FileIcons.Spot(0, 0, 1, 1);
  static final Identifier BLUE =
      Identifier.withDefaultNamespace("textures/entity/allay/allay.png");
  /** The same without its own blue, which would muddy the color of an author. */
  private static final Identifier PALE = CodeCityMod.id("allay");
  private static final RenderType GLOWING = RenderTypes.outline(BLUE);
  /** How fast the game's own ones are taken to fly, which makes them lean ahead a little. */
  private static final float LEANS = 0.15f;
  private static final int TICKS = 20;
  /** Where the game's models have their feet, upside down. */
  private static final float FEET = -1.501f;

  /** The last one a server told of, or null. */
  private static CityForest forest;
  private static final Map<String, Author> AUTHORS = new HashMap<>();
  private static final Map<String, Integer> SHAPE_OF = new HashMap<>();
  private static int shapes;
  private static final Map<CityTree, CityForest.Standing> STANDING = new HashMap<>();
  private static final Map<CityTree, CompletableFuture<List<Path>>> PATHS = new HashMap<>();
  private static AllayLook pathsBy;
  private static Trees trees;
  private static int busiest;
  private static List<CityForest.Standing> near = List.of();
  private static AllayModel model;
  private static Supplier<CityForest> more = () -> null;

  private Allays() {}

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

  /** Every tree of the city you are in. */
  static List<CityForest.Standing> trees() {
    return isHere(forest) ? forest.trees() : List.of();
  }

  /** The color someone's allays have in every city. */
  static int color(String author) {
    return ARGB.opaque(AuthorColors.of(author(author).hue()));
  }

  /** How many commits someone made, or 0 if nobody counted. */
  static int commits(String author) {
    return author(author).commits();
  }

  /** How many commits someone made, as a share of whoever made the most. It sets their size. */
  static double share(String author) {
    return (double) commits(author) / Math.max(1, busiest);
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
    SHAPE_OF.clear();
    STANDING.clear();
    PATHS.clear();
    now.authors().forEach(a -> AUTHORS.put(a.name(), a));
    shapes = shapes();
    SHAPE_OF.putAll(AuthorShapes.of(now.authors(), shapes));
    now.trees().forEach(t -> STANDING.put(t.tree(), t));
    busiest = now.authors().stream().mapToInt(Author::commits).max().orElse(1);
    trees =
        new Trees(
            now.trees().stream().map(CityForest.Standing::tree).toList(), SettingsLoader.trees());
  }

  /** How many shapes the picture has, as a resource pack can have more. */
  private static int shapes() {
    return Safely.make(
        PART,
        () -> {
          try (var in = Minecraft.getInstance().getResourceManager().open(SHAPES);
              NativeImage all = NativeImage.read(in)) {
            return Math.max(1, all.getWidth() / all.getHeight());
          } catch (IOException e) {
            throw new UncheckedIOException(e);
          }
        },
        1);
  }

  /** The shape of someone's sparkles, on the picture of them all. */
  private static FileIcons.Spot shape(String author) {
    int at = SHAPE_OF.computeIfAbsent(author, a -> AuthorShapes.own(a, shapes));
    return new FileIcons.Spot((float) at / shapes, 0, (at + 1f) / shapes, 1);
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
    int most = (int) (SettingsLoader.allays().trees() * SPARE);
    near =
        Nearest.of(forest.trees(), Allays::middle, t -> true, eye.getEyePosition(1), most)
            .stream()
            .map(Nearest::what)
            .toList();
  }

  private static Vec3 middle(CityForest.Standing t) {
    return new Vec3(
        t.tree().x() + 0.5, t.foot() + 1 + t.tree().height() / 2, t.tree().z() + 0.5);
  }

  /**
   * The way one flies: around its tree, starting somewhere, and either way around.
   *
   * @param swoop how it speeds up and slows down, counted from the lowest part of its orbit
   */
  private record Path(String who, Orbit orbit, Swoop swoop, double phase, int way) {
    Vector3f at(double turn) {
      Orbit.Place at = orbit.at(orbit.lowest() + way * turn);
      return new Vector3f((float) at.x() + 0.5f, (float) at.y(), (float) at.z() + 0.5f);
    }
  }

  private static List<Path> paths(CityTree tree, TreeLook shape, AllayLook look) {
    var parts = Trees.shape(tree, shape).keySet();
    List<Path> out = new ArrayList<>();
    for (String who : tree.commit().authors()) {
      SplittableRandom own = new SplittableRandom(tree.seed() * 31 + who.hashCode());
      double phase = own.nextDouble(2 * Math.PI);
      double wide = Mth.lerp(own.nextDouble(), look.near(), look.far());
      double high = tree.height() * Mth.lerp(own.nextDouble(), look.low(), look.high());
      double tilt = Math.toRadians(look.tilt() * (2 * own.nextDouble() - 1));
      Orbit orbit = Orbit.around(
          parts, high, tilt, own.nextDouble(2 * Math.PI), look.narrow(),
          look.rise() * tree.height());
      orbit = orbit.times(wide, size(look, who));
      out.add(new Path(who, orbit, look.swoop(orbit.tilt()), phase, own.nextBoolean() ? 1 : -1));
    }
    return out;
  }

  /** Worked out apart from the game's own work, so nothing stutters, and empty until then. */
  private static List<Path> paths(CityTree tree, AllayLook look) {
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

  /** A square that always faces the eye. */
  private record Sparkle(Vector3f at, float half, int color, FileIcons.Spot part) {}

  private static void draw(LevelSubmitContext frame) {
    AllayLook look = SettingsLoader.allays();
    if (!look.shown() || near.isEmpty()) return;
    var camera = frame.levelState().cameraRenderState;
    double now = Util.getMillis() / 1000.0;
    var nearest = Nearest.of(near, Allays::middle, t -> true, camera.pos, look.trees());
    var shown = Hover.with(nearest, CityForest.Standing.class, Allays::middle, camera.pos);
    Map<Identifier, List<Sparkle>> sparkles = new LinkedHashMap<>();
    for (var n : shown) {
      double lit = Hover.of(n.what());
      double clear = Math.max(lit, Math.min(n.clear(), look.clear(n.away(), over(n))));
      if (clear == 0) continue;
      Vector3f foot = foot(n);
      for (Path path : paths(n.what().tree(), look)) {
        fly(frame, look, now, clear, lit, path, foot);
        trail(sparkles, look, now, n.away(), clear * look.trailLight(lit), path, foot);
      }
    }
    var to = frame.submitNodeCollector();
    if (look.line() > 0 && look.ring() > 0)
      to.submitCustomGeometry(
          frame.poseStack(), RenderTypes.debugQuads(),
          (p, rings) -> {
            for (var n : shown) {
              double lit = Hover.of(n.what());
              if (lit == 0) continue;
              for (Path path : paths(n.what().tree(), look))
                ring(p, rings, look, path, foot(n), lit);
            }
          });
    Vector3f right = camera.orientation.transform(new Vector3f(1, 0, 0));
    Vector3f up = camera.orientation.transform(new Vector3f(0, 1, 0));
    sparkles.forEach(
        (picture, some) ->
            to.submitCustomGeometry(
                frame.poseStack(), RenderTypes.text(picture),
                (p, quads) -> some.forEach(s -> square(p, quads, s, right, up))));
  }

  /** How many blocks someone is over the top of a tree. */
  private static double over(Nearest<CityForest.Standing> n) {
    return -n.at().y - n.what().tree().height() / 2;
  }

  /** Its trunk's foot, seen from the eye. */
  private static Vector3f foot(Nearest<CityForest.Standing> n) {
    return new Vector3f(n.at()).sub(0.5f, (float) n.what().tree().height() / 2, 0.5f);
  }

  /** How far along it would be at one speed. */
  private static double even(AllayLook look, double now, Path path) {
    return path.phase + now * look.speed();
  }

  private static float bob(AllayLook look, double now, Path path) {
    return (float) (Math.sin(now * look.bobSpeed() + path.phase) * look.bob());
  }

  private static double size(AllayLook look, String who) {
    return look.size(share(who));
  }

  private static void fly(
      LevelSubmitContext frame, AllayLook look, double now, double clear, double lit,
      Path path, Vector3f foot) {
    double turn = path.swoop.turn(even(look, now, path));
    Vector3f at = path.at(turn).add(foot).add(0, bob(look, now, path), 0);
    Vector3f ahead = path.at(turn + 0.01).sub(path.at(turn));
    double high = size(look, path.who) * SettingsLoader.hover().size(lit);
    float size = (float) high / EntityTypes.ALLAY.getHeight();
    AllayRenderState state = new AllayRenderState();
    state.ageInTicks = (float) ((now + path.phase) * TICKS % 100_000);
    state.walkAnimationSpeed = LEANS * (float) path.swoop.pace(turn);
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    pose.translate(at.x, at.y - high / 2, at.z);
    pose.rotateDegrees(Axis.YP, (float) Math.toDegrees(Math.atan2(ahead.x, ahead.z)) + 180);
    pose.scale(-size, -size, size);
    pose.translate(0, FEET, 0);
    frame
        .submitNodeCollector()
        .submitModel(
            model(), state, pose, RenderTypes.eyes(PALE), LightCoordsUtil.FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY, ARGB.color((int) (255 * clear), color(path.who)), null, 0);
    HoverLook hover = SettingsLoader.hover();
    // The game's own line can't fade, so it comes and goes halfway, with the one around its tree.
    if (hover.outline() && lit >= 0.5)
      frame
          .submitNodeCollector()
          .submitModel(
              model(), state, pose, GLOWING, LightCoordsUtil.FULL_BRIGHT,
              OverlayTexture.NO_OVERLAY, -1, null, ARGB.opaque(hover.color()));
    pose.popPose();
  }

  /** The game's picture of an allay in grays, to be colored. */
  public static Identifier pale() {
    model();
    return PALE;
  }

  private static AllayModel model() {
    if (model == null) {
      Minecraft mc = Minecraft.getInstance();
      model = new AllayModel(mc.getEntityModels().bakeLayer(ModelLayers.ALLAY));
      mc.getTextureManager().registerProvider(PALE, new Pale());
    }
    return model;
  }

  /** The game's allay in grays, made from its own picture, so it follows resource packs. */
  private static final class Pale extends TextureProvider2d {
    @Override
    public TextureContents prepareState(ResourceManager resources, Identifier id)
        throws IOException {
      TextureContents blue = super.prepareState(resources, BLUE);
      NativeImage out = blue.image();
      for (int x = 0; x < out.getWidth(); x++)
        for (int y = 0; y < out.getHeight(); y++)
          out.setPixel(x, y, ARGB.greyscale(out.getPixel(x, y)));
      return blue;
    }
  }

  /** Sparkles stay where an allay left them, and go out in the order it did. */
  private static void trail(
      Map<Identifier, List<Sparkle>> out, AllayLook look, double now, double away, double seen,
      Path path, Vector3f foot) {
    AllayLook.Trail trail = look.trail(share(path.who));
    if (trail.length() == 0) return;
    FileIcons.Spot part = look.shapes() ? shape(path.who) : WHOLE;
    int hue = author(path.who).hue();
    double loop = 2 * Math.PI * path.orbit.far();
    int places = look.places(trail, loop, away);
    double grows = look.grows(away);
    // As long after each other, so they are farther apart where it flew fast.
    double even = even(look, now, path);
    double passed = even / (2 * Math.PI) * places;
    // From its back on, so they don't cover it.
    double back = path.swoop.turn(even) - size(look, path.who) / 2 / path.orbit.far();
    double from = passed - path.swoop.even(back) / (2 * Math.PI) * places;
    double many = places * trail.length();
    for (long place = (long) Math.floor(passed - from); passed - place < many; place--) {
      double age = (passed - place) / many;
      long spot = Math.floorMod(place, (long) places) * (Integer.MAX_VALUE / places);
      SplittableRandom luck = new SplittableRandom(path.who.hashCode() * 31L + spot);
      double left = now - (passed - place) * 2 * Math.PI / places / Math.max(1e-6, look.speed());
      Vector3f at =
          path.at(path.swoop.turn(2 * Math.PI * place / places))
              .add(foot)
              .add(0, bob(look, left, path), 0);
      double drift = look.drift() * age * grows;
      at.add(
          (float) (drift * (2 * luck.nextDouble() - 1)),
          (float) (drift * (2 * luck.nextDouble() - 1)),
          (float) (drift * (2 * luck.nextDouble() - 1)));
      double light = look.light(now, luck.nextDouble(2 * Math.PI)) * trail.left(age);
      int clear = (int) (255 * Math.clamp(seen * light, 0, 1));
      if (clear == 0) continue;
      float half = (float) (trail.sparkle() * grows * (1 - age / 2) / 2);
      int near = (int) Math.round(look.hues() * (2 * luck.nextDouble() - 1));
      int color = ARGB.opaque(AuthorColors.of(hue + near));
      int own = ARGB.srgbLerp((float) (look.white() * (1 - age)), color, 0xffffffff);
      Identifier picture = look.shapes() ? SHAPES : GLITTER.get((int) (age * GLITTER.size()));
      out.computeIfAbsent(picture, k -> new ArrayList<>())
          .add(new Sparkle(at, half, ARGB.color(clear, own), part));
    }
  }

  /** The whole path of one, in its own color. */
  private static void ring(
      PoseStack.Pose p, VertexConsumer to, AllayLook look, Path path, Vector3f foot, double lit) {
    int color = ARGB.color((int) (255 * lit * look.ring()), color(path.who));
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

  /** From the middle of the ring's line to its edge, across what the eye sees of it. */
  private static Vector3f side(Path path, double turn, Vector3f at, AllayLook look) {
    float step = (float) (2 * Math.PI / PIECES);
    Vector3f along = path.at(turn + step).sub(path.at(turn - step));
    double thick = look.line() * look.grows(at.length());
    Vector3f across = along.cross(at);
    return across.lengthSquared() == 0 ? across : across.normalize((float) thick / 2);
  }

  private static void square(
      PoseStack.Pose p, VertexConsumer to, Sparkle s, Vector3f right, Vector3f up) {
    // From its upper left corner, down and around.
    for (int[] c : new int[][] {{0, 1}, {0, 0}, {1, 0}, {1, 1}}) {
      float x = (2 * c[0] - 1) * s.half;
      float y = (2 * c[1] - 1) * s.half;
      to.addVertex(
              p, s.at.x + right.x * x + up.x * y, s.at.y + right.y * x + up.y * y,
              s.at.z + right.z * x + up.z * y)
          .setColor(s.color)
          .setUv(
              c[0] == 0 ? s.part.left() : s.part.right(),
              c[1] == 0 ? s.part.bottom() : s.part.top())
          .setLight(LightCoordsUtil.FULL_BRIGHT);
    }
  }
}
