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
import io.codecity.core.settings.Scale;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.core.tree.Flight;
import io.codecity.core.tree.Place;
import io.codecity.core.tree.Spiral;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.DoubleStream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.allay.AllayModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.culling.Frustum;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Flies one of the game's allays for everyone who made commits, in their own color, from one of
 * their trees near you to the next. The trees they worked on have sparkles in that color too.
 * They are only drawn, so nothing can happen to them.
 */
@Environment(EnvType.CLIENT)
public final class Allays {
  private static final String PART = "Allays";
  /** How often to look for the nearest trees again, in ticks. A forest can have very many. */
  private static final int LOOKS_EVERY = 10;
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
  /** How long the pieces of its way are that leave sparkles, in seconds. */
  private static final double STEP = 0.05;
  /** After this many seconds without a picture, a trail isn't worth catching up on. */
  private static final double GAP = 0.5;
  /** How much of a tree or an allay has to be in the picture to count as in it, in blocks. */
  private static final double ROOM = 2;
  /** Where the game's models have their feet, upside down. */
  private static final float FEET = -1.501f;

  /** The last one a server told of, or null. */
  private static CityForest forest;
  private static final Map<String, Author> AUTHORS = new HashMap<>();
  private static final Map<String, Integer> SHAPE_OF = new HashMap<>();
  private static int shapes;
  private static final Map<CityTree, CityForest.Standing> STANDING = new HashMap<>();
  private static final Map<CityForest.Standing, CompletableFuture<List<Path>>> PATHS =
      new HashMap<>();
  private static AllayLook pathsBy;
  private static Trees trees;
  private static Scale commits = Scale.of(DoubleStream.empty());
  private static List<CityForest.Standing> near = List.of();
  /**
   * The trees that each of their authors flies between, the closest first. They are all in front of
   * you, unless someone has none there.
   */
  private static Map<String, List<CityForest.Standing>> rounds = Map.of();
  private static final Map<String, Flyer> FLYERS = new HashMap<>();
  /** Who has flown here before. The first time, each starts where people walk. */
  private static final Set<String> STARTED = new HashSet<>();
  /** The tree they last came to because someone looked at it, until nobody does. */
  private static CityForest.Standing called;
  /** What was in the picture last, or null before the first. */
  private static Frustum view;
  private static double last;
  private static AllayModel model;
  private static Supplier<CityForest> more = () -> null;

  private Allays() {}

  static void start() {
    ClientPlayNetworking.registerGlobalReceiver(CityForest.TYPE, (sent, context) -> use(sent));
    // Another world's cities have the same numbers.
    ClientPlayConnectionEvents.DISCONNECT.register((connection, mc) -> mc.execute(Allays::forget));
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

  /** How many commits someone made, from 0 for the fewest to 1 for the most. It sets their size. */
  static double share(String author) {
    return commits.share(commits(author));
  }

  /** Where someone's allay is, or null while it is nowhere near. */
  static Vec3 place(String author) {
    Flyer f = FLYERS.get(author);
    return f == null ? null : new Vec3(f.at.x(), f.at.y(), f.at.z());
  }

  static boolean isShown() {
    return !near.isEmpty();
  }

  private static Author author(String name) {
    // A scan from before they were counted has none.
    Author known = AUTHORS.get(name);
    return known != null ? known : new Author(name, 0, Math.floorMod(name.hashCode(), 360));
  }

  private static void forget() {
    forest = null;
    trees = null;
    called = null;
    near = List.of();
    rounds = Map.of();
    FLYERS.clear();
    STARTED.clear();
    AUTHORS.clear();
    SHAPE_OF.clear();
    STANDING.clear();
    PATHS.clear();
  }

  private static void use(CityForest now) {
    forget();
    forest = now;
    now.authors().forEach(a -> AUTHORS.put(a.name(), a));
    shapes = shapes();
    SHAPE_OF.putAll(AuthorShapes.of(now.authors(), shapes));
    now.trees().forEach(t -> STANDING.put(t.tree(), t));
    commits = Scale.of(now.authors().stream().mapToDouble(Author::commits));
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
      rounds = Map.of();
      FLYERS.clear();
      return;
    }
    if (!near.isEmpty() && eye.tickCount % LOOKS_EVERY != 0) return;
    AllayLook look = SettingsLoader.allays();
    // Those around someone keep their allays flying, whichever way they look.
    near =
        Stream.of(null, view)
            .flatMap(
                v -> Nearest.of(forest.trees(), Allays::space, eye.getEyePosition(1), v).stream())
            .map(Nearest::what)
            .distinct()
            .toList();
    Vec3 ahead = eye.getViewVector(1);
    Map<CityForest.Standing, Double> counts = new HashMap<>();
    Map<String, List<CityForest.Standing>> all = new HashMap<>();
    for (CityForest.Standing t : near) {
      Vec3 from = middle(t).subtract(eye.getEyePosition(1));
      if (look.clear(from.length(), -from.y - t.tree().height() / 2) == 0) continue;
      counts.put(t, look.counts(from.length(), from.normalize().dot(ahead)));
      for (String who : t.tree().commit().authors())
        all.computeIfAbsent(who, k -> new ArrayList<>()).add(t);
    }
    all.replaceAll(
        (who, some) -> {
          var inView = some.stream().filter(t -> isInView(t, look)).toList();
          return (inView.isEmpty() ? some : inView)
              .stream()
              .sorted(Comparator.comparingDouble(counts::get)).limit(look.among()).toList();
        });
    rounds = all;
  }

  /** How someone flies around a tree, or null if nobody knows yet. */
  private static Spiral spiral(String who, CityForest.Standing tree, AllayLook look) {
    Path path = path(who, tree, look);
    return path == null ? null : path.spiral;
  }

  /** Goes by where an allay comes to it, as the top of a close one is often over the picture. */
  private static boolean isInView(CityForest.Standing t, AllayLook look) {
    double high = t.foot() + 1 + look.low() * t.tree().height();
    return isInView(new Place(t.tree().x() + 0.5, high, t.tree().z() + 0.5));
  }

  private static boolean isInView(Place at) {
    Vec3 there = new Vec3(at.x(), at.y(), at.z());
    return view == null || view.isVisible(AABB.ofSize(there, ROOM, ROOM, ROOM));
  }

  private static AABB space(CityForest.Standing t) {
    return AABB.ofSize(middle(t), t.tree().width(), t.tree().height(), t.tree().width());
  }

  private static Vec3 middle(CityForest.Standing t) {
    return new Vec3(
        t.tree().x() + 0.5, t.foot() + 1 + t.tree().height() / 2, t.tree().z() + 0.5);
  }

  /** How someone's allay spirals up one tree, and how far along the first time. */
  private record Path(String who, Spiral spiral, double phase) {}

  private static List<Path> paths(CityForest.Standing at, TreeLook shape, AllayLook look) {
    CityTree tree = at.tree();
    var parts = Trees.shape(tree, shape).keySet();
    Spiral plain =
        Spiral.around(
            parts, look.low() * tree.height(), look.high() * tree.height(), look.narrow());
    List<Path> out = new ArrayList<>();
    for (String who : tree.commit().authors()) {
      SplittableRandom own = new SplittableRandom(tree.seed() * 31 + who.hashCode());
      double wide = Mth.lerp(own.nextDouble(), look.near(), look.far());
      Spiral spiral =
          plain
              .times(wide, size(look, who))
              .at(new Place(tree.x() + 0.5, at.foot() + 1, tree.z() + 0.5))
              .winding(look.turns(), own.nextBoolean() ? 1 : -1)
              .starting(own.nextDouble(2 * Math.PI));
      out.add(new Path(who, spiral, own.nextDouble(spiral.top())));
    }
    return out;
  }

  /** Worked out apart from the game's own work, so nothing stutters, and empty until then. */
  private static List<Path> paths(CityForest.Standing tree, AllayLook look) {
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

  /** How someone circles a tree, or null if it isn't theirs or not worked out yet. */
  private static Path path(String who, CityForest.Standing tree, AllayLook look) {
    for (Path p : paths(tree, look)) if (p.who.equals(who)) return p;
    return null;
  }

  /**
   * A sparkle an allay left.
   *
   * @param drift how far it floats off until it is gone
   * @param lasts how many seconds that takes
   * @param luck when it twinkles, and which ones still show from afar
   */
  private record Left(
      Place at, Place drift, double born, double lasts, int color, int luck) {}

  /** When someone's allay circled a tree. Until it leaves, nobody knows till when. */
  private record Visit(CityForest.Standing tree, double from, double till) {
    private boolean had(CityForest.Standing tree, double when) {
      return tree.equals(this.tree) && when >= from && when < till;
    }

    private Visit until(double when) {
      return new Visit(tree, from, Math.min(till, when));
    }
  }

  /** Someone's allay, and what it left behind. */
  private static final class Flyer {
    private final String who;
    private final Flight<CityForest.Standing> flight;
    private final List<Left> trail = new ArrayList<>();
    private final SplittableRandom luck;
    private Place at;
    private Place moved = new Place(0, 0, 0);
    private double fast;
    /** How far it is from where its next sparkle goes. */
    private double due;
    private double came;
    private Visit visit;
    private Visit before;

    private Flyer(String who, CityForest.Standing tree, Spiral spiral, double along, double now) {
      this.who = who;
      flight = new Flight<>(tree, spiral, along);
      luck = new SplittableRandom(who.hashCode());
      at = flight.at();
      came = now;
      visit = before = new Visit(tree, now, Double.MAX_VALUE);
    }

    /** Keeps in mind where it has been, as sparkles it brought stay for a moment. */
    private void visit(double now) {
      boolean open = visit.till == Double.MAX_VALUE;
      if (open && flight.isAtTree() && visit.tree.equals(flight.tree())) return;
      visit = visit.until(now);
      if (!flight.isAtTree()) return;
      before = visit;
      visit = new Visit(flight.tree(), now, Double.MAX_VALUE);
    }

    /** Whether it was at a tree at some moment not long ago. */
    private boolean was(CityForest.Standing tree, double when) {
      return visit.had(tree, when) || before.had(tree, when);
    }

    /** Goes to a tree at once, with a burst of sparkles at both ends that someone can see. */
    private void jump(
        CityForest.Standing tree, Spiral spiral, AllayLook look, double now, boolean seen) {
      if (seen) burst(look, now);
      flight.put(tree, spiral, 0);
      at = flight.at();
      came = now;
      visit(now);
      if (seen) burst(look, now);
    }

    private void burst(AllayLook look, double now) {
      for (int i = 0; i < look.burst(); i++)
        leave(look, at, size(look, who), now, look.burstLasts());
    }

    private void leave(AllayLook look, Place from, double drift, double now, double lasts) {
      int hue = author(who).hue() + (int) Math.round(look.hues() * side());
      trail.add(
          new Left(
              from, new Place(drift * side(), drift * side(), drift * side()), now,
              lasts, ARGB.opaque(AuthorColors.of(hue)), luck.nextInt(Integer.MAX_VALUE)));
    }

    private double side() {
      return 2 * luck.nextDouble() - 1;
    }

    /** Where it can go. Called to a tree farther off, it flies around that one first. */
    private List<CityForest.Standing> stops() {
      List<CityForest.Standing> near = rounds.getOrDefault(who, List.of());
      CityForest.Standing here = flight.tree();
      if (!here.equals(called) || near.contains(here)) return near;
      return Stream.concat(near.stream(), Stream.of(here)).toList();
    }

    private void fly(AllayLook look, double now, double passed) {
      AllayLook.Trail behind = look.trail(share(who));
      trail.removeIf(l -> now - l.born >= l.lasts);
      boolean leaves = passed < GAP && behind.lasts() > 0;
      int steps = leaves ? Math.max(1, (int) Math.ceil(passed / STEP)) : 1;
      double each = passed / steps;
      for (int i = 1; i <= steps && each > 0; i++) {
        Place was = at;
        flight.step(each, look.flies(), stops(), t -> spiral(who, t, look));
        double when = now - passed + i * each;
        visit(when);
        at = bobbing(look, when);
        moved = at.minus(was);
        double far = moved.length();
        fast = far / each;
        if (!leaves || far == 0) continue;
        double apart = 1 / behind.sparkles();
        // From its back, so they don't cover it.
        double back = size(look, who) / 2 / far;
        for (; due < far; due += apart)
          leave(look, was.plus(moved, due / far - back), look.drift(), when, behind.lasts());
        due -= far;
      }
    }

    private Place bobbing(AllayLook look, double when) {
      Place at = flight.at();
      double up = Math.sin(when * look.bobSpeed() + who.hashCode() % TICKS) * look.bob();
      return new Place(at.x(), at.y() + up, at.z());
    }
  }

  /** A square that always faces the eye. */
  private record Sparkle(Vector3f at, float half, int color, FileIcons.Spot part) {}

  private static void draw(LevelSubmitContext frame) {
    double now = Util.getMillis() / 1000.0;
    double passed = now - last;
    last = now;
    AllayLook look = SettingsLoader.allays();
    if (!look.shown() || near.isEmpty()) return;
    var camera = frame.levelState().cameraRenderState;
    view = new Frustum(camera.cullFrustum);
    var nearest = Nearest.of(near, Allays::space, camera.pos, view);
    var shown = Hover.with(nearest, CityForest.Standing.class, Allays::middle, camera.pos);
    Map<Identifier, List<Sparkle>> sparkles = new LinkedHashMap<>();
    for (var n : shown) {
      double lit = Hover.of(n.what());
      double clear = Math.max(lit, Math.min(n.clear(), look.clear(n.away(), over(n))));
      if (clear == 0) continue;
      for (Path path : paths(n.what(), look))
        twinkle(sparkles, look, now, n, clear * look.trailLight(lit), path, camera.pos);
    }
    gather(look, now, camera.pos);
    for (Flyer f : FLYERS.values()) {
      f.fly(look, now, passed);
      double lit = f.flight.isAtTree() ? Hover.of(f.flight.tree()) : 0;
      double clear = clear(look, f, camera.pos);
      if (clear > 0) allay(frame, look, now, clear, lit, f, camera.pos);
      trail(sparkles, look, now, f, look.trailLight(lit), camera.pos);
    }
    var to = frame.submitNodeCollector();
    Vector3f right = camera.orientation.transform(new Vector3f(1, 0, 0));
    Vector3f up = camera.orientation.transform(new Vector3f(0, 1, 0));
    sparkles.forEach(
        (picture, some) ->
            to.submitCustomGeometry(
                frame.poseStack(), RenderTypes.text(picture),
                (p, quads) -> some.forEach(s -> square(p, quads, s, right, up))));
  }

  /**
   * Everyone whose trees are near has their allay here. One you can't see is at once at their closest
   * tree in front of you. One you can see flies on its own. Looking at a tree calls its people there.
   */
  private static void gather(AllayLook look, double now, Vec3 eye) {
    FLYERS.values().removeIf(
        f -> !rounds.containsKey(f.who) && clear(look, f, eye) == 0 && f.trail.isEmpty());
    rounds.forEach(
        (who, trees) -> {
          Flyer f = FLYERS.get(who);
          if (f != null) {
            if (look.moves() && (clear(look, f, eye) == 0 || !isInView(f.at)))
              show(look, now, eye, f, trees);
            return;
          }
          CityForest.Standing tree = STARTED.contains(who) ? trees.getFirst() : first(trees, look);
          Path path = path(who, tree, look);
          if (path == null) return;
          STARTED.add(who);
          FLYERS.put(who, new Flyer(who, tree, path.spiral, path.phase, now));
        });
    // Looking past it for a moment doesn't call them back.
    if (called != null && Hover.of(called) == 0) called = null;
    if (!look.comes() || !(FileCard.lookedAt() instanceof CityForest.Standing tree)) return;
    List<Path> paths = paths(tree, look);
    if (tree.equals(called) || paths.isEmpty()) return;
    called = tree;
    for (Path path : paths) {
      Flyer f = FLYERS.get(path.who);
      if (f != null && f.flight.isAtTree() && f.flight.tree().equals(tree)) continue;
      // Not behind the tree, where nobody would see it come.
      Spiral front = path.spiral.facing(new Place(eye.x, eye.y, eye.z));
      if (f == null) FLYERS.put(path.who, new Flyer(path.who, tree, front, 0, now));
      else f.jump(tree, front, look, now, true);
    }
  }

  /** Has an allay you can't see come where you can, at another of its trees if there is one. */
  private static void show(
      AllayLook look, double now, Vec3 eye, Flyer f, List<CityForest.Standing> trees) {
    Place you = new Place(eye.x, eye.y, eye.z);
    CityForest.Standing here = f.flight.tree();
    boolean gone = clear(look, f, eye) == 0;
    Stream.concat(
            trees.stream().filter(t -> !t.equals(here)), trees.stream().filter(here::equals))
        .filter(t -> spiral(f.who, t, look) != null)
        .filter(
            t -> {
              Place to = spiral(f.who, t, look).facing(you).at(0);
              return clear(look, to, eye) > 0 && (gone || isInView(to));
            })
        .findFirst()
        .ifPresent(t -> f.jump(t, spiral(f.who, t, look).facing(you), look, now, true));
  }

  /** The closest one in sight of the gem, or else the closest to any road, or to you. */
  private static CityForest.Standing first(List<CityForest.Standing> trees, AllayLook look) {
    CityIcons here = IconRenderer.here();
    if (here == null || here.streets().isEmpty()) return trees.getFirst();
    Vec3 gem = new Vec3(here.gem().x(), here.gem().y(), here.gem().z());
    CityForest.Standing by =
        Collections.min(trees, Comparator.comparingDouble(t -> middle(t).distanceToSqr(gem)));
    if (middle(by).distanceTo(gem) < look.seen()) return by;
    return Collections.min(trees, Comparator.comparingDouble(t -> toRoad(t, here)));
  }

  private static double toRoad(CityForest.Standing t, CityIcons city) {
    return city.streets().stream()
        .mapToDouble(s -> s.grounds().away(t.tree().x(), t.tree().z()))
        .min()
        .orElseThrow();
  }

  /** How much of someone's allay there is to see. */
  private static double clear(AllayLook look, Flyer f, Vec3 eye) {
    double lit = f.flight.isAtTree() ? Hover.of(f.flight.tree()) : 0;
    if (f.flight.tree().equals(FileCard.lookedAt())) return 1;
    return Math.max(lit, clear(look, f.at, eye));
  }

  private static double clear(AllayLook look, Place at, Vec3 eye) {
    Vector3f from = from(at, eye);
    return look.clear(from.length(), -from.y);
  }

  private static Vector3f from(Place at, Vec3 eye) {
    return new Vec3(at.x(), at.y(), at.z()).subtract(eye).toVector3f();
  }

  /** How many blocks someone is over the top of a tree. */
  private static double over(Nearest<CityForest.Standing> n) {
    return -n.at().y - n.what().tree().height() / 2;
  }

  private static double size(AllayLook look, String who) {
    return look.size(share(who));
  }

  private static void allay(
      LevelSubmitContext frame, AllayLook look, double now, double clear, double lit, Flyer f,
      Vec3 eye) {
    HoverLook hover = SettingsLoader.hover();
    double here = hover.comes() == 0 ? 1 : Math.clamp((now - f.came) / hover.comes(), 0, 1);
    if (here == 0) return;
    Vector3f at = from(f.at, eye);
    double high = size(look, f.who) * hover.size(lit) * here;
    float size = (float) high / EntityTypes.ALLAY.getHeight();
    AllayRenderState state = new AllayRenderState();
    state.ageInTicks = (float) (now * TICKS % 100_000) + f.who.hashCode() % 1000;
    state.walkAnimationSpeed = LEANS * (float) (f.fast / look.flies().fast());
    PoseStack pose = frame.poseStack();
    pose.pushPose();
    pose.translate(at.x, at.y - high / 2, at.z);
    pose.rotateDegrees(Axis.YP, (float) Math.toDegrees(Math.atan2(f.moved.x(), f.moved.z())) + 180);
    pose.scale(-size, -size, size);
    pose.translate(0, FEET, 0);
    frame
        .submitNodeCollector()
        .submitModel(
            model(), state, pose, RenderTypes.eyes(PALE), LightCoordsUtil.FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY, ARGB.color((int) (255 * clear), color(f.who)), null, 0);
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
      Map<Identifier, List<Sparkle>> out, AllayLook look, double now, Flyer f, double bright,
      Vec3 eye) {
    AllayLook.Trail trail = look.trail(share(f.who));
    boolean looked = f.flight.tree().equals(FileCard.lookedAt());
    for (Left l : f.trail) {
      double age = Math.clamp((now - l.born) / l.lasts, 0, 1);
      Vector3f at = from(l.at.plus(l.drift, age), eye);
      double seen = looked && l.born >= f.came ? 1 : look.clear(at.length(), -at.y);
      sparkle(
          out, look, now, f.who, at, trail.sparkle(), l.color, l.luck, age,
          seen * bright * trail.left(age));
    }
  }

  /**
   * Sparkles that come and go around a tree, each time somewhere else, for who worked on it. Most
   * only come while their allay circles it.
   */
  private static void twinkle(
      Map<Identifier, List<Sparkle>> out, AllayLook look, double now,
      Nearest<CityForest.Standing> tree, double bright, Path path, Vec3 eye) {
    int hue = author(path.who).hue();
    Flyer flyer = FLYERS.get(path.who);
    for (int i = 0; i < look.left(); i++) {
      double turns = now / look.stay() + path.phase + (double) i / look.left();
      long turn = (long) Math.floor(turns);
      double age = turns - turn;
      double born = now - age * look.stay();
      if (!look.stays(i) && (flyer == null || !flyer.was(tree.what(), born))) continue;
      long own = tree.what().tree().seed() * 31 + path.who.hashCode();
      SplittableRandom luck = new SplittableRandom(own * 31 + turn * look.left() + i);
      Place on = path.spiral.on(luck.nextDouble(), luck.nextDouble(2 * Math.PI));
      double up = look.drift() * age;
      int near = (int) Math.round(look.hues() * (2 * luck.nextDouble() - 1));
      sparkle(
          out, look, now, path.who, from(new Place(on.x(), on.y() + up, on.z()), eye),
          look.leftSize(),
          ARGB.opaque(AuthorColors.of(hue + near)), i, age, bright * Math.sin(Math.PI * age));
    }
  }

  /**
   * @param big how big it starts, in blocks
   * @param luck when it twinkles, and which ones still show from afar
   * @param age from 0, new, to 1, gone
   */
  private static void sparkle(
      Map<Identifier, List<Sparkle>> out, AllayLook look, double now, String who, Vector3f at,
      double big, int color, int luck, double age, double bright) {
    double away = at.length();
    if (luck % look.skips(away) != 0) return;
    int clear = (int) (255 * Math.clamp(bright * look.light(now, luck % 1000), 0, 1));
    if (clear == 0) return;
    float half = (float) (big * look.grows(away) * (1 - age / 2) / 2);
    int own = ARGB.srgbLerp((float) (look.white() * (1 - age)), color, 0xffffffff);
    int step = Math.min(GLITTER.size() - 1, (int) (age * GLITTER.size()));
    Identifier picture = look.shapes() ? SHAPES : GLITTER.get(step);
    out.computeIfAbsent(picture, k -> new ArrayList<>())
        .add(new Sparkle(at, half, ARGB.color(clear, own), look.shapes() ? shape(who) : WHOLE));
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
