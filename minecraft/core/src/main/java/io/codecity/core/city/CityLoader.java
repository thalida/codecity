package io.codecity.core.city;

import io.codecity.core.client.CodeCityClient;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.LoadException.Reason;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.client.ScanProgress;
import io.codecity.core.client.ScanSource;
import io.codecity.core.render.BlockRect;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.PaletteSettings;
import io.codecity.core.settings.SettingsLoader;
import java.lang.System.Logger.Level;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Loads cities on its own threads, a few at a time. Each player loads one at a time, and players
 * asking for the same repo share the work.
 */
public final class CityLoader implements AutoCloseable {
  private static final System.Logger LOG = System.getLogger(CityLoader.class.getName());

  /** The last block Minecraft lets anyone reach. Cities have no other size limit. */
  static final int WORLD_EDGE = 29_999_983;

  /** A finished city, and the server's reply it was built from. */
  public record Loaded(City city, byte[] rawJson) {}

  /** The steps of a load, in order, with the web app's names for them. */
  public enum Stage {
    RESOLVING("Resolving source"),
    CLONING("Cloning"),
    SCANNING("Scanning files"),
    BUILDING("Building city");

    public final String label;

    Stage(String label) {
      this.label = label;
    }
  }

  /**
   * How far a load is.
   *
   * @param detail what is known about this stage, or empty
   * @param percent how much of what the detail names is done, or null while that isn't known
   */
  public record Step(Stage stage, String detail, Integer percent) {
    public Step(Stage stage) {
      this(stage, "", null);
    }

    /** All of it in one line. */
    public String says() {
      return stage.label + "…" + (detail.isEmpty() ? "" : " " + detail);
    }
  }

  /** What each part of a clone is called. The server has git's own words for them. */
  private static final Map<String, String> PARTS =
      Map.of(
          "counting", "Counting",
          "receiving", "Downloading",
          "resolving", "Unpacking",
          "updating", "Writing files");

  private static final class Job {
    final RepoAddress repo;
    final CompletableFuture<Loaded> result = new CompletableFuture<>();
    final List<Consumer<Step>> listeners = new CopyOnWriteArrayList<>();
    final Set<UUID> players = new HashSet<>();
    volatile Step status;

    Job(RepoAddress repo) {
      this.repo = repo;
    }

    /** Never goes back a stage, which would read as the whole load starting over. */
    synchronized void say(Step step) {
      if (status != null && step.stage.compareTo(status.stage) < 0) return;
      status = step;
      for (Consumer<Step> listener : listeners) tell(listener, step);
    }

    // Shares say's lock, so a status is never told twice or missed.
    synchronized void follow(Consumer<Step> listener) {
      listeners.add(listener);
      if (status != null) tell(listener, status);
    }

    static void tell(Consumer<Step> listener, Step step) {
      try {
        listener.accept(step);
      } catch (RuntimeException e) {
        // Progress is only for show; failing to show it mustn't lose the city.
      }
    }
  }

  private final ScanSource source;
  private final int parallel;
  private final Styles styles;
  private final LayoutSettings settings = SettingsLoader.worldLayout();
  private final PaletteSettings palette = SettingsLoader.worldPalette();

  // All guarded by `this`.
  private final Map<String, Job> jobs = new HashMap<>();
  private final Map<UUID, Job> byPlayer = new HashMap<>();
  private final Queue<Job> waiting = new ArrayDeque<>();
  private final Set<Thread> running = new HashSet<>();
  private boolean closed;

  public CityLoader(ScanSource source, int parallel, Styles styles) {
    this.source = source;
    this.parallel = parallel;
    this.styles = styles;
  }

  /**
   * Starts loading, or joins a load of the same repo. The result and the status arrive on another
   * thread; a failure is a {@link LoadException} written for the player.
   */
  public CompletableFuture<Loaded> load(RepoAddress repo, UUID player, Consumer<Step> status) {
    Job job;
    synchronized (this) {
      if (closed) return refused("The server is stopping");
      Job mine = byPlayer.get(player);
      if (mine != null && !mine.repo.key().equals(repo.key())) {
        return refused("You're already loading " + mine.repo.displayName());
      }
      job = jobs.get(repo.key());
      boolean isNew = job == null;
      if (isNew) {
        job = new Job(repo);
        jobs.put(repo.key(), job);
      }
      job.players.add(player);
      byPlayer.put(player, job);
      boolean startNow = isNew && running.size() < parallel;
      if (isNew && !startNow) {
        waiting.add(job);
        job.status = place(waiting.size());
      }
      job.follow(status);
      if (startNow) start(job);
    }
    return job.result.copy();
  }

  private void start(Job job) {
    Thread thread =
        new Thread(null, () -> run(job), "CodeCity loader " + job.repo.displayName(),
            CityFactory.STACK_BYTES);
    thread.setDaemon(true);
    running.add(thread);
    thread.start();
  }

  private void run(Job job) {
    Loaded loaded = null;
    Throwable failure = null;
    try {
      loaded = build(job);
    } catch (LoadException e) {
      failure = e;
    } catch (InterruptedException e) {
      failure = new LoadException(Reason.BUSY, "The server is stopping", e);
    } catch (Throwable t) {
      // Even a stack overflow must free the slot and tell the player.
      failure = new LoadException(Reason.BAD_RESPONSE, "Something went wrong building it", t);
    }
    // Layout can't be interrupted, so it may finish after the world it was for has closed.
    if (!finish(job)) failure = new LoadException(Reason.BUSY, "The server is stopping");
    if (failure == null) job.result.complete(loaded);
    else job.result.completeExceptionally(failure);
  }

  private Loaded build(Job job) throws LoadException, InterruptedException {
    job.say(new Step(Stage.RESOLVING));
    CodeCityClient.Scan scan = source.fetch(job.repo, p -> job.say(describe(p)));
    long scanned = System.nanoTime();
    job.say(new Step(Stage.BUILDING));
    City city =
        CityFactory.build(
            job.repo, scan.manifest(), settings, SettingsLoader.worldPlaza(), palette,
            SettingsLoader.trees(), styles);
    checkFits(city.bounds());
    LOG.log(
        Level.INFO,
        "{0}: city ready in {1} ms after scan",
        job.repo.displayName(),
        (System.nanoTime() - scanned) / 1_000_000);
    return new Loaded(city, scan.rawJson());
  }

  static void checkFits(BlockRect bounds) throws LoadException {
    if (bounds.minX() < -WORLD_EDGE
        || bounds.minZ() < -WORLD_EDGE
        || bounds.maxX() > WORLD_EDGE
        || bounds.maxZ() > WORLD_EDGE) {
      throw new LoadException(Reason.TOO_LARGE, "This city reaches past the edge of a Minecraft world");
    }
  }

  private static Step describe(ScanProgress p) {
    return switch (p) {
      case ScanProgress.Cloning c -> {
        List<String> parts = new ArrayList<>();
        if (c.stage() != null) parts.add(PARTS.getOrDefault(c.stage(), c.stage()));
        if (c.percent() != null) parts.add(c.percent() + "%");
        if (c.megabytes() != null)
          parts.add(String.format(Locale.ROOT, "%s%,d MB", parts.isEmpty() ? "" : "· ", c.megabytes()));
        yield new Step(Stage.CLONING, String.join(" ", parts), c.percent());
      }
      case ScanProgress.Scanning s ->
          new Step(
              Stage.SCANNING,
              s.files() == null ? "" : String.format(Locale.ROOT, "%,d files", s.files()), null);
    };
  }

  private static Step place(int ahead) {
    return new Step(Stage.RESOLVING, ahead + " ahead of you", null);
  }

  /**
   * Frees the job's places first, so its players can load again straight away. False if the loader
   * has closed.
   */
  private synchronized boolean finish(Job job) {
    jobs.remove(job.repo.key());
    job.players.forEach(byPlayer::remove);
    running.remove(Thread.currentThread());
    if (closed) return false;
    Job next = waiting.poll();
    if (next != null) start(next);
    int ahead = 1;
    for (Job still : waiting) still.say(place(ahead++));
    return true;
  }

  private static CompletableFuture<Loaded> refused(String why) {
    return CompletableFuture.failedFuture(new LoadException(Reason.BUSY, why));
  }

  /** Stops every load. Anyone still waiting is told the server is stopping. */
  @Override
  public void close() {
    List<Job> abandoned;
    synchronized (this) {
      if (closed) return;
      closed = true;
      abandoned = new ArrayList<>(waiting);
      waiting.clear();
      running.forEach(Thread::interrupt);
    }
    for (Job job : abandoned) {
      job.result.completeExceptionally(
          new LoadException(Reason.BUSY, "The server is stopping"));
    }
  }
}
