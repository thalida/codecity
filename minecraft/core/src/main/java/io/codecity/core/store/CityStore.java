package io.codecity.core.store;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.codecity.core.city.City;
import io.codecity.core.city.CityFactory;
import io.codecity.core.city.CityLoader;
import io.codecity.core.city.Styles;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.scan.ManifestParser;
import io.codecity.core.settings.SettingsLoader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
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

  /**
   * A saved city. Its number is never given to another.
   *
   * @param build how often it was built again. Each time it gets a new world
   */
  public record Entry(String key, String name, int number, int build) {
    /** The key is in lower case for GitHub, so the capitals come from the name. */
    public RepoAddress repo() {
      String[] parts = key.split("#", 2);
      String host = parts[0].substring(0, parts[0].length() - name.length());
      return new RepoAddress(host + name, parts.length > 1 ? parts[1] : null);
    }
  }

  /** @param cities the one someone went to last first */
  private record Index(int next, List<Entry> cities) {}

  /** Raise when a saved {@link City} can no longer be read as one. */
  private static final int FORMAT = 4;

  private record SavedCity(int format, int build, City city) {}

  /** The file that lists a world's cities. */
  static final String INDEX = "cities.json";
  private static final String MAP = "map.bin";

  private final Path indexFile;
  private final Path citiesDir;
  private final Styles styles;
  private final Map<Integer, Optional<City>> read = new ConcurrentHashMap<>();
  private volatile Index index;
  private volatile boolean closed;

  public CityStore(Path dir, Styles styles) {
    this.styles = styles;
    this.indexFile = dir.resolve(INDEX);
    this.citiesDir = dir.resolve("cities");
    try {
      Optional<Index> saved = readIndex();
      List<Entry> known = saved.isPresent() ? saved.get().cities : findCities();
      int next = Math.max(saved.map(Index::next).orElse(0), firstUnusedFolder());
      this.index = new Index(next, known);
      if (saved.isEmpty() && !known.isEmpty()) writeIndex(index);
    } catch (IOException e) {
      throw new UncheckedIOException("Can't read the saved cities", e);
    }
  }

  private Optional<Index> readIndex() throws IOException {
    try (Reader in = Files.newBufferedReader(indexFile)) {
      Index saved = GSON.fromJson(in, Index.class);
      if (saved == null || saved.cities == null) throw new JsonParseException("No cities");
      for (Entry e : saved.cities) {
        if (e == null || e.key == null || e.name == null) throw new JsonParseException("No key");
      }
      return Optional.of(new Index(saved.next, List.copyOf(saved.cities)));
    } catch (NoSuchFileException e) {
      return Optional.empty();
    } catch (JsonParseException e) {
      LOG.log(Level.ERROR, "The list of cities is damaged; keeping it as cities.json.broken", e);
      SafeFiles.setAside(indexFile);
      return Optional.empty();
    }
  }

  /** The list again, from the cities themselves: without it their worlds wouldn't open. */
  private List<Entry> findCities() throws IOException {
    Map<String, Entry> found = new LinkedHashMap<>();
    for (int number : folders()) {
      try {
        SavedCity saved = readSaved(number);
        City city = saved.city;
        String key = city.repo().key();
        // A later folder for the same repo replaced this one.
        found.put(key, new Entry(key, city.name(), number, saved.build));
      } catch (IOException | JsonParseException e) {
        LOG.log(Level.ERROR, "City " + number + " can't be read, so it's left off the list", e);
      }
    }
    return List.copyOf(found.values());
  }

  /** Past every folder, including those of saves that were cut short. */
  private int firstUnusedFolder() throws IOException {
    List<Integer> folders = folders();
    return folders.isEmpty() ? 0 : folders.getLast() + 1;
  }

  private List<Integer> folders() throws IOException {
    if (!Files.isDirectory(citiesDir)) return List.of();
    try (Stream<Path> folders = Files.list(citiesDir)) {
      return folders
          .map(p -> p.getFileName().toString())
          .filter(name -> name.matches("\\d{1,9}"))
          .map(Integer::valueOf)
          .sorted()
          .toList();
    }
  }

  /**
   * Saves a city, replacing an earlier save of the same repo, even a lost one. Players who waited
   * for it together all save it, which counts once.
   */
  public synchronized Entry save(CityLoader.Loaded loaded) throws IOException {
    if (closed) throw new IOException("The world has closed");
    City city = loaded.city();
    String key = city.repo().key();
    Optional<Entry> earlier = find(city.repo());
    Optional<City> now = earlier.flatMap(e -> city(e.number));
    if (now.isPresent() && now.get() == city) return earlier.get();
    int number = earlier.map(Entry::number).orElse(index.next);
    int build = earlier.map(e -> e.build + 1).orElse(0);

    SafeFiles.write(
        file(number, "scan.json.gz"),
        out -> {
          GZIPOutputStream zip = new GZIPOutputStream(out);
          zip.write(loaded.rawJson());
          zip.finish();
        });
    writeCity(number, build, city);
    Files.deleteIfExists(file(number, MAP));

    Entry entry =
        new Entry(key, city.name(), number, build);
    Index updated = new Index(Math.max(index.next, number + 1), first(entry));
    // Last, so a city is only listed once everything about it is saved.
    writeIndex(updated);
    read.put(number, Optional.of(city));
    index = updated;
    return entry;
  }

  /** All cities, with this one before the others. */
  private List<Entry> first(Entry entry) {
    List<Entry> cities = new ArrayList<>(index.cities);
    cities.removeIf(e -> e.number == entry.number);
    cities.addFirst(entry);
    return List.copyOf(cities);
  }

  /** Someone goes to a city again, which puts it before the others. */
  public synchronized void visited(int number) throws IOException {
    Optional<Entry> to = entry(number);
    if (closed || to.isEmpty() || index.cities.getFirst().number == number) return;
    Index updated = new Index(index.next, first(to.get()));
    writeIndex(updated);
    index = updated;
  }

  /** Refuses saves from now on, once any that is under way has finished. */
  public synchronized void close() {
    closed = true;
  }

  public Optional<Entry> find(RepoAddress repo) {
    String key = repo.key();
    return index.cities.stream().filter(e -> e.key.equals(key)).findFirst();
  }

  /** The one someone went to last first. */
  public List<Entry> list() {
    return index.cities;
  }

  /** Keeps a city's map, so it can be shown without reading the whole city for it. */
  public void saveMap(int number, byte[] map) throws IOException {
    if (entry(number).isPresent() && !closed)
      SafeFiles.write(file(number, MAP), out -> out.write(map));
  }

  /** The map of a city, or empty if none was kept yet. */
  public Optional<byte[]> map(int number) {
    try {
      return Optional.of(Files.readAllBytes(file(number, MAP)));
    } catch (NoSuchFileException e) {
      return Optional.empty();
    } catch (IOException e) {
      LOG.log(Level.WARNING, "The map of city " + number + " can't be read", e);
      return Optional.empty();
    }
  }

  /** The city with this number, or empty if there is none or it is damaged past rebuilding. */
  public Optional<City> city(int number) {
    if (entry(number).isEmpty()) return Optional.empty();
    return read.computeIfAbsent(number, this::readCity);
  }

  /** Lets go of a city nobody needs for now. It is read again when somebody does. */
  public void rest(int number) {
    read.remove(number);
  }

  public Optional<Entry> entry(int number) {
    return index.cities.stream().filter(e -> e.number == number).findFirst();
  }

  private Optional<City> readCity(int number) {
    try {
      City saved = readSaved(number).city;
      if (!saved.facts().styles().equals(styles.eras()))
        throw new JsonParseException("Built with other styles");
      return Optional.of(saved);
    } catch (IOException | JsonParseException e) {
      LOG.log(Level.WARNING, "City " + number + " can't be read; rebuilding it from its scan", e);
    }
    try {
      Entry entry = entry(number).orElseThrow();
      City city = rebuild(entry);
      if (!closed) {
        writeCity(number, entry.build, city);
        Files.deleteIfExists(file(number, MAP));
      }
      return Optional.of(city);
    } catch (IOException e) {
      LOG.log(Level.ERROR, "City " + number + " is lost; visit its repo to build it again", e);
      return Optional.empty();
    }
  }

  private SavedCity readSaved(int number) throws IOException {
    try (Reader in = unzip(number, "city.json.gz")) {
      SavedCity saved = GSON.fromJson(in, SavedCity.class);
      if (saved == null || saved.format != FORMAT) throw new JsonParseException("Another format");
      City city = saved.city;
      if (city == null
          || city.repo() == null
          || city.facts() == null
          || city.buildings() == null
          || city.streets() == null
          || city.plaza() == null
          || city.bounds() == null
          || city.trees() == null) {
        throw new JsonParseException("Something is missing");
      }
      return saved;
    }
  }

  /** The same streets as before, which a fresh scan of a repo that has moved on wouldn't give. */
  private City rebuild(Entry entry) throws IOException {
    FutureTask<City> task =
        new FutureTask<>(
            () -> {
              try (Reader in = unzip(entry.number, "scan.json.gz")) {
                return CityFactory.build(
                    entry.repo(),
                    ManifestParser.parseReply(in),
                    SettingsLoader.worldLayout(),
                    SettingsLoader.worldPlaza(),
                    SettingsLoader.worldPalette(),
                    SettingsLoader.trees(),
                    styles);
              }
            });
    Thread thread =
        new Thread(null, task, "CodeCity rebuild " + entry.name, CityFactory.STACK_BYTES);
    thread.setDaemon(true);
    thread.start();
    try {
      return task.get();
    } catch (ExecutionException e) {
      // Running out of memory says nothing about the file.
      if (e.getCause() instanceof VirtualMachineError error
          && !(error instanceof StackOverflowError)) {
        throw error;
      }
      throw new IOException("Can't rebuild it", e.getCause());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Stopped while rebuilding a city", e);
    }
  }

  private void writeCity(int number, int build, City city) throws IOException {
    SafeFiles.write(
        file(number, "city.json.gz"),
        out -> {
          GZIPOutputStream zip = new GZIPOutputStream(out);
          Writer text = new BufferedWriter(new OutputStreamWriter(zip, StandardCharsets.UTF_8));
          GSON.toJson(new SavedCity(FORMAT, build, city), text);
          text.flush();
          zip.finish();
        });
  }

  private void writeIndex(Index updated) throws IOException {
    SafeFiles.write(
        indexFile, out -> out.write(GSON.toJson(updated).getBytes(StandardCharsets.UTF_8)));
  }

  private Reader unzip(int number, String name) throws IOException {
    InputStream in = Files.newInputStream(file(number, name));
    try {
      return new InputStreamReader(new GZIPInputStream(in), StandardCharsets.UTF_8);
    } catch (IOException e) {
      in.close();
      throw e;
    }
  }

  private Path file(int number, String name) {
    return citiesDir.resolve(Integer.toString(number)).resolve(name);
  }
}
