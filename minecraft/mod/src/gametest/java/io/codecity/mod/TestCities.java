package io.codecity.mod;

import static java.time.temporal.ChronoUnit.DAYS;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.codecity.core.city.City;
import io.codecity.core.city.CityFactory;
import io.codecity.core.city.CityLoader;
import io.codecity.core.city.Styles;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.facts.Eras;
import io.codecity.core.scan.ManifestParser;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.CityStore;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import net.minecraft.server.MinecraftServer;

/** Cities built from core's own test repos, whose files get dates if they have none. */
final class TestCities {
  private static final int STYLES = 5;
  private static final Eras ERAS = Eras.spaced(STYLES, SettingsLoader.lastEra());

  private TestCities() {}

  static City build(String repo, String parityCase) {
    return read(repo, manifest(parityCase));
  }

  static City read(String repo, String manifest) {
    try {
      return CityFactory.build(
          RepoAddress.parse("test/" + repo, null),
          ManifestParser.parse(new StringReader(manifest)),
          SettingsLoader.worldLayout(),
          SettingsLoader.worldPlaza(),
          SettingsLoader.paletteDefaults(), SettingsLoader.trees(),
          // As many as there are packs, or a saved one would be built again.
          new Styles(ERAS, city -> Map.of()));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  static String manifest(String parityCase) {
    var in = TestCities.class.getResourceAsStream("/parity/" + parityCase + ".json");
    JsonObject manifest =
        JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
            .getAsJsonObject()
            .getAsJsonObject("manifest");
    JsonObject tree = manifest.getAsJsonObject("tree");
    date(tree, 0);
    // As new as its newest file, or a city of one file would be a ruin.
    if (!manifest.has("scanned_at")) manifest.addProperty("scanned_at", newest(tree));
    if (!manifest.has("commits")) manifest.add("commits", commits());
    return manifest.toString();
  }

  /** A few years of them, each a bit bigger than the last. */
  private static JsonArray commits() {
    JsonArray all = new JsonArray();
    for (int i = 0; i < 24; i++) {
      JsonObject commit = new JsonObject();
      commit.addProperty("sha", String.format("%040x", 7919L * (i + 1)));
      commit.addProperty(
          "date", Instant.parse("2020-01-01T00:00:00Z").plus(60L * i, DAYS).toString());
      commit.addProperty("files", i + 1);
      commit.addProperty("subject", "Commit " + i);
      all.add(commit);
    }
    return all;
  }

  /** Spreads the files over ten years, a folder's own ones together, for every style and age. */
  private static void date(JsonObject item, long folder) {
    long own = CityBuildings.number(item.get("path").getAsString());
    if (!item.has("children")) {
      if (item.has("created")) return;
      Instant from = Instant.parse("2015-01-01T00:00:00Z");
      Instant made = from.plus(Math.floorMod(folder, 3650) + Math.floorMod(own, 30), DAYS);
      item.addProperty("created", made.toString());
      Instant edited = made.plus(Math.floorMod(own / 7, 700), DAYS);
      item.addProperty("modified", edited.toString());
      // Work in as many weeks as its folder's style starts at, the last of them on that day.
      JsonArray worked = new JsonArray();
      for (int i = 0; i < ERAS.from().get((int) Math.floorMod(folder, (long) STYLES)); i++)
        worked.add(DAYS.between(Instant.EPOCH, edited) - 7L * i);
      item.add("worked_on", worked);
      return;
    }
    item.getAsJsonArray("children").forEach(c -> date(c.getAsJsonObject(), own));
  }

  private static String newest(JsonObject item) {
    if (!item.has("children")) return item.get("modified").getAsString();
    return item.getAsJsonArray("children").asList().stream()
        .map(c -> newest(c.getAsJsonObject()))
        .max(Comparator.naturalOrder())
        .orElseThrow();
  }

  static CityStore.Entry save(MinecraftServer server, String repo, String parityCase) {
    try {
      return CodeCityMod.services(server)
          .cities()
          .save(new CityLoader.Loaded(build(repo, parityCase), new byte[0]));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
