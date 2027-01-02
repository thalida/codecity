package io.codecity.mod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.WearWords;
import io.codecity.core.client.CodeCityClient;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.facts.Kind;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.PictureSettings;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.Hung;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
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
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Paints picture files on the frames of their buildings, and the pattern of its bytes on any other
 * binary file's. Each player's game gets them from CodeCity itself, for the buildings nearby.
 */
@Environment(EnvType.CLIENT)
public final class PictureRenderer {
  private static final String PART = "Pictures on buildings";
  private static final int AT_ONCE = 4;
  /** What the player sees. */
  private static Frustum view;
  /** How long to leave the server alone when it isn't ready, in ticks. */
  private static final int WAIT = 100;

  private static final int TRIES = 20;
  /** How far a picture is in front of its blocks, in blocks. */
  private static final double IN_FRONT = 0.01;

  /** Buildings shown in more places than cities, whose blocks may change at any time. */
  public record More(String repo, List<CityIcons.Icon> icons) {}

  /**
   * A place for a picture as the blocks there are now.
   *
   * @param light for each of its blocks, along each row from the lowest up, or none for a hole
   */
  private record Spot(Hung place, int[] light) {
    static final int HOLE = -1;

    static Spot of(Level level, Hung place) {
      int[] light = new int[place.wide() * place.high()];
      for (int i = 0; i < light.length; i++) {
        BlockPos at = place.block(i % place.wide(), i / place.wide());
        BlockState behind = level.getBlockState(at);
        // A lit screen shines through its picture. Anything else needs a lamp nearby.
        light[i] =
            behind.isAir()
                ? HOLE
                : LightCoordsUtil.lightCoordsWithEmission(
                    LightCoordsUtil.getLightCoords(level, at.relative(place.out())),
                    behind.getLightEmission());
      }
      return new Spot(place, light);
    }
  }

  /** What a picture was painted for: its size in blocks, and the settings then. */
  private record Painted(int wide, int high, PictureSettings as) {}

  private static final class Shown {
    final Identifier id;
    PictureFile file;
    Painted painted;
    int tries;
    int wait;
    boolean asking;
    /** When its blocks were last looked at. */
    long looked = Long.MIN_VALUE;

    List<Spot> spots = List.of();

    Shown(int number) {
      id = CodeCityMod.id("picture/" + number);
    }
  }

  private static final ExecutorService THREADS =
      Executors.newFixedThreadPool(
          AT_ONCE, Thread.ofPlatform().daemon().name("codecity-pictures-", 0).factory());

  private static final Map<CityIcons.Icon, Shown> hung = new HashMap<>();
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
    return (int)
        hung.values().stream().filter(h -> h.painted != null && !h.spots.isEmpty()).count();
  }

  /** Where a file's picture hangs, once it has been painted. */
  static List<Hung> of(CityIcons.Icon i) {
    Shown h = hung.get(i);
    return h == null || h.painted == null ? List.of() : h.spots.stream().map(Spot::place).toList();
  }

  private static boolean has(CityIcons.Icon i, PictureSettings as) {
    return as.shows(i.facts().kind());
  }

  private static List<Nearest<CityIcons.Icon>> near(
      List<CityIcons.Icon> all, PictureSettings as, Vec3 eye, Frustum view) {
    return Nearest.of(
        all.stream().filter(i -> has(i, as)).toList(), PictureRenderer::space, eye, view);
  }

  private static AABB space(CityIcons.Icon i) {
    BlockRect r = i.base();
    return new AABB(r.minX(), i.doorY(), r.minZ(), r.maxX(), i.y(), r.maxZ());
  }

  private static void tick(Minecraft mc) {
    CityIcons here = IconRenderer.here();
    if (here != city) forget(mc, Set.of());
    city = here;
    if (mc.level == null) return;
    PictureSettings as = SettingsLoader.pictures();
    More also = more.get();
    Vec3 eye = mc.gameRenderer.mainCamera().position();
    List<CityIcons.Icon> now = new ArrayList<>();
    near(IconRenderer.inCity(), as, eye, view).forEach(n -> now.add(n.what()));
    // Those all around stay painted too, so turning around shows them at once.
    Set<CityIcons.Icon> keep = new HashSet<>(also.icons());
    keep.addAll(now);
    near(IconRenderer.inCity(), as, eye, null).forEach(n -> keep.add(n.what()));
    if (!keep.containsAll(hung.keySet())) forget(mc, keep);

    for (CityIcons.Icon i : now) show(mc, i, here.repo(), here.branch(), as);
    for (CityIcons.Icon i : also.icons()) {
      if (!has(i, as)) continue;
      now.add(i);
      show(mc, i, also.repo(), null, as);
    }
    // One building each time, and the same ones again later, since light and blocks come late.
    now.stream()
        .min(Comparator.comparingLong(i -> hung.get(i).looked))
        .ifPresent(i -> look(mc, hung.get(i), i));
  }

  private static void show(
      Minecraft mc, CityIcons.Icon i, String repo, String branch, PictureSettings as) {
    Shown h = hung.computeIfAbsent(i, x -> new Shown(made++));
    if (h.spots.isEmpty()) return;
    load(mc, h, i, repo, branch);
    paint(mc, h, i, as);
  }

  private static void forget(Minecraft mc, Set<CityIcons.Icon> keep) {
    hung.entrySet()
        .removeIf(
            e -> {
              if (keep.contains(e.getKey())) return false;
              if (e.getValue().painted != null) mc.getTextureManager().release(e.getValue().id);
              e.getValue().tries = TRIES;
              return true;
            });
  }

  private static void look(Minecraft mc, Shown h, CityIcons.Icon i) {
    h.looked = mc.level.getGameTime();
    h.spots =
        CityPictures.of(mc.level, i.base(), i.facts().path()).stream()
            .map(p -> Spot.of(mc.level, p))
            .toList();
  }

  /** Paints it for its largest place, again if that or a setting changes. */
  private static void paint(Minecraft mc, Shown h, CityIcons.Icon i, PictureSettings as) {
    if (h.file == null) return;
    Hung most =
        h.spots.stream()
            .map(Spot::place)
            .max(Comparator.comparingInt(p -> p.wide() * p.high()))
            .orElseThrow();
    Painted now = new Painted(most.wide(), most.high(), as);
    if (now.equals(h.painted)) return;
    boolean marks = h.file.marks();
    if (h.painted != null) mc.getTextureManager().release(h.id);
    h.painted = now;
    mc.getTextureManager()
        .registerProvider(
            h.id,
            h.file.texture(
                most.wide(), most.high(), as.pixels(),
                marks ? BuildingColors.ofIcon(i.facts().color()) : as.board(), as.pattern()));
  }

  private static void load(
      Minecraft mc, Shown h, CityIcons.Icon i, String repo, String branch) {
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
                CodeCityMod.LOG.warn(
                    "No picture for {}: {}", i.facts().path(), failed.getMessage());
              } else got.ifPresent(file -> h.file = file);
            },
            mc);
  }

  /** Nothing if the server is still getting it. */
  private static Optional<PictureFile> get(String repo, String branch, CityIcons.Icon i) {
    try {
      // What a server sends is only ever asked for as a repo on the web.
      RepoAddress from = RepoAddress.parse(repo, branch);
      Kind kind = i.facts().kind();
      if (kind == Kind.IMAGE || kind == Kind.FONT) {
        try {
          Optional<byte[]> file = file(from, i.facts().path(), kind);
          if (file.isEmpty()) return Optional.empty();
          if (kind == Kind.FONT) return Optional.of(PictureFile.read(file.get()).asLetter());
          if (PictureFile.isKnown(file.get())) return Optional.of(PictureFile.read(file.get()));
          Optional<byte[]> drawn = server.drawn(from, i.facts().path());
          return drawn.isEmpty()
              ? Optional.empty() : Optional.of(PictureFile.read(drawn.get()));
        } catch (LoadException | IOException e) {
          CodeCityMod.LOG.info("Showing the bytes of {}: {}", i.facts().path(), e.getMessage());
        }
      }
      Optional<byte[]> bytes = file(from, i.facts().path(), Kind.DATA);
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

  private static Optional<byte[]> file(RepoAddress repo, String path, Kind kind)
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
    view = new Frustum(frame.levelState().cameraRenderState.cullFrustum);
    if (hung.isEmpty()) return;
    PictureSettings as = SettingsLoader.pictures();
    Vec3 eye = frame.levelState().cameraRenderState.pos;
    for (var n : near(IconRenderer.inCity(), as, eye, view))
      hang(frame, n.what(), n.clear(), as, eye);
    for (CityIcons.Icon i : more.get().icons()) if (has(i, as)) hang(frame, i, 1, as, eye);
  }

  private static void hang(
      LevelSubmitContext frame, CityIcons.Icon i, double clear, PictureSettings as, Vec3 eye) {
    Shown h = hung.get(i);
    if (h == null || h.painted == null) return;
    float bright = (float) (h.file.marks() ? as.patternLight() : as.imageLight());
    int least = LightCoordsUtil.pack(Math.round(LightEngine.MAX_LEVEL * bright), 0);
    int color =
        ARGB.color(
            (int) Math.round(255 * clear),
            ARGB.scaleRGB(0xFFFFFF, (float) WearWords.left(i.facts().work().wear())));
    frame
        .submitNodeCollector()
        .submitCustomGeometry(
            frame.poseStack(), RenderTypes.text(h.id),
            (pose, to) -> {
              for (Spot s : h.spots) paint(to, pose, s, color, least, eye);
            });
  }

  /** Each block of it on its own, as bright as its place. */
  private static void paint(
      VertexConsumer to, PoseStack.Pose pose, Spot s, int color, int least, Vec3 eye) {
    Hung p = s.place;
    Vec3 out = p.out().getUnitVec3();
    Vec3 right = p.out().getCounterClockWise().getUnitVec3();
    Vec3 corner =
        Vec3.atCenterOf(p.at())
            .subtract(eye)
            .add(out.scale(0.5 + IN_FRONT))
            .subtract(right.scale(0.5));
    float wide = p.wide();
    float high = p.high();
    for (int i = 0; i < s.light.length; i++) {
      if (s.light[i] == Spot.HOLE) continue;
      int along = i % p.wide();
      int up = i / p.wide();
      // From its upper left corner, down and around.
      for (int[] c : new int[][] {{0, 1}, {0, 0}, {1, 0}, {1, 1}}) {
        // A bit over its edges, or the blocks under it show there from the side.
        double x = over(along + c[0], p.wide());
        double y = over(up + c[1], p.high());
        Vec3 at = corner.add(right.scale(x)).add(0, y - 0.5, 0);
        to.addVertex(pose, (float) at.x, (float) at.y, (float) at.z)
            .setColor(color)
            .setUv((along + c[0]) / wide, 1 - (up + c[1]) / high)
            .setLight(LightCoordsUtil.max(s.light[i], least));
      }
    }
  }

  private static double over(int at, int size) {
    return at == 0 ? -2 * IN_FRONT : at == size ? size + 2 * IN_FRONT : at;
  }
}
