package io.codecity.mod;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.codecity.core.city.AuthorColors;
import io.codecity.core.city.AuthorShapes;
import io.codecity.core.city.FileIcons;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Trees;
import io.codecity.core.scan.Author;
import io.codecity.core.settings.AllayLook;
import io.codecity.core.settings.HoverLook;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.core.tree.CityTree;
import io.codecity.core.tree.Flight;
import io.codecity.core.tree.Loop;
import io.codecity.core.tree.Orbit;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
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
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Flies one of the game's allays for everyone who made commits, in their own color, from one of
 * their trees near you to the next. The trees they worked on have sparkles in that color too. Where
 * few have any, others come by for a while.
 * They are only drawn, so nothing can happen to them.
 */
@Environment(EnvType.CLIENT)
public final class Allays {
  private static final String PART = "Allays";
  /** How often to look for the nearest trees again, in ticks. A forest can have very many. */
  private static final int LOOKS_EVERY = 10;
  /** How many more are kept than are drawn, for whoever is quick in between. */
  private static final double SPARE = 1.2;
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
  /** How much room an allay needs to come without any of it showing, in blocks. */
  private static final double ROOM = 2;
  /** In how many places on a loop to look for one that is out of sight. */
  private static final int SPOTS = 8;
  /** How far along a street visitors fly straight on, in how many times as far as it is wide. */
  private static final double STRAIGHT = 2.5;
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
  private static int busiest;
  private static List<CityForest.Standing> near = List.of();
  /** The trees near you that each of their authors can fly to. */
  private static Map<String, List<CityForest.Standing>> rounds = Map.of();
  private static final Map<String, Flyer> FLYERS = new HashMap<>();
  /** Who has flown here before. The first time, each starts where people walk. */
  private static final Set<String> STARTED = new HashSet<>();
  /** The tree they last came to because someone looked at it, until nobody does. */
  private static CityForest.Standing called;
  /** The trees of everyone who has any, and who of them came by when. */
  private static final Map<String, List<CityForest.Standing>> HOMES = new HashMap<>();
  private static final Map<String, Double> VISITS = new HashMap<>();
  /** Everyone who can come by, whoever it is the longest ago for first. */
  private static final Deque<String> WAITING = new ArrayDeque<>();
  /** Where visitors fly near you. */
  private static List<Stop.Perch> perches = List.of();
  /** What was in the picture last, or null before the first. */
  private static Frustum view;
  private static double last;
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

  private static void use(CityForest now) {
    forest = now;
    near = List.of();
    rounds = Map.of();
    FLYERS.clear();
    STARTED.clear();
    HOMES.clear();
    VISITS.clear();
    WAITING.clear();
    AUTHORS.clear();
    SHAPE_OF.clear();
    STANDING.clear();
    PATHS.clear();
    now.authors().forEach(a -> AUTHORS.put(a.name(), a));
    shapes = shapes();
    SHAPE_OF.putAll(AuthorShapes.of(now.authors(), shapes));
    now.trees().forEach(t -> STANDING.put(t.tree(), t));
    for (CityForest.Standing t : now.trees())
      for (String who : t.tree().commit().authors())
        HOMES.computeIfAbsent(who, k -> new ArrayList<>()).add(t);
    List<String> all = new ArrayList<>(HOMES.keySet());
    Collections.shuffle(all);
    WAITING.addAll(all);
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
      rounds = Map.of();
      FLYERS.clear();
      VISITS.clear();
      return;
    }
    if (!near.isEmpty() && eye.tickCount % LOOKS_EVERY != 0) return;
    AllayLook look = SettingsLoader.allays();
    int most = (int) (look.trees() * SPARE);
    near =
        Nearest.of(forest.trees(), Allays::middle, t -> true, eye.getEyePosition(1), most)
            .stream()
            .map(Nearest::what)
            .toList();
    Map<String, List<CityForest.Standing>> all = new HashMap<>();
    for (CityForest.Standing t : near) {
      Vec3 from = middle(t).subtract(eye.getEyePosition(1));
      if (look.clear(from.length(), -from.y - t.tree().height() / 2) == 0) continue;
      for (String who : t.tree().commit().authors())
        all.computeIfAbsent(who, k -> new ArrayList<>()).add(t);
    }
    rounds = all;
    double now = Util.getMillis() / 1000.0;
    perches = perches(look, eye.getEyePosition(1));
    catchUp(look, now, eye);
    invite(look, now, eye);
  }

  /** The gem and the spots along streets that are close enough to you to see someone there. */
  private static List<Stop.Perch> perches(AllayLook look, Vec3 eye) {
    CityIcons here = IconRenderer.here();
    if (here == null || look.company() == 0) return List.of();
    List<Stop.Perch> out = new ArrayList<>();
    CityIcons.Gem gem = here.gem();
    double wide = SettingsLoader.gem().radius(gem.street());
    out.add(
        new Stop.Perch(new Orbit.Place(gem.x(), gem.y() + 2 * wide, gem.z()), 2 * wide, true));
    for (CityIcons.Street s : here.streets()) {
      BlockRect road = s.road();
      double x = road.maxX() - road.minX();
      double z = road.maxZ() - road.minZ();
      double narrow = Math.min(x, z);
      int many = (int) Math.ceil(Math.max(x, z) / (STRAIGHT * narrow));
      for (int i = 0; i < many; i++) {
        double along = (i + 0.5) / many;
        out.add(
            new Stop.Perch(
                new Orbit.Place(
                    road.minX() + x * (x > z ? along : 0.5), s.ground() + look.street(),
                    road.minZ() + z * (x > z ? 0.5 : along)),
                narrow / 4, false));
      }
    }
    out.removeIf(p -> look.clear(from(p.at(), eye).length(), 0) == 0);
    return out;
  }

  /** Brings those who have been out of sight for a while to the nearest of their trees. */
  private static void catchUp(AllayLook look, double now, Entity eye) {
    for (Flyer f : FLYERS.values()) {
      if (!isHidden(f.at, eye)) f.noticed = now;
      if (look.moves() == 0 || now - f.noticed < look.moves()) continue;
      double far = from(f.at, eye.getEyePosition(1)).length();
      // The last one is the nearest.
      for (CityForest.Standing t : rounds.getOrDefault(f.who, List.of()).reversed()) {
        Path path = path(f.who, t, look);
        if (path == null || t.equals(f.flight.tree())) break;
        Double even = hidden(path.loop, eye);
        if (even == null) continue;
        if (from(path.loop.at(even), eye.getEyePosition(1)).length() >= far) break;
        f.jump(t, path.loop, even, look, now, false);
        break;
      }
    }
  }

  /** Has someone without any trees near you come by, one after the other, if few others are here. */
  private static void invite(AllayLook look, double now, Entity eye) {
    VISITS.keySet().removeIf(who -> rounds.containsKey(who) || !FLYERS.containsKey(who));
    long staying = VISITS.values().stream().filter(came -> now - came < look.visit()).count();
    if (perches.isEmpty() || rounds.size() + staying >= look.company()) return;
    for (String who : WAITING) {
      if (rounds.containsKey(who) || FLYERS.containsKey(who)) continue;
      WAITING.remove(who);
      WAITING.add(who);
      // Out of sight, or else from as far as anyone can be seen.
      Stop.Perch from = null;
      double even = 0;
      double most = -1;
      for (Stop.Perch p : perches) {
        Loop loop = p.loop(who, look);
        Double hidden = hidden(loop, eye);
        double far = from(p.at(), eye.getEyePosition(1)).length();
        if (hidden == null && far <= most) continue;
        from = p;
        even = hidden == null ? 0 : hidden;
        most = far;
        if (hidden != null) break;
      }
      FLYERS.put(who, new Flyer(who, from, from.loop(who, look), even, now));
      VISITS.put(who, now);
      return;
    }
  }

  /** Where someone can go from where they are. */
  private static Collection<Stop> stops(Flyer f, AllayLook look, double now) {
    List<CityForest.Standing> own = rounds.get(f.who);
    Double came = VISITS.get(f.who);
    if (own != null) return List.copyOf(own);
    if (came == null) return List.of();
    if (now - came < look.visit()) return List.copyOf(perches);
    Vec3 at = new Vec3(f.at.x(), f.at.y(), f.at.z());
    return List.of(
        Collections.min(
            HOMES.get(f.who), Comparator.comparingDouble(t -> middle(t).distanceToSqr(at))));
  }

  /** How someone flies around a stop, or null if nobody knows yet. */
  private static Loop loop(String who, Stop at, AllayLook look) {
    return switch (at) {
      case Stop.Perch p -> p.loop(who, look);
      case CityForest.Standing t -> {
        Path path = path(who, t, look);
        yield path == null ? null : path.loop;
      }
    };
  }

  /** A spot on a loop that you can't see, or null if you can see all of it. */
  private static Double hidden(Loop loop, Entity eye) {
    for (int i = 0; i < SPOTS; i++) {
      double even = 2 * Math.PI * i / SPOTS;
      if (isHidden(loop.at(even), eye)) return even;
    }
    return null;
  }

  /** Whether an allay there would be out of the picture or behind something. */
  private static boolean isHidden(Orbit.Place at, Entity eye) {
    if (view == null) return false;
    Vec3 there = new Vec3(at.x(), at.y(), at.z());
    if (!view.isVisible(AABB.ofSize(there, ROOM, ROOM, ROOM))) return true;
    var look =
        new ClipContext(
            eye.getEyePosition(1), there, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, eye);
    return eye.level().clip(look).getType() != HitResult.Type.MISS;
  }

  private static Vec3 middle(CityForest.Standing t) {
    return new Vec3(
        t.tree().x() + 0.5, t.foot() + 1 + t.tree().height() / 2, t.tree().z() + 0.5);
  }

  /** How someone's allay circles one tree, starting somewhere. */
  private record Path(String who, Loop loop, double phase) {}

  private static List<Path> paths(CityForest.Standing at, TreeLook shape, AllayLook look) {
    CityTree tree = at.tree();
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
              look.rise() * tree.height())
          .times(wide, size(look, who))
          .from(tree.x() + 0.5, at.foot() + 1, tree.z() + 0.5);
      Loop loop = new Loop(orbit, look.swoop(orbit.tilt()), own.nextBoolean() ? 1 : -1);
      out.add(new Path(who, loop, phase));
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
      Orbit.Place at, Orbit.Place drift, double born, double lasts, int color, int luck) {}

  /** When someone's allay circled a tree. Until it leaves, nobody knows till when. */
  private record Visit(Stop tree, double from, double till) {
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
    private final Flight<Stop> flight;
    private final List<Left> trail = new ArrayList<>();
    private final SplittableRandom luck;
    private Orbit.Place at;
    private Orbit.Place moved = new Orbit.Place(0, 0, 0);
    private double fast;
    /** How far it is from where its next sparkle goes. */
    private double due;
    private double came;
    /** When you could last see it. */
    private double noticed;
    private Visit visit;
    private Visit before;

    private Flyer(String who, Stop tree, Loop loop, double even, double now) {
      this.who = who;
      flight = new Flight<>(tree, loop, even);
      luck = new SplittableRandom(who.hashCode());
      at = flight.at();
      came = noticed = now;
      visit = before = new Visit(tree, now, Double.MAX_VALUE);
    }

    /** Keeps in mind where it has been, as sparkles it brought stay for a moment. */
    private void visit(double now) {
      boolean open = visit.till == Double.MAX_VALUE;
      if (open && flight.isLooping() && visit.tree.equals(flight.tree())) return;
      visit = visit.until(now);
      if (!flight.isLooping()) return;
      before = visit;
      visit = new Visit(flight.tree(), now, Double.MAX_VALUE);
    }

    /** Whether it was at a tree at some moment not long ago. */
    private boolean was(CityForest.Standing tree, double when) {
      return visit.had(tree, when) || before.had(tree, when);
    }

    /** Goes to a tree at once, with a burst of sparkles at both ends that someone can see. */
    private void jump(
        Stop tree, Loop loop, double even, AllayLook look, double now, boolean seen) {
      if (seen) burst(look, now);
      flight.put(tree, loop, even);
      at = flight.at();
      came = noticed = now;
      visit(now);
      if (seen) burst(look, now);
    }

    private void burst(AllayLook look, double now) {
      for (int i = 0; i < look.burst(); i++)
        leave(look, at, size(look, who), now, look.burstLasts());
    }

    private void leave(AllayLook look, Orbit.Place from, double drift, double now, double lasts) {
      int hue = author(who).hue() + (int) Math.round(look.hues() * side());
      trail.add(
          new Left(
              from, new Orbit.Place(drift * side(), drift * side(), drift * side()), now,
              lasts, ARGB.opaque(AuthorColors.of(hue)), luck.nextInt(Integer.MAX_VALUE)));
    }

    private double side() {
      return 2 * luck.nextDouble() - 1;
    }

    private void fly(AllayLook look, double now, double passed) {
      AllayLook.Trail behind = look.trail(share(who));
      trail.removeIf(l -> now - l.born >= l.lasts);
      boolean leaves = passed < GAP && behind.lasts() > 0;
      int steps = leaves ? Math.max(1, (int) Math.ceil(passed / STEP)) : 1;
      double each = passed / steps;
      for (int i = 1; i <= steps && each > 0; i++) {
        Orbit.Place was = at;
        flight.step(
            each, rules(look), stops(this, look, now), t -> loop(who, t, look));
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

    private Flight.Rules rules(AllayLook look) {
      Flight.Rules flies = look.flies();
      // Over a street they don't circle, they fly along it.
      boolean along = flight.tree() instanceof Stop.Perch p && !p.isGem();
      return along ? new Flight.Rules(flies.speed(), 0, flies.fast(), 0) : flies;
    }

    private Orbit.Place bobbing(AllayLook look, double when) {
      Orbit.Place at = flight.at();
      double up = Math.sin(when * look.bobSpeed() + who.hashCode() % TICKS) * look.bob();
      return new Orbit.Place(at.x(), at.y() + up, at.z());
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
    var nearest = Nearest.of(near, Allays::middle, t -> true, camera.pos, look.trees());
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
      double lit = f.flight.isLooping() ? Hover.of(f.flight.tree()) : 0;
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

  /** Everyone whose trees are near has their allay here. Looking at one of them calls it there. */
  private static void gather(AllayLook look, double now, Vec3 eye) {
    FLYERS.values().removeIf(
        f -> !rounds.containsKey(f.who) && clear(look, f, eye) == 0 && f.trail.isEmpty());
    rounds.forEach(
        (who, trees) -> {
          Flyer f = FLYERS.get(who);
          if (f != null && clear(look, f, eye) > 0) return;
          // The last one is the nearest.
          CityForest.Standing tree = STARTED.contains(who) ? trees.getLast() : first(trees, look);
          Path path = path(who, tree, look);
          if (path == null) return;
          STARTED.add(who);
          if (f == null) FLYERS.put(who, new Flyer(who, tree, path.loop, path.phase, now));
          else f.jump(tree, path.loop, path.phase, look, now, false);
        });
    // Looking past it for a moment doesn't call them back.
    if (called != null && Hover.of(called) == 0) called = null;
    if (!look.comes() || !(FileCard.lookedAt() instanceof CityForest.Standing tree)) return;
    List<Path> paths = paths(tree, look);
    if (tree.equals(called) || paths.isEmpty()) return;
    called = tree;
    for (Path path : paths) {
      Flyer f = FLYERS.get(path.who);
      if (f != null && f.flight.isLooping() && f.flight.tree().equals(tree)) continue;
      // Not behind the tree, where nobody would see it come.
      double even = path.loop.closest(new Orbit.Place(eye.x, eye.y, eye.z));
      if (f == null) FLYERS.put(path.who, new Flyer(path.who, tree, path.loop, even, now));
      else f.jump(tree, path.loop, even, look, now, true);
    }
  }

  /** The closest one in sight of the gem, or else the closest to any road, or to you. */
  private static CityForest.Standing first(List<CityForest.Standing> trees, AllayLook look) {
    CityIcons here = IconRenderer.here();
    if (here == null || here.streets().isEmpty()) return trees.getLast();
    Vec3 gem = new Vec3(here.gem().x(), here.gem().y(), here.gem().z());
    CityForest.Standing by =
        Collections.min(trees, Comparator.comparingDouble(t -> middle(t).distanceToSqr(gem)));
    if (middle(by).distanceTo(gem) < look.seen()) return by;
    return Collections.min(trees, Comparator.comparingDouble(t -> toRoad(t, here)));
  }

  private static double toRoad(CityForest.Standing t, CityIcons city) {
    return city.streets().stream()
        .mapToDouble(s -> s.road().distance(t.tree().x(), t.tree().z()))
        .min()
        .orElseThrow();
  }

  /** How much of someone's allay there is to see. */
  private static double clear(AllayLook look, Flyer f, Vec3 eye) {
    double lit = f.flight.isLooping() ? Hover.of(f.flight.tree()) : 0;
    if (f.flight.tree().equals(FileCard.lookedAt())) return 1;
    Vector3f from = from(f.at, eye);
    return Math.max(lit, look.clear(from.length(), -from.y));
  }

  private static Vector3f from(Orbit.Place at, Vec3 eye) {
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
      Orbit.Place on = path.loop.on(luck.nextDouble(2 * Math.PI));
      double up = path.loop.orbit().rise() * (2 * luck.nextDouble() - 1) + look.drift() * age;
      int near = (int) Math.round(look.hues() * (2 * luck.nextDouble() - 1));
      sparkle(
          out, look, now, path.who, from(new Orbit.Place(on.x(), on.y() + up, on.z()), eye),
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
