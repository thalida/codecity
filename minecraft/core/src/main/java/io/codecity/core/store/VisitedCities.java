package io.codecity.core.store;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Every city visited in any of a player's worlds. Kept in a file of its own, so a city stays on the
 * list when its world is deleted. The worlds themselves are only read.
 */
public final class VisitedCities {
  private static final System.Logger LOG = System.getLogger(VisitedCities.class.getName());
  private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

  private record Saved(List<CityStore.Entry> cities) {}

  private VisitedCities() {}

  /**
   * @param file where the list is kept
   * @param saves the folder with all the worlds
   * @param inWorld where the mod keeps its things in a world
   * @return the last visited first
   */
  public static List<CityStore.Entry> update(Path file, Path saves, String inWorld) {
    List<CityStore.Entry> before = read(file);
    Map<String, CityStore.Entry> all = new HashMap<>();
    before.forEach(e -> add(all, e));
    for (Path world : worlds(saves)) in(world.resolve(inWorld)).forEach(e -> add(all, e));
    List<CityStore.Entry> now =
        all.values().stream()
            .sorted(
                Comparator.comparing(CityStore.Entry::savedAt)
                    .reversed()
                    .thenComparing(CityStore.Entry::key))
            .toList();
    if (!now.equals(before)) write(file, now);
    return now;
  }

  /** The cities in one world, which need not be open. */
  public static List<CityStore.Entry> in(Path dir) {
    return read(dir.resolve(CityStore.INDEX));
  }

  private static void add(Map<String, CityStore.Entry> all, CityStore.Entry e) {
    all.merge(e.key(), e, (a, b) -> a.savedAt().compareTo(b.savedAt()) >= 0 ? a : b);
  }

  private static List<Path> worlds(Path saves) {
    if (!Files.isDirectory(saves)) return List.of();
    try (Stream<Path> found = Files.list(saves)) {
      return found.toList();
    } catch (IOException e) {
      LOG.log(Level.WARNING, "Can't look through the worlds for visited cities", e);
      return List.of();
    }
  }

  private static List<CityStore.Entry> read(Path file) {
    try (Reader in = Files.newBufferedReader(file)) {
      Saved saved = GSON.fromJson(in, Saved.class);
      if (saved == null || saved.cities == null) return List.of();
      return saved.cities.stream()
          .filter(e -> e != null && e.key() != null && e.name() != null && e.savedAt() != null)
          .toList();
    } catch (NoSuchFileException e) {
      return List.of();
    } catch (IOException | JsonParseException e) {
      LOG.log(Level.WARNING, "Can't read the visited cities in " + file, e);
      return List.of();
    }
  }

  private static void write(Path file, List<CityStore.Entry> cities) {
    try {
      SafeFiles.write(
          file,
          out -> out.write(GSON.toJson(new Saved(cities)).getBytes(StandardCharsets.UTF_8)));
    } catch (IOException e) {
      LOG.log(Level.WARNING, "Can't keep the visited cities", e);
    }
  }
}
