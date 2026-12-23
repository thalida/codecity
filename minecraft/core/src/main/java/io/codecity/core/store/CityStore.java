package io.codecity.core.store;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.codecity.core.city.City;
import io.codecity.core.city.CityLoader;
import io.codecity.core.client.RepoAddress;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * The cities saved with a Minecraft save. Finished cities are kept as they were built, so updating
 * the mod can't mismatch one that is half explored. Reading never waits for a save.
 */
public final class CityStore {
  private static final System.Logger LOG = System.getLogger(CityStore.class.getName());
  private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

  /** A saved city. Its number names its world, and is never given to another. */
  public record Entry(String key, String name, int number, String savedAt) {}

  private record Index(int next, List<Entry> cities) {}

  private final Path indexFile;
  private final Path citiesDir;
  private final Map<Integer, Optional<City>> read = new ConcurrentHashMap<>();
  private volatile Index index;

  public CityStore(Path dir) {
    this.indexFile = dir.resolve("cities.json");
    this.citiesDir = dir.resolve("cities");
    try {
      Index saved = readIndex();
      this.index = new Index(Math.max(saved.next, firstUnusedFolder()), saved.cities);
    } catch (IOException e) {
      throw new UncheckedIOException("Can't read the saved cities", e);
    }
  }

  private Index readIndex() throws IOException {
    Index empty = new Index(0, List.of());
    try (Reader in = Files.newBufferedReader(indexFile)) {
      Index saved = GSON.fromJson(in, Index.class);
      if (saved == null || saved.cities == null) throw new JsonParseException("No cities");
      for (Entry e : saved.cities) {
        if (e == null || e.key == null || e.name == null) throw new JsonParseException("No key");
      }
      return new Index(saved.next, List.copyOf(saved.cities));
    } catch (NoSuchFileException e) {
      return empty;
    } catch (JsonParseException e) {
      LOG.log(Level.ERROR, "The list of cities is damaged; keeping it as cities.json.broken", e);
      SafeFiles.setAside(indexFile);
      return empty;
    }
  }

  /** Past every folder, including those of saves that were cut short. */
  private int firstUnusedFolder() throws IOException {
    if (!Files.isDirectory(citiesDir)) return 0;
    try (Stream<Path> folders = Files.list(citiesDir)) {
      return folders
          .map(p -> p.getFileName().toString())
          .filter(name -> name.matches("\\d{1,9}"))
          .mapToInt(name -> Integer.parseInt(name) + 1)
          .max()
          .orElse(0);
    }
  }

  /** Saves a city, replacing an earlier save of the same repo. */
  public synchronized Entry save(CityLoader.Loaded loaded) throws IOException {
    City city = loaded.city();
    String key = city.repo().key();
    Optional<Entry> earlier = find(city.repo());
    int number = earlier.map(Entry::number).orElse(index.next);

    SafeFiles.write(
        file(number, "scan.json.gz"),
        out -> {
          GZIPOutputStream zip = new GZIPOutputStream(out);
          zip.write(loaded.rawJson());
          zip.finish();
        });
    SafeFiles.write(
        file(number, "city.json.gz"),
        out -> {
          GZIPOutputStream zip = new GZIPOutputStream(out);
          Writer text = new BufferedWriter(new OutputStreamWriter(zip, StandardCharsets.UTF_8));
          GSON.toJson(city, text);
          text.flush();
          zip.finish();
        });

    Entry entry = new Entry(key, city.name(), number, Instant.now().toString());
    List<Entry> cities = new ArrayList<>(index.cities);
    earlier.ifPresentOrElse(e -> cities.set(cities.indexOf(e), entry), () -> cities.add(entry));
    Index updated = new Index(Math.max(index.next, number + 1), List.copyOf(cities));
    // Last, so a city is only listed once everything about it is saved.
    SafeFiles.write(
        indexFile, out -> out.write(GSON.toJson(updated).getBytes(StandardCharsets.UTF_8)));
    read.put(number, Optional.of(city));
    index = updated;
    return entry;
  }

  public Optional<Entry> find(RepoAddress repo) {
    String key = repo.key();
    return index.cities.stream().filter(e -> e.key.equals(key)).findFirst();
  }

  /** In the order they were first saved. */
  public List<Entry> list() {
    return index.cities;
  }

  /** The city with this number, or empty if there is none or its file is damaged. */
  public Optional<City> city(int number) {
    if (index.cities.stream().noneMatch(e -> e.number == number)) return Optional.empty();
    return read.computeIfAbsent(number, this::readCity);
  }

  private Optional<City> readCity(int number) {
    try (Reader in =
        new InputStreamReader(
            new GZIPInputStream(Files.newInputStream(file(number, "city.json.gz"))),
            StandardCharsets.UTF_8)) {
      City city = GSON.fromJson(in, City.class);
      if (city == null
          || city.repo() == null
          || city.buildings() == null
          || city.streets() == null
          || city.plaza() == null
          || city.bounds() == null) {
        throw new JsonParseException("Something is missing");
      }
      return Optional.of(city);
    } catch (IOException | JsonParseException e) {
      LOG.log(Level.ERROR, "City " + number + " can't be read; visit its repo to rebuild it", e);
      return Optional.empty();
    }
  }

  private Path file(int number, String name) {
    return citiesDir.resolve(Integer.toString(number)).resolve(name);
  }
}
