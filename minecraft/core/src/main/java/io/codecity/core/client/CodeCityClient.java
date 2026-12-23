package io.codecity.core.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import io.codecity.core.client.LoadException.Reason;
import io.codecity.core.scan.Manifest;
import io.codecity.core.scan.ManifestFormatException;
import io.codecity.core.scan.ManifestParser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Flow;
import java.util.function.Consumer;

/** Asks a CodeCity server to scan a repo. Sends only the repo's address and branch. */
public final class CodeCityClient implements ScanSource {
  public static final URI DEFAULT_SERVER = URI.create("https://codecity.io");
  private static final String USER_AGENT = "codecity-minecraft";
  private static final int MAX_SERVER_TEXT = 200;
  private static final Set<String> EVENTS =
      Set.of("clone-progress", "scan-progress", "manifest-complete", "error");

  private final String server;
  private final HttpClient http;
  private final Duration idleTimeout;
  private final long maxBytes;

  /** A finished scan, and the reply it came in, to save beside the city. */
  public record Scan(Manifest manifest, byte[] rawJson) {}

  public CodeCityClient(URI server, Duration connectTimeout, Duration idleTimeout, long maxBytes) {
    this.server = server.toString().replaceAll("/+$", "");
    this.idleTimeout = idleTimeout;
    this.maxBytes = maxBytes;
    // Never redirected, so the address can't be passed on to another server.
    this.http =
        HttpClient.newBuilder()
            .connectTimeout(connectTimeout)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
  }

  /**
   * With the limits the mod uses. The server pings every 15 seconds while it works. A reply may take
   * a quarter of the game's memory, so none can crash it.
   */
  public static CodeCityClient connectingTo(URI server) {
    return new CodeCityClient(
        server, Duration.ofSeconds(10), Duration.ofSeconds(60), Runtime.getRuntime().maxMemory() / 4);
  }

  @Override
  public Scan fetch(RepoAddress repo, Consumer<ScanProgress> onProgress)
      throws LoadException, InterruptedException {
    String query = "?src=" + URLEncoder.encode(repo.url(), StandardCharsets.UTF_8);
    if (repo.branch() != null) {
      query += "&branch=" + URLEncoder.encode(repo.branch(), StandardCharsets.UTF_8);
    }
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(server + "/api/manifest" + query))
            .timeout(idleTimeout)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/event-stream")
            .build();
    try (ReplyStream body = new ReplyStream(idleTimeout, maxBytes)) {
      HttpResponse<Flow.Publisher<List<ByteBuffer>>> response =
          http.send(request, HttpResponse.BodyHandlers.ofPublisher());
      response.body().subscribe(body);
      String type = response.headers().firstValue("Content-Type").orElse("");
      if (response.statusCode() != 200 || !type.startsWith("text/event-stream")) {
        throw badResponse(null);
      }
      return read(new SseReader(body, EVENTS::contains), onProgress);
    } catch (ReplyStream.TooLargeException e) {
      throw new LoadException(Reason.TOO_LARGE, "This server doesn't have enough memory for this repo", e);
    } catch (IOException e) {
      if (Thread.interrupted()) throw new InterruptedException();
      throw unreachable(e);
    }
  }

  private static Scan read(SseReader events, Consumer<ScanProgress> onProgress)
      throws IOException, LoadException {
    for (SseReader.Event e = events.next(); e != null; e = events.next()) {
      switch (e.name()) {
        case "clone-progress" -> onProgress.accept(new ScanProgress.Cloning(number(e, "percent")));
        case "scan-progress" ->
            onProgress.accept(new ScanProgress.Scanning(number(e, "files_scanned")));
        case "error" -> throw refused(object(e));
        default -> {
          return scan(e.data());
        }
      }
    }
    throw unreachable(null);
  }

  private static Scan scan(byte[] data) throws LoadException {
    try {
      Manifest manifest =
          ManifestParser.parseReply(
              new InputStreamReader(new ByteArrayInputStream(data), StandardCharsets.UTF_8));
      if (manifest.tree().fileCount() == 0) {
        throw new LoadException(Reason.EMPTY, "This repo is empty, so there's no city to build");
      }
      return new Scan(manifest, data);
    } catch (ManifestFormatException e) {
      throw badResponse(e);
    }
  }

  // Progress is only for show, so a number we can't read is just unknown.
  private static Integer number(SseReader.Event e, String key) {
    try {
      JsonObject o = object(e);
      return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsInt() : null;
    } catch (LoadException | RuntimeException ex) {
      return null;
    }
  }

  private static JsonObject object(SseReader.Event e) throws LoadException {
    try {
      return JsonParser.parseString(new String(e.data(), StandardCharsets.UTF_8))
          .getAsJsonObject();
    } catch (JsonParseException | IllegalStateException ex) {
      throw badResponse(ex);
    }
  }

  private static LoadException refused(JsonObject error) {
    if (error.has("code") && error.get("code").toString().equals("\"repo-not-found\"")) {
      return new LoadException(
          Reason.NOT_FOUND, "There's no repo at that address, or it's private");
    }
    String text = error.has("error") ? error.get("error").toString() : "";
    if (text.startsWith("\"")) text = error.get("error").getAsString();
    text = text.replaceAll("[\\p{Cntrl}§]+", "").strip();
    if (text.length() > MAX_SERVER_TEXT) text = text.substring(0, MAX_SERVER_TEXT);
    return new LoadException(Reason.REFUSED, text.isEmpty() ? "CodeCity couldn't scan it" : text);
  }

  private static LoadException badResponse(Throwable cause) {
    return new LoadException(
        Reason.BAD_RESPONSE, "That server didn't answer like CodeCity does", cause);
  }

  private static LoadException unreachable(Throwable cause) {
    return new LoadException(Reason.UNREACHABLE, "Can't reach CodeCity", cause);
  }
}
