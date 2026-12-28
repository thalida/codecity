package io.codecity.core.store;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import io.codecity.core.render.Explored;
import java.io.IOException;
import java.io.Reader;
import java.lang.System.Logger.Level;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/** What each player has seen of each city. Kept in memory, and written when the world is saved. */
public final class ExploredStore {
  private static final System.Logger LOG = System.getLogger(ExploredStore.class.getName());
  private static final Gson GSON = new Gson();
  private static final Type SAVED = new TypeToken<Map<Integer, List<Long>>>() {}.getType();

  private final Path dir;
  private final Map<UUID, Map<Integer, Explored>> players = new HashMap<>();
  private final Set<UUID> changed = new HashSet<>();

  /** @param name of its folder, as there is one for what they saw and one for where they walked */
  public ExploredStore(Path dir, String name) {
    this.dir = dir.resolve(name);
  }

  public synchronized List<Long> squares(UUID player, int city) {
    return of(player, city).squares();
  }

  /** Remembers what is near a player, and says what is new to them. */
  public synchronized List<Long> visit(
      UUID player, int city, double x, double z, double reach) {
    List<Long> found = of(player, city).visit(x, z, reach);
    if (!found.isEmpty()) changed.add(player);
    return found;
  }

  private Explored of(UUID player, int city) {
    return players
        .computeIfAbsent(player, this::read)
        .computeIfAbsent(city, c -> new Explored());
  }

  private Path file(UUID player) {
    return dir.resolve(player + ".json");
  }

  // Losing this only means exploring again, so it never stops anyone playing.
  private Map<Integer, Explored> read(UUID player) {
    Map<Integer, Explored> cities = new TreeMap<>();
    Path file = file(player);
    if (!Files.exists(file)) return cities;
    try (Reader in = Files.newBufferedReader(file)) {
      Map<Integer, List<Long>> saved = GSON.fromJson(in, SAVED);
      if (saved == null) throw new JsonParseException("Nothing in it");
      saved.forEach(
          (city, squares) -> {
            if (squares == null || squares.contains(null)) throw new JsonParseException("Gaps");
            Explored e = new Explored();
            e.add(squares);
            cities.put(city, e);
          });
    } catch (IOException | JsonParseException e) {
      LOG.log(Level.ERROR, "Can't read " + file + "; keeping it with .broken after its name", e);
      cities.clear();
      try {
        SafeFiles.setAside(file);
      } catch (IOException again) {
        LOG.log(Level.ERROR, "Can't move " + file, again);
      }
    }
    return cities;
  }

  public synchronized void save() {
    for (UUID player : Set.copyOf(changed)) {
      Map<Integer, List<Long>> squares = new TreeMap<>();
      players.get(player).forEach((city, e) -> squares.put(city, e.squares()));
      try {
        byte[] json = GSON.toJson(squares).getBytes(StandardCharsets.UTF_8);
        SafeFiles.write(file(player), out -> out.write(json));
        changed.remove(player);
      } catch (IOException e) {
        LOG.log(Level.ERROR, "Can't save what a player explored", e);
      }
    }
  }
}
