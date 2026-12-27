package io.codecity.mod;

import com.google.gson.JsonParser;
import io.codecity.core.city.City;
import io.codecity.core.city.CityFactory;
import io.codecity.core.city.CityLoader;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.scan.ManifestParser;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.store.CityStore;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.server.MinecraftServer;

/** Cities built from core's own test repos. */
final class TestCities {
  private TestCities() {}

  static City build(String repo, String parityCase) {
    try {
      return CityFactory.build(
          RepoAddress.parse("test/" + repo, null),
          ManifestParser.parse(new StringReader(manifest(parityCase))),
          SettingsLoader.worldLayout(),
          SettingsLoader.worldPlaza(),
          SettingsLoader.paletteDefaults());
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  static String manifest(String parityCase) {
    var in = TestCities.class.getResourceAsStream("/parity/" + parityCase + ".json");
    return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
        .getAsJsonObject()
        .get("manifest")
        .toString();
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
