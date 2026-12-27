package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.Picture;
import io.codecity.core.client.CodeCityClient;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.render.BlockGrid;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.PictureSettings;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.PictureWalls.Side;
import io.codecity.mod.PictureWalls.Spot;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/**
 * Hangs picture files on the walls of their buildings, and the pattern of its bytes on any other
 * binary file's. Each player's game gets them from CodeCity itself, for the buildings nearby.
 */
@Environment(EnvType.CLIENT)
public final class PictureRenderer {
  private static final Identifier WHITE = CodeCityMod.id("textures/white.png");
  private static final String PART = "Pictures on buildings";
  private static final int AT_ONCE = 4;
  /** Kept for this many times as many buildings as show one, so walking back is quick. */
  private static final int KEPT = 3;
  /** How long to leave the server alone when it isn't ready, in ticks. */
  private static final int WAIT = 100;

  private static final int TRIES = 20;
  private static final double SHAPED = 1;
  /** How far a picture is in front of its board, in blocks. */
  private static final double IN_FRONT = 0.02;

  /** Buildings shown in more places than cities, whose blocks may change at any time. */
  public record More(String repo, List<CityIcons.Icon> icons) {}

  private static final class Hung {
    final Identifier id;
    PictureFile file;
    int tries;
    int wait;
    boolean asking;
    /** What the places were found for. */
    PictureSettings as;

    double shape;
    int side;
    List<Spot> finding = new ArrayList<>();
    List<Spot> spots = List.of();

    Hung(int number) {
      id = CodeCityMod.id("picture/" + number);
    }
  }

  private static final ExecutorService THREADS =
      Executors.newFixedThreadPool(
          AT_ONCE, Thread.ofPlatform().daemon().name("codecity-pictures-", 0).factory());

  private static final Map<CityIcons.Icon, Hung> hung = new HashMap<>();
  /** Repos the server was asked to get again, since it had put their files away. */
  private static final Set<RepoAddress> scanned = new HashSet<>();

  private static Supplier<More> more = () -> new More("", List.of());
  private static CodeCityClient server;
  private static CityIcons city;
  private static int asked;
  private static int made;

  private PictureRenderer() {}

  static void start() {
    server = CodeCityMod.codeCity();
    ClientTickEvents.END_CLIENT_TICK.register(mc -> Safely.run(PART, () -> tick(mc)));
    LevelRenderEvents.COLLECT_SUBMITS.register(at -> Safely.run(PART, () -> draw(at)));
  }

  /** Shows pictures in more places than cities. */
  public static void alsoShow(Supplier<More> there) {
    more = there;
  }

  /** How many pictures near the player have loaded and hang on a wall. */
  static int shown() {
    return (int) hung.values().stream().filter(h -> h.file != null && !h.spots.isEmpty()).count();
  }

  private static boolean has(CityIcons.Icon i, PictureSettings as) {
    return switch (i.facts().picture()) {
      case NONE -> false;
      case IMAGE -> as.images();
      case BYTES -> as.bytes();
    };
  }

  private static List<Nearest<CityIcons.Icon>> near(
      List<CityIcons.Icon> all, PictureSettings as, Vec3 eye, int most) {
    return Nearest.of(all, PictureRenderer::middle, i -> has(i, as), eye, most);
  }

  private static Vec3 middle(CityIcons.Icon i) {
    BlockRect r = i.base();
    return new Vec3((r.minX() + r.maxX()) / 2.0, i.doorY(), (r.minZ() + r.maxZ()) / 2.0);
  }

  private static void tick(Minecraft mc) {
    CityIcons here = IconRenderer.here();
    if (here != city) forget(mc, Set.of());
    city = here;
    if (mc.level == null) return;
    PictureSettings as = SettingsLoader.pictures();
    More also = more.get();
    Vec3 eye = mc.gameRenderer.mainCamera().position();
    var kept = near(IconRenderer.inCity(), as, eye, KEPT * as.most()).reversed();
    Set<CityIcons.Icon> keep = new HashSet<>(also.icons());
    kept.forEach(n -> keep.add(n.what()));
    if (!keep.containsAll(hung.keySet())) forget(mc, keep);

    boolean looked = false;
    for (var n : kept.subList(0, Math.min(as.most(), kept.size()))) {
      Hung h = hung.computeIfAbsent(n.what(), i -> new Hung(made++));
      load(mc, h, n.what(), here.repo(), here.branch());
      boolean done = as.equals(h.as) && h.shape == shape(h) && h.side == 0;
      if (!done && !looked) looked = look(mc, h, n.what(), as);
    }
    for (CityIcons.Icon i : also.icons()) {
      if (!has(i, as)) continue;
      Hung h = hung.computeIfAbsent(i, x -> new Hung(made++));
      load(mc, h, i, also.repo(), null);
      look(mc, h, i, as);
    }
  }

  private static void forget(Minecraft mc, Set<CityIcons.Icon> keep) {
    hung.entrySet()
        .removeIf(
            e -> {
              if (keep.contains(e.getKey())) return false;
              if (e.getValue().file != null) mc.getTextureManager().release(e.getValue().id);
              e.getValue().tries = TRIES;
              return true;
            });
  }

  private static double shape(Hung h) {
    return h.file == null ? SHAPED : h.file.high();
  }

  /** Reads one side of a building. False if its blocks aren't here yet. */
  private static boolean look(Minecraft mc, Hung h, CityIcons.Icon i, PictureSettings as) {
    if (h.file == null || !PictureWalls.isLoaded(mc.level, i.base())) return false;
    if (!as.equals(h.as) || h.shape != shape(h)) {
      h.as = as;
      h.shape = shape(h);
      h.side = 0;
      h.finding.clear();
    }
    List<Side> sides = PictureWalls.sides(i.base(), i.doorY());
    Side side = sides.get(h.side);
    int tall = (int) Math.ceil(i.y() - i.doorY());
    int bottom = (int) Math.round(as.bottom() * BlockGrid.BLOCKS_PER_FLOOR);
    if (tall > 0)
      PictureWalls.spot(
              side, PictureWalls.depths(mc.level, side, tall), side.wide() * (1 - 2 * as.margin()),
              h.shape, bottom, as.uneven())
          .ifPresent(h.finding::add);
    h.side = (h.side + 1) % sides.size();
    if (h.side == 0) {
      h.spots = List.copyOf(h.finding);
      h.finding.clear();
    }
    return true;
  }

  private static void load(
      Minecraft mc, Hung h, CityIcons.Icon i, String repo, String branch) {
    if (h.file != null || h.asking || h.tries >= TRIES || asked >= AT_ONCE) return;
    if (h.wait-- > 0) return;
    h.asking = true;
    h.tries++;
    asked++;
    CompletableFuture.supplyAsync(() -> get(repo, branch, i), THREADS)
        .whenCompleteAsync(
            (got, failed) -> {
              asked--;
              h.asking = false;
              h.wait = WAIT;
              if (failed != null) {
                h.tries = TRIES;
                CodeCityMod.LOG.warn("No picture for {}: {}", i.path(), failed.getMessage());
              } else if (got.isPresent() && hung.get(i) == h) {
                h.file = got.get();
                mc.getTextureManager().registerProvider(h.id, h.file.texture());
              }
            },
            mc);
  }

  /** Nothing if the server is still getting it. */
  private static Optional<PictureFile> get(String repo, String branch, CityIcons.Icon i) {
    try {
      // What a server sends is only ever asked for as a repo on the web.
      RepoAddress from = RepoAddress.parse(repo, branch);
      Picture kind = i.facts().picture();
      if (kind == Picture.IMAGE) {
        Optional<byte[]> file = file(from, i.path(), kind);
        if (file.isEmpty()) return Optional.empty();
        try {
          return Optional.of(PictureFile.read(file.get()));
        } catch (IOException e) {
          CodeCityMod.LOG.info("Showing the bytes of {}: {}", i.path(), e.getMessage());
        }
      }
      Optional<byte[]> bytes = file(from, i.path(), Picture.BYTES);
      return bytes.isEmpty()
          ? Optional.empty()
          : Optional.of(PictureFile.read(bytes.get()).asPattern());
    } catch (LoadException | IOException e) {
      throw new IllegalStateException(e.getMessage(), e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return Optional.empty();
    }
  }

  private static Optional<byte[]> file(RepoAddress repo, String path, Picture kind)
      throws LoadException, InterruptedException {
    try {
      return server.picture(repo, path, kind);
    } catch (LoadException e) {
      if (e.reason() != LoadException.Reason.NOT_FOUND) throw e;
      synchronized (scanned) {
        if (scanned.add(repo)) server.fetch(repo, p -> {});
      }
      return server.picture(repo, path, kind);
    }
  }

  private static void draw(LevelSubmitContext frame) {
    if (hung.isEmpty()) return;
    PictureSettings as = SettingsLoader.pictures();
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    for (var n : near(IconRenderer.inCity(), as, eye, as.most()))
      hang(frame, n.what(), n.clear(), as, eye);
    for (CityIcons.Icon i : more.get().icons()) if (has(i, as)) hang(frame, i, 1, as, eye);
  }

  private static void hang(
      LevelSubmitContext frame, CityIcons.Icon i, double clear, PictureSettings as, Vec3 eye) {
    Hung h = hung.get(i);
    if (h == null || h.file == null || h.spots.isEmpty()) return;
    boolean image = !h.file.pattern();
    int alpha = (int) Math.round(255 * clear);
    int board = image ? as.board() : BuildingColors.ofIcon(i.color());
    int tint = image ? 0xFFFFFFFF : ARGB.opaque(as.pattern());
    int lit = ARGB.scaleRGB(tint, (float) (image ? as.imageLight() : as.patternLight()));
    double thick = as.frame() / 2;
    var out = frame.submitNodeCollector();
    out.submitCustomGeometry(
        frame.poseStack(), RenderTypes.text(WHITE),
        (pose, to) -> {
          int color = ARGB.color(alpha, board);
          for (Spot s : h.spots) board(to, pose, s, as.frame(), thick, color, eye);
        });
    out.order(1)
        .submitCustomGeometry(
            frame.poseStack(), RenderTypes.text(h.id),
            (pose, to) -> {
              for (Spot s : h.spots) {
                var p = s.place();
                face(
                    to, pose, s.side(), p.left(), p.bottom(), p.left() + p.wide(),
                    p.bottom() + p.high(), p.depth() - thick - IN_FRONT,
                    ARGB.color(alpha, lit), eye);
              }
            });
  }

  /** A slab with its back against the wall. */
  private static void board(
      VertexConsumer to, PoseStack.Pose pose, Spot s, double frame, double thick, int color,
      Vec3 eye) {
    var p = s.place();
    Side at = s.side();
    double l = p.left() - frame;
    double r = p.left() + p.wide() + frame;
    double b = p.bottom() - frame;
    double t = p.bottom() + p.high() + frame;
    double back = p.depth();
    double front = back - thick;
    face(to, pose, at, l, b, r, t, front, color, eye);
    if (thick == 0) return;
    int shade = ARGB.scaleRGB(color, 0.7f);
    quad(
        to, pose, shade, eye, at.at(l, t, back), at.at(l, b, back),
        at.at(l, b, front), at.at(l, t, front));
    quad(
        to, pose, shade, eye, at.at(r, t, front), at.at(r, b, front),
        at.at(r, b, back), at.at(r, t, back));
    quad(
        to, pose, shade, eye, at.at(l, t, back), at.at(l, t, front),
        at.at(r, t, front), at.at(r, t, back));
    quad(
        to, pose, shade, eye, at.at(l, b, front), at.at(l, b, back),
        at.at(r, b, back), at.at(r, b, front));
  }

  private static void face(
      VertexConsumer to, PoseStack.Pose pose, Side at, double l, double b, double r, double t,
      double depth, int color, Vec3 eye) {
    quad(
        to, pose, color, eye, at.at(l, t, depth), at.at(l, b, depth),
        at.at(r, b, depth), at.at(r, t, depth));
  }

  /** From its upper left corner, down and around. */
  private static void quad(
      VertexConsumer to, PoseStack.Pose pose, int color, Vec3 eye, Vec3... corners) {
    float[] u = {0, 0, 1, 1};
    float[] v = {0, 1, 1, 0};
    for (int i = 0; i < corners.length; i++) {
      Vec3 at = corners[i].subtract(eye);
      to.addVertex(pose, (float) at.x, (float) at.y, (float) at.z)
          .setColor(color)
          .setUv(u[i], v[i])
          .setLight(LightCoordsUtil.FULL_BRIGHT);
    }
  }
}
