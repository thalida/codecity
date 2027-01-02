package io.codecity.mod;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.fabricmc.api.ModInitializer;

/**
 * A CodeCity server on this computer that knows every repo. Repos starting "down" hang up, ones
 * starting "once" do after their first answer, and ones starting "slow" wait to be released.
 */
public final class FakeCodeCity implements ModInitializer {
  private static final Map<String, Integer> REQUESTS = new ConcurrentHashMap<>();
  private static final Map<String, CountDownLatch> HELD = new ConcurrentHashMap<>();

  static int requests(String repo) {
    return REQUESTS.getOrDefault(repo, 0);
  }

  static void release(String repo) {
    HELD.computeIfAbsent(repo, r -> new CountDownLatch(1)).countDown();
  }

  @Override
  public void onInitialize() {
    // `just mc-look` visits the real one.
    if (System.getProperty("codecity.look") != null) return;
    try {
      HttpServer http =
          HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
      http.setExecutor(Executors.newCachedThreadPool(r -> Thread.ofPlatform().daemon().unstarted(r)));
      http.createContext(
          "/api/manifest",
          exchange -> {
            String query = exchange.getRequestURI().getRawQuery();
            String url = URLDecoder.decode(query.split("[=&]")[1], StandardCharsets.UTF_8);
            String repo = url.substring(url.lastIndexOf('/') + 1);
            int asked = REQUESTS.merge(repo, 1, Integer::sum);
            exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, 0);
            try (OutputStream out = exchange.getResponseBody()) {
              if (repo.startsWith("down") || repo.startsWith("once") && asked > 1) return;
              if (repo.startsWith("slow")) {
                CountDownLatch held = HELD.computeIfAbsent(repo, r -> new CountDownLatch(1));
                // As the real one does while it works, or the mod takes it for gone.
                do {
                  out.write(": ping\n\n".getBytes(StandardCharsets.UTF_8));
                  out.flush();
                } while (!held.await(1, TimeUnit.SECONDS));
              }
              String files = repo.startsWith("lively") ? "weighted-200" : "one-file";
              String data = "{\"manifest\": " + TestCities.manifest(files) + "}";
              String event =
                  "event: manifest-complete\ndata: " + data.replaceAll("[\r\n]+", " ") + "\n\n";
              out.write(event.getBytes(StandardCharsets.UTF_8));
            } catch (InterruptedException e) {
              Thread.currentThread().interrupt();
            }
          });
      http.start();
      System.setProperty(
          "codecity.server", "http://127.0.0.1:" + http.getAddress().getPort());
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }
}
