package io.codecity.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.codecity.core.client.LoadException.Reason;
import io.codecity.core.facts.Kind;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CodeCityClientTest {
  private static final Duration IDLE = Duration.ofMillis(700);
  private static final String MANIFEST =
      "{\"scanned_at\": \"2026-12-23T00:00:00Z\", \"tree\": {\"name\": \"r\", \"path\": \".\", "
          + "\"type\": \"directory\", \"children\": [{\"name\": \"f.c\", \"path\": \"f.c\", "
          + "\"type\": \"file\", \"extension\": \".c\", \"size\": 1, \"lines\": 1}]}}";
  private static final String COMPLETE =
      event("manifest-complete", "{\"manifest\": " + MANIFEST + "}");

  private interface Reply {
    void send(OutputStream out) throws Exception;
  }

  private final CountDownLatch done = new CountDownLatch(1);
  private final List<ScanProgress> progress = new ArrayList<>();
  private final AtomicReference<HttpExchange> seen = new AtomicReference<>();
  private ExecutorService threads;
  private HttpServer server;
  private volatile Reply reply;
  private volatile int status = 200;
  private volatile String contentType = "text/event-stream; charset=utf-8";
  private long maxBytes = 1_000_000;

  private static String event(String name, String data) {
    return "event: " + name + "\ndata: " + data + "\n\n";
  }

  @BeforeEach
  void start() throws IOException {
    threads = Executors.newCachedThreadPool();
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.setExecutor(threads);
    server.createContext(
        "/",
        exchange -> {
          seen.set(exchange);
          exchange.getResponseHeaders().set("Content-Type", contentType);
          exchange.sendResponseHeaders(status, 0);
          try (OutputStream out = exchange.getResponseBody()) {
            out.flush();
            reply.send(out);
          } catch (Exception e) {
            // The client hung up, which some tests want.
          }
        });
    server.start();
  }

  @AfterEach
  void stop() {
    done.countDown();
    server.stop(0);
    threads.shutdownNow();
  }

  private void replies(String... parts) {
    reply =
        out -> {
          for (String part : parts) {
            out.write(part.getBytes(StandardCharsets.UTF_8));
            out.flush();
          }
        };
  }

  private CodeCityClient client() {
    URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
    return new CodeCityClient(base, Duration.ofSeconds(2), IDLE, maxBytes);
  }

  private CodeCityClient.Scan fetch() throws Exception {
    return client().fetch(RepoAddress.parse("a/b", null), progress::add);
  }

  private LoadException failure(Reason reason) {
    LoadException e =
        assertTimeoutPreemptively(
            Duration.ofSeconds(5), () -> assertThrows(LoadException.class, this::fetch));
    assertEquals(reason, e.reason());
    return e;
  }

  @Test
  void asksForExactlyTheRepo() throws Exception {
    replies(COMPLETE);
    fetch();
    assertEquals(
        "/api/manifest?src=https%3A%2F%2Fgithub.com%2Fa%2Fb",
        seen.get().getRequestURI().toString());
    assertEquals(
        List.of("codecity-minecraft"), seen.get().getRequestHeaders().get("User-Agent"));

    client().fetch(RepoAddress.parse("a/b", "feat/x&y"), progress::add);
    assertEquals(
        "/api/manifest?src=https%3A%2F%2Fgithub.com%2Fa%2Fb&branch=feat%2Fx%26y",
        seen.get().getRequestURI().toString());
  }

  @Test
  void asksForAFilesPicture() throws Exception {
    replies("bytes");
    RepoAddress repo = RepoAddress.parse("a/b", "x");
    byte[] got = client().picture(repo, "art/a b&c.png", Kind.IMAGE).orElseThrow();
    assertEquals("bytes", new String(got, StandardCharsets.UTF_8));
    assertEquals(
        "/api/file?src=https%3A%2F%2Fgithub.com%2Fa%2Fb&branch=x&path=art%2Fa+b%26c.png",
        seen.get().getRequestURI().toString());
    client().picture(repo, "a.zip", Kind.DATA);
    assertEquals("/api/fingerprint", seen.get().getRequestURI().getPath());
    client().picture(repo, "a.woff2", Kind.FONT);
    assertEquals("/api/glyph", seen.get().getRequestURI().getPath());
    client().drawn(repo, "a.svg");
    assertEquals("/api/picture", seen.get().getRequestURI().getPath());
  }

  @Test
  void aPictureMayBeLateOrMissing() throws Exception {
    replies("{}");
    RepoAddress repo = RepoAddress.parse("a/b", null);
    status = 202;
    assertTrue(client().picture(repo, "a.png", Kind.IMAGE).isEmpty());
    status = 503;
    assertTrue(client().drawn(repo, "a.svg").isEmpty());
    status = 404;
    LoadException e =
        assertThrows(LoadException.class, () -> client().picture(repo, "a.png", Kind.IMAGE));
    assertEquals(Reason.NOT_FOUND, e.reason());
    status = 200;
    maxBytes = 1;
    e = assertThrows(LoadException.class, () -> client().picture(repo, "a.png", Kind.IMAGE));
    assertEquals(Reason.TOO_LARGE, e.reason());
  }

  @Test
  void reportsProgressThenReturns() throws Exception {
    replies(
        event("clone-progress", "{\"label\": \"x\", \"stage\": \"receiving\", \"percent\": 42, \"mib\": 7}"),
        event("clone-progress", "{\"label\": \"x\"}"),
        event("scan-progress", "{\"files_scanned\": 310}"),
        COMPLETE);
    CodeCityClient.Scan scan = fetch();
    assertEquals(
        List.of(
            new ScanProgress.Cloning("receiving", 42, 7),
            new ScanProgress.Cloning(null, null, null),
            new ScanProgress.Scanning(310)),
        progress);
    assertTrue(scan.manifest().tree().hasFiles());
    assertEquals("2026-12-23T00:00:00Z", scan.manifest().scannedAt());
    assertEquals(
        "{\"manifest\": " + MANIFEST + "}", new String(scan.rawJson(), StandardCharsets.UTF_8));
  }

  @Test
  void skipsPartialAndUnknownEvents() throws Exception {
    replies(
        ": ping\n\n",
        event("manifest-partial", "{\"manifest\": {\"tree\": 5}}"),
        event("future-event", "not json"),
        "data: no name\n\n",
        event("scan-progress", "not json"),
        COMPLETE);
    assertTrue(fetch().manifest().tree().hasFiles());
  }

  @Test
  void joinsMultiLineData() throws Exception {
    String[] halves = MANIFEST.split("(?<=, )", 2);
    replies(
        "event:manifest-complete\r\ndata:{\"manifest\": " + halves[0] + "\r\nda",
        "ta: " + halves[1] + "}\r",
        "\n\r\n");
    assertTrue(fetch().manifest().tree().hasFiles());
  }

  @Test
  void newFieldsAroundTheScanAreFine() throws Exception {
    replies(event("manifest-complete", "{\"new\": {}, \"manifest\": " + MANIFEST + ", \"b\": 1}"));
    assertTrue(fetch().manifest().tree().hasFiles());
  }

  @Test
  void repoNotFound() {
    replies(event("error", "{\"error\": \"no such repo\", \"code\": \"repo-not-found\"}"));
    failure(Reason.NOT_FOUND);
  }

  @Test
  void otherServerErrors() {
    replies(
        event("error", "{\"error\": \"branch not found: \\u00a7kx\\n" + "y".repeat(500) + "\"}"));
    String message = failure(Reason.REFUSED).getMessage();
    assertTrue(message.startsWith("branch not found: kx"), message);
    assertFalse(message.contains("§") || message.contains("\n"));
    assertTrue(message.length() <= 200);
  }

  @Test
  void droppedMidScan() throws Exception {
    replies(event("scan-progress", "{\"files_scanned\": 1}"), COMPLETE.substring(0, 60));
    assertEquals("Can't reach CodeCity", failure(Reason.UNREACHABLE).getMessage());
    replies(COMPLETE);
    assertTrue(fetch().manifest().tree().hasFiles());
  }

  @Test
  void silentServer() {
    reply = out -> done.await();
    long before = System.nanoTime();
    failure(Reason.UNREACHABLE);
    assertTrue(System.nanoTime() - before < 2 * IDLE.toNanos());
  }

  @Test
  void slowButTalkingServerIsFine() throws Exception {
    reply =
        out -> {
          for (int i = 0; i < 6; i++) {
            out.write(": ping\n\n".getBytes(StandardCharsets.UTF_8));
            out.flush();
            Thread.sleep(IDLE.toMillis() / 3);
          }
          out.write(COMPLETE.getBytes(StandardCharsets.UTF_8));
        };
    assertTrue(fetch().manifest().tree().hasFiles());
  }

  @Test
  void nobodyListening() {
    server.stop(0);
    failure(Reason.UNREACHABLE);
  }

  @Test
  void notACodeCityServer() {
    replies("<html>hello</html>");
    contentType = "text/html";
    failure(Reason.BAD_RESPONSE);
    contentType = "text/event-stream";
    for (int s : new int[] {302, 404, 500}) {
      status = s;
      failure(Reason.BAD_RESPONSE);
    }
  }

  @Test
  void scanThatIsNotACity() {
    replies(event("manifest-complete", "{\"manifest\": {\"tree\": 5}}"));
    failure(Reason.BAD_RESPONSE);
    for (String data : List.of("[]", "{}", "{\"other\": 1}")) {
      replies(event("manifest-complete", data));
      failure(Reason.BAD_RESPONSE);
    }
  }

  @Test
  void refusesEndlessReplies() {
    maxBytes = 5_000;
    reply =
        out -> {
          out.write("event: manifest-complete\ndata: ".getBytes(StandardCharsets.UTF_8));
          while (true) out.write(new byte[1_000]);
        };
    failure(Reason.TOO_LARGE);
  }

  @Test
  void emptyRepo() {
    replies(
        event(
            "manifest-complete",
            "{\"manifest\": {\"tree\": {\"name\": \"r\", \"path\": \".\", "
                + "\"type\": \"directory\", \"children\": []}}}"));
    assertEquals(
        "This repo is empty, so there's no city to build", failure(Reason.EMPTY).getMessage());
  }

  @Test
  void stopsWhenInterrupted() throws Exception {
    CountDownLatch hungUp = new CountDownLatch(1);
    CountDownLatch started = new CountDownLatch(1);
    reply =
        out -> {
          try {
            while (true) {
              out.write(": ping\n\n".getBytes(StandardCharsets.UTF_8));
              out.flush();
              started.countDown();
              Thread.sleep(20);
            }
          } catch (IOException e) {
            hungUp.countDown();
          }
        };
    AtomicReference<Throwable> thrown = new AtomicReference<>();
    Thread caller =
        Thread.ofPlatform()
            .start(
                () -> {
                  try {
                    fetch();
                  } catch (Throwable t) {
                    thrown.set(t);
                  }
                });
    assertTrue(started.await(10, TimeUnit.SECONDS));
    caller.interrupt();
    caller.join(10_000);
    assertEquals(InterruptedException.class, thrown.get().getClass());
    assertTrue(hungUp.await(10, TimeUnit.SECONDS));
  }
}
