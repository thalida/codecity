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
 * Loads cities on its own threads, a few at a time. Each player loads one at a time, the last they
 * asked for, and players asking for the same repo share the work.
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
   * @param done how much of this part of it is done, from 0 to 1, or less than 0 if nobody knows
   */
  public record Step(Stage stage, String detail, double done) {
    public Step(Stage stage) {
      this(stage, "");
    }

    Step(Stage stage, String detail) {
      this(stage, detail, -1);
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

  /** Someone who waits for a job. */
  private record Waiter(UUID player, Consumer<Step> status, CompletableFuture<Loaded> result) {}

  private static final class Job {
    final RepoAddress repo;
    final List<Waiter> waiters = new CopyOnWriteArrayList<>();
    Thread thread;
    volatile Step status;

    Job(RepoAddress repo) {
      this.repo = repo;
    }

    /** Never goes back a stage, which would read as the whole load starting over. */
    synchronized void say(Step step) {
      if (status != null && step.stage.compareTo(status.stage) < 0) return;
      status = step;
      for (Waiter w : waiters) tell(w.status, step);
    }

    // These share say's lock, so a status is never told twice, missed, or told to someone who left.
    synchronized void join(Waiter waiter) {
      waiters.add(waiter);
      if (status != null) tell(waiter.status, status);
    }

    synchronized List<Waiter> leave(UUID player) {
      List<Waiter> left = waiters.stream().filter(w -> w.player.equals(player)).toList();
      waiters.removeAll(left);
      return left;
    }

    void fail(LoadException why) {
      for (Waiter w : waiters) w.result.completeExceptionally(why);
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
   * Starts loading, or joins a load of the same repo, and leaves any other the player waited for.
   * The result and the status arrive on another thread; a failure is a {@link LoadException}
   * written for the player.
   */
  public CompletableFuture<Loaded> load(RepoAddress repo, UUID player, Consumer<Step> status) {
    CompletableFuture<Loaded> result = new CompletableFuture<>();
    List<Waiter> left = List.of();
    synchronized (this) {
      if (closed) return CompletableFuture.failedFuture(stopping());
      Job mine = byPlayer.get(player);
      if (mine != null && !mine.repo.key().equals(repo.key())) left = drop(player);
      Job job = jobs.get(repo.key());
      boolean isNew = job == null;
      if (isNew) {
        job = new Job(repo);
        jobs.put(repo.key(), job);
      }
      byPlayer.put(player, job);
      boolean startNow = isNew && running.size() < parallel;
      if (isNew && !startNow) {
        waiting.add(job);
        job.status = place(waiting.size());
      }
      job.join(new Waiter(player, status, result));
      if (startNow) start(job);
    }
    left.forEach(w -> w.result.cancel(false));
    return result;
  }

  /** The player no longer waits for anything. A load that nobody else waits for stops. */
  public void leave(UUID player) {
    List<Waiter> left;
    synchronized (this) {
      left = drop(player);
    }
    left.forEach(w -> w.result.cancel(false));
  }

  private synchronized List<Waiter> drop(UUID player) {
    Job job = byPlayer.remove(player);
    if (job == null) return List.of();
    List<Waiter> left = job.leave(player);
    if (job.waiters.isEmpty()) {
      jobs.remove(job.repo.key());
      if (waiting.remove(job)) tellPlaces();
      else job.thread.interrupt();
    }
    return left;
  }

  private void start(Job job) {
    Thread thread =
        new Thread(null, () -> run(job), "CodeCity loader " + job.repo.displayName(),
            CityFactory.STACK_BYTES);
    thread.setDaemon(true);
    job.thread = thread;
    running.add(thread);
    thread.start();
  }

  private void run(Job job) {
    Loaded loaded = null;
    LoadException failure = null;
    try {
      loaded = build(job);
    } catch (LoadException e) {
      failure = e;
    } catch (InterruptedException e) {
      failure = stopping();
    } catch (Throwable t) {
      // Even a stack overflow must free the slot and tell the player.
      failure = new LoadException(Reason.BAD_RESPONSE, "Something went wrong building it", t);
    }
    // Layout can't be interrupted, so it may finish after the world it was for has closed.
    if (!finish(job)) failure = stopping();
    if (failure != null) job.fail(failure);
    else for (Waiter w : job.waiters) w.result.complete(loaded);
  }

  private Loaded build(Job job) throws LoadException, InterruptedException {
    job.say(new Step(Stage.RESOLVING));
    CodeCityClient.Scan scan = source.fetch(job.repo, p -> job.say(describe(p)));
    if (Thread.interrupted()) throw new InterruptedException();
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
        yield new Step(
            Stage.CLONING, String.join(" ", parts),
            c.percent() == null ? -1 : c.percent() / 100.0);
      }
      case ScanProgress.Scanning s ->
          new Step(
              Stage.SCANNING,
              s.files() == null ? "" : String.format(Locale.ROOT, "%,d files", s.files()));
    };
  }

  private static Step place(int ahead) {
    return new Step(Stage.RESOLVING, ahead + " ahead of you");
  }

  /**
   * Frees the job's places first, so its players can load again straight away. False if the loader
   * has closed.
   */
  private synchronized boolean finish(Job job) {
    // Nobody waits for a stopped load, and the same repo may be loading again by now.
    jobs.remove(job.repo.key(), job);
    job.waiters.forEach(w -> byPlayer.remove(w.player, job));
    running.remove(Thread.currentThread());
    if (closed) return false;
    Job next = waiting.poll();
    if (next != null) start(next);
    tellPlaces();
    return true;
  }

  private void tellPlaces() {
    int ahead = 1;
    for (Job still : waiting) still.say(place(ahead++));
  }

  private static LoadException stopping() {
    return new LoadException(Reason.BUSY, "The server is stopping");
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
    for (Job job : abandoned) job.fail(stopping());
  }
}
