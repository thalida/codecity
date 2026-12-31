package io.codecity.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RepoSearchTest {
  private static final String WHISPER =
      "{\"items\": [{\"full_name\": \"openai/whisper\", \"description\": \"Speech\\n\u00a7cred\", "
          + "\"stargazers_count\": 9}, {\"full_name\": \"a/b\", \"description\": null, "
          + "\"stargazers_count\": 0}]}";

  private final List<String> asked = new CopyOnWriteArrayList<>();
  private final AtomicLong now = new AtomicLong(1000);
  private HttpServer server;
  private RepoSearch search;
  private volatile int status = 200;
  private volatile Map<String, String> headers = Map.of();

  @BeforeEach
  void start() throws IOException {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext(
        "/",
        exchange -> {
          asked.add(exchange.getRequestURI().getQuery());
          headers.forEach(exchange.getResponseHeaders()::set);
          byte[] body = WHISPER.getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(status, body.length);
          exchange.getResponseBody().write(body);
          exchange.close();
        });
    server.start();
    URI at = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    search = new RepoSearch(at, Duration.ofSeconds(5), now::get);
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  private List<RepoSearch.Found> find(String typed) {
    return search.find(typed, 6).join();
  }

  @Test
  void asksForNamesAndOwners() {
    assertEquals(Optional.of("whis in:name"), RepoSearch.question(" whis "));
    assertEquals(Optional.of("whis in:name user:openai"), RepoSearch.question("openai/whis"));
    assertEquals(Optional.of("user:openai"), RepoSearch.question("openai/"));
  }

  @Test
  void neverSendsLinksOrAlmostNothing() {
    for (String typed :
        List.of("", "a", "https://github.com/a/b", "https://me:secret@host/a", "a/b/c", "x user:y"))
      assertEquals(Optional.empty(), RepoSearch.question(typed), typed);
    assertTrue(find("https://me:secret@host/a").isEmpty());
    assertTrue(asked.isEmpty());
  }

  @Test
  void findsReposAndAsksForEachOnlyOnce() {
    List<RepoSearch.Found> found = find("whis");
    assertEquals(new RepoSearch.Found("openai/whisper", "Speech cred", 9), found.getFirst());
    assertEquals("", found.getLast().about());
    assertEquals(found, find("whis"));
    assertEquals(List.of("per_page=6&q=whis+in:name"), asked);
  }

  @Test
  void leavesGitHubAloneUntilItAnswersAgain() {
    headers = Map.of("x-ratelimit-remaining", "0", "x-ratelimit-reset", "1030");
    assertEquals(2, find("one").size());
    assertTrue(find("two").isEmpty());
    now.set(1030);
    assertEquals(2, find("two").size());
    assertEquals(2, asked.size());
  }

  @Test
  void anErrorIsNoSuggestionsAndIsAskedAgain() {
    status = 403;
    headers = Map.of("retry-after", "5");
    assertTrue(find("whis").isEmpty());
    status = 200;
    headers = Map.of();
    now.addAndGet(5);
    assertEquals(2, find("whis").size());
  }
}
