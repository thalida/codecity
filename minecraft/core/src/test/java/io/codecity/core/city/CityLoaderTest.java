package io.codecity.core.city;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.client.CodeCityClient;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.LoadException.Reason;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.client.ScanProgress;
import io.codecity.core.render.BlockRect;
import io.codecity.core.scan.DirNode;
import io.codecity.core.scan.FileNode;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.RangeStat;
import io.codecity.core.scan.TreeNode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(20)
class CityLoaderTest {
  private final UUID ada = new UUID(0, 1);
  private final UUID bo = new UUID(0, 2);
  private final UUID cy = new UUID(0, 3);
  private final UUID di = new UUID(0, 4);
  private final AtomicInteger fetches = new AtomicInteger();
  private final CountDownLatch release = new CountDownLatch(1);
  private final CountDownLatch bothBusy = new CountDownLatch(2);
  private CityLoader loader;

  private static RepoAddress repo(String name) {
    return assertDoesNotThrow(() -> RepoAddress.parse("a/" + name, null));
  }

  private static CodeCityClient.Scan scan(int files) {
    List<TreeNode> list = new ArrayList<>();
    for (int i = 0; i < files; i++) {
      list.add(
          new FileNode("f" + i, "f" + i, ".c", 9L, 9, false, null, null, null, null, List.of(), null, null, null));
    }
    DirNode root = new DirNode("r", ".", list, files, files);
    RangeStat one = new RangeStat(9, 9);
    return new CodeCityClient.Scan(new Manifest(root, one, one, null, List.of(), List.of()), new byte[] {1});
  }

  private CompletableFuture<CityLoader.Loaded> load(String name, UUID player) {
    return loader.load(repo(name), player, s -> {});
  }

  private static LoadException failure(CompletableFuture<?> f) {
    CompletionException e = assertThrows(CompletionException.class, f::join);
    return assertInstanceOf(LoadException.class, e.getCause());
  }

  /** Two loads at once, each held until {@code release}. */
  private void slowLoader() {
    loader =
        new CityLoader(
            (r, progress) -> {
              fetches.incrementAndGet();
              bothBusy.countDown();
              release.await();
              return scan(3);
            },
            2,
            Styles.NONE);
  }

  @AfterEach
  void close() {
    release.countDown();
    if (loader != null) loader.close();
  }

  @Test
  void statusWording() {
    loader =
        new CityLoader(
            (r, progress) -> {
              progress.accept(new ScanProgress.Cloning(null, null, null));
              progress.accept(new ScanProgress.Cloning("receiving", 42, 1310));
              progress.accept(new ScanProgress.Scanning(null));
              progress.accept(new ScanProgress.Scanning(1310));
              progress.accept(new ScanProgress.Cloning("updating", 1, null));
              return scan(3);
            },
            2,
            Styles.NONE);
    List<CityLoader.Step> seen = new CopyOnWriteArrayList<>();
    City c = loader.load(repo("x"), ada, seen::add).join().city();
    assertEquals(
        List.of(
            "Resolving source…", "Cloning…", "Cloning… Downloading 42% · 1,310 MB",
            "Scanning files…", "Scanning files… 1,310 files", "Building city…"),
        seen.stream().map(CityLoader.Step::says).toList());
    assertEquals(3, c.buildings().size());
  }

  @Test
  void hugeReposAreFine() {
    // All in one folder, which makes the longest street.
    loader = new CityLoader((r, p) -> scan(40_000), 2, Styles.NONE);
    assertEquals(40_000, load("huge", ada).join().city().buildings().size());
  }

  @Test
  void onlyTheEdgeOfTheWorldStopsIt() throws Exception {
    CityLoader.checkFits(new BlockRect(-56, -29_999_983, 29_999_983, 24));
    for (BlockRect wide :
        List.of(new BlockRect(-56, -24, 29_999_984, 24), new BlockRect(-56, -29_999_984, 0, 24))) {
      LoadException e = assertThrows(LoadException.class, () -> CityLoader.checkFits(wide));
      assertEquals(Reason.TOO_LARGE, e.reason());
    }
  }

  /** One load at a time, where every repo but the last one never finishes by itself. */
  private void onlyFinishes(String last) {
    loader =
        new CityLoader(
            (r, progress) -> {
              fetches.incrementAndGet();
              progress.accept(new ScanProgress.Scanning(fetches.get()));
              if (!r.displayName().equals("a/" + last)) release.await();
              return scan(3);
            },
            1,
            Styles.NONE);
  }

  private void awaitFetches(int count) {
    assertTimeoutPreemptively(
        Duration.ofSeconds(5),
        () -> {
          while (fetches.get() < count) Thread.sleep(5);
        });
  }

  @Test
  void pickingAnotherRepoStopsTheFirst() {
    onlyFinishes("z");
    List<CityLoader.Step> ofFirst = new CopyOnWriteArrayList<>();
    CompletableFuture<?> first = loader.load(repo("x"), ada, ofFirst::add);
    awaitFetches(1);
    CompletableFuture<?> second = load("y", ada);
    int heard = ofFirst.size();
    awaitFetches(2);
    CompletableFuture<CityLoader.Loaded> third = load("z", ada);
    // There is only one slot, so this ends only if the others gave theirs up.
    assertEquals("a/z", third.orTimeout(5, TimeUnit.SECONDS).join().city().name());
    assertTrue(first.isCancelled());
    assertTrue(second.isCancelled());
    assertEquals(heard, ofFirst.size());
  }

  @Test
  void pickingAnotherRepoKeepsTheFirstForOthers() throws Exception {
    slowLoader();
    CompletableFuture<?> left = load("x", ada);
    CompletableFuture<CityLoader.Loaded> stays = load("x", bo);
    CompletableFuture<CityLoader.Loaded> other = load("y", ada);
    assertTrue(left.isCancelled());
    assertTrue(bothBusy.await(5, TimeUnit.SECONDS));
    release.countDown();
    assertEquals("a/x", stays.join().city().name());
    assertEquals("a/y", other.join().city().name());
    assertEquals(2, fetches.get());
  }

  @Test
  void aRepoLeftAndPickedAgainLoads() {
    slowLoader();
    load("x", ada);
    load("y", ada);
    CompletableFuture<CityLoader.Loaded> again = load("x", ada);
    release.countDown();
    assertEquals("a/x", again.orTimeout(5, TimeUnit.SECONDS).join().city().name());
  }

  @Test
  void whoLeavesTheLineMakesRoomInIt() throws Exception {
    slowLoader();
    load("x", ada);
    load("y", bo);
    assertTrue(bothBusy.await(5, TimeUnit.SECONDS));
    List<String> behind = new CopyOnWriteArrayList<>();
    load("z", cy);
    loader.load(repo("w"), di, s -> behind.add(s.says()));
    loader.leave(cy);
    assertEquals("Resolving source… 1 ahead of you", behind.getLast());
  }

  @Test
  void sameRepoSharesOneFetch() {
    slowLoader();
    CompletableFuture<CityLoader.Loaded> a = load("x", ada);
    CompletableFuture<CityLoader.Loaded> b = load("x", bo);
    assertNotSame(a, b);
    a.cancel(true);
    release.countDown();
    assertEquals(3, b.join().city().buildings().size());
    assertEquals(1, fetches.get());
    assertFalse(b.isCancelled());
  }

  @Test
  void othersWaitInLine() throws Exception {
    slowLoader();
    load("x", ada);
    load("y", bo);
    assertTrue(bothBusy.await(5, TimeUnit.SECONDS));
    List<String> third = new CopyOnWriteArrayList<>();
    List<String> fourth = new CopyOnWriteArrayList<>();
    CompletableFuture<?> c = loader.load(repo("z"), cy, s -> third.add(s.says()));
    CompletableFuture<?> d = loader.load(repo("w"), di, s -> fourth.add(s.says()));
    assertEquals(List.of("Resolving source… 1 ahead of you"), third);
    assertEquals(List.of("Resolving source… 2 ahead of you"), fourth);
    assertEquals(2, fetches.get());
    release.countDown();
    c.join();
    d.join();
    assertEquals("Building city…", fourth.getLast());
  }

  @Test
  void failureFreesTheSlot() {
    AtomicInteger calls = new AtomicInteger();
    loader =
        new CityLoader(
            (r, p) -> {
              return switch (calls.incrementAndGet()) {
                case 1 -> throw new LoadException(Reason.UNREACHABLE, "Can't reach CodeCity");
                case 2 -> throw new IllegalStateException("a bug");
                case 3 -> throw new StackOverflowError();
                default -> scan(1);
              };
            },
            1,
            Styles.NONE);
    assertEquals(Reason.UNREACHABLE, failure(load("x", ada)).reason());
    assertEquals(Reason.BAD_RESPONSE, failure(load("x", ada)).reason());
    assertEquals(Reason.BAD_RESPONSE, failure(load("x", ada)).reason());
    load("x", ada).join();
  }

  @Test
  void canLoadAgainAsSoonAsItFinishes() {
    loader = new CityLoader((r, p) -> scan(1), 1, Styles.NONE);
    CityLoader.Loaded second =
        load("x", ada).thenCompose(done -> load("y", ada)).join();
    assertEquals("a/y", second.city().name());
  }

  @Test
  void aBrokenStatusDisplayDoesNotStopTheLoad() {
    loader = new CityLoader((r, p) -> scan(1), 1, Styles.NONE);
    loader
        .load(
            repo("x"),
            ada,
            s -> {
              throw new IllegalStateException();
            })
        .join();
  }

  @Test
  void closingEndsEveryLoad() throws Exception {
    slowLoader();
    CompletableFuture<?> running = load("x", ada);
    load("y", bo);
    CompletableFuture<?> waiting = load("z", cy);
    assertTrue(bothBusy.await(5, TimeUnit.SECONDS));
    loader.close();
    failure(running);
    failure(waiting);
    failure(load("w", di));
    assertSame(Reason.BUSY, failure(load("w", di)).reason());
  }

  @Test
  void aLoadThatOutlivesTheServerIsDropped() throws Exception {
    CountDownLatch busy = new CountDownLatch(1);
    loader =
        new CityLoader(
            (r, p) -> {
              busy.countDown();
              // As layout does: carries on whatever it's told.
              while (release.getCount() > 0) Thread.onSpinWait();
              return scan(1);
            },
            1,
            Styles.NONE);
    CompletableFuture<?> late = load("x", ada);
    assertTrue(busy.await(5, TimeUnit.SECONDS));
    loader.close();
    release.countDown();
    assertSame(Reason.BUSY, failure(late).reason());
  }
}
