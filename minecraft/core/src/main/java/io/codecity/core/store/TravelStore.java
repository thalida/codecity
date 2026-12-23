package io.codecity.core.store;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Which players are in a city, and where each was before they entered CodeCity. */
public final class TravelStore {
  private static final System.Logger LOG = System.getLogger(TravelStore.class.getName());
  private static final Gson GSON = new Gson();

  public record Place(
      String dimension, double x, double y, double z, float yaw, float pitch) {}

  private record Saved(Map<UUID, Place> homes, Set<UUID> inCity) {}

  private final Path file;
  private final Map<UUID, Place> homes;
  private final Set<UUID> inCity;

  public TravelStore(Path dir) {
    this.file = dir.resolve("players.json");
    try {
      Saved saved = read();
      this.homes = new HashMap<>(saved.homes);
      this.inCity = saved.inCity == null ? new HashSet<>() : new HashSet<>(saved.inCity);
    } catch (IOException e) {
      throw new UncheckedIOException("Can't read where players came from", e);
    }
  }

  private Saved read() throws IOException {
    Saved nobody = new Saved(Map.of(), Set.of());
    if (!Files.exists(file)) return nobody;
    try (Reader in = Files.newBufferedReader(file)) {
      Saved saved = GSON.fromJson(in, Saved.class);
      if (saved == null || saved.homes == null) throw new JsonParseException("No homes");
      return saved;
    } catch (NoSuchFileException e) {
      return nobody;
    } catch (JsonParseException e) {
      LOG.log(Level.ERROR, "players.json is damaged; keeping it as players.json.broken", e);
      SafeFiles.setAside(file);
      return nobody;
    }
  }

  public synchronized Optional<Place> home(UUID player) {
    return Optional.ofNullable(homes.get(player));
  }

  public synchronized void setHome(UUID player, Place place) {
    homes.put(player, place);
    write();
  }

  public synchronized void clearHome(UUID player) {
    if (homes.remove(player) != null) write();
  }

  public synchronized boolean inCity(UUID player) {
    return inCity.contains(player);
  }

  public synchronized void setInCity(UUID player, boolean in) {
    if (in ? inCity.add(player) : inCity.remove(player)) write();
  }

  // A failed write still leaves the player able to get home until the server stops.
  private void write() {
    try {
      byte[] json = GSON.toJson(new Saved(homes, inCity)).getBytes(StandardCharsets.UTF_8);
      SafeFiles.write(file, out -> out.write(json));
    } catch (IOException e) {
      LOG.log(Level.ERROR, "Can't save where players came from", e);
    }
  }
}
