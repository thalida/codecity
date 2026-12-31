package io.codecity.core.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds public repos on GitHub by a part of their name. It needs no account, but GitHub only answers
 * a few times a minute, so nothing is asked twice, or at all until GitHub answers again.
 */
public final class RepoSearch {
  private static final URI GITHUB = URI.create("https://api.github.com");
  private static final String USER_AGENT = "codecity-minecraft";
  private static final long MAX_BYTES = 4_000_000;
  /** In seconds, for when GitHub doesn't say. */
  private static final long PAUSE = 60;
  private static final int SHORTEST = 2;
  private static final Pattern IN_OWNER = Pattern.compile("([A-Za-z0-9][A-Za-z0-9-]*)/([\\w.-]*)");
  private static final Pattern WORDS = Pattern.compile("[\\w.-]+(?: +[\\w.-]+)*");

  /** @param about what its owner says it is, or empty */
  public record Found(String name, String about, int stars) {}

  private final URI server;
  private final Duration timeout;
  private final LongSupplier now;
  private final HttpClient http;
  private final Map<String, List<Found>> known = new ConcurrentHashMap<>();
  private volatile long quietUntil;

  /** @param now in seconds since 1970 */
  public RepoSearch(URI server, Duration timeout, LongSupplier now) {
    this.server = server;
    this.timeout = timeout;
    this.now = now;
    this.http =
        HttpClient.newBuilder()
            .connectTimeout(timeout)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
  }

  public static RepoSearch onGitHub() {
    return new RepoSearch(
        GITHUB, Duration.ofSeconds(10), () -> System.currentTimeMillis() / 1000);
  }

  /** What to ask GitHub for what someone typed so far, or nothing for a link or too little. */
  static Optional<String> question(String typed) {
    String text = typed.strip();
    Matcher owner = IN_OWNER.matcher(text);
    if (owner.matches()) {
      String name = owner.group(2);
      return Optional.of((name.isEmpty() ? "" : name + " in:name ") + "user:" + owner.group(1));
    }
    if (text.length() < SHORTEST || !WORDS.matcher(text).matches()) return Optional.empty();
    return Optional.of(text + " in:name");
  }

  /** The best matches first. None if GitHub has none, can't be reached or wants to be left alone. */
  public CompletableFuture<List<Found>> find(String typed, int most) {
    String question = question(typed).orElse(null);
    if (question == null) return CompletableFuture.completedFuture(List.of());
    String key = most + " " + question;
    List<Found> before = known.get(key);
    if (before != null) return CompletableFuture.completedFuture(before);
    if (now.getAsLong() < quietUntil) return CompletableFuture.completedFuture(List.of());
    HttpRequest request =
        HttpRequest.newBuilder(
                server.resolve(
                    "/search/repositories?per_page=" + most + "&q="
                        + URLEncoder.encode(question, StandardCharsets.UTF_8)))
            .timeout(timeout)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/vnd.github+json")
            .build();
    return http
        .sendAsync(
            request,
            HttpResponse.BodyHandlers.limiting(HttpResponse.BodyHandlers.ofString(), MAX_BYTES))
        .thenApply(
            r -> {
              quiet(r.statusCode(), r.headers());
              // It says 422 for an owner that doesn't exist.
              if (r.statusCode() != 200 && r.statusCode() != 422) return List.<Found>of();
              List<Found> found = r.statusCode() == 200 ? read(r.body()) : List.<Found>of();
              known.put(key, found);
              return found;
            })
        .exceptionally(e -> List.of());
  }

  private void quiet(int status, HttpHeaders says) {
    boolean refused = status == 403 || status == 429;
    if (!refused && number(says, "x-ratelimit-remaining").orElse(1) > 0) return;
    OptionalLong wait = number(says, "retry-after");
    quietUntil =
        wait.isPresent()
            ? now.getAsLong() + wait.getAsLong()
            : number(says, "x-ratelimit-reset").orElse(now.getAsLong() + PAUSE);
  }

  private static OptionalLong number(HttpHeaders says, String name) {
    try {
      return says.firstValueAsLong(name);
    } catch (NumberFormatException e) {
      return OptionalLong.empty();
    }
  }

  private static List<Found> read(String reply) {
    JsonArray items = JsonParser.parseString(reply).getAsJsonObject().getAsJsonArray("items");
    List<Found> out = new ArrayList<>();
    for (JsonElement item : items) {
      JsonObject repo = item.getAsJsonObject();
      JsonElement about = repo.get("description");
      try {
        out.add(
            new Found(
                RepoAddress.parse(repo.get("full_name").getAsString(), null).displayName(),
                about == null || about.isJsonNull() ? "" : plain(about.getAsString()),
                repo.get("stargazers_count").getAsInt()));
      } catch (LoadException e) {
        // One that couldn't be visited isn't worth suggesting.
      }
    }
    return List.copyOf(out);
  }

  /** Without what Minecraft would take for a style, or a new line. */
  private static String plain(String text) {
    return text.replaceAll("[\\p{Cntrl}§]+", " ").strip();
  }
}
