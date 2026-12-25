package io.codecity.core.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import io.codecity.core.scan.FileNode;
import io.codecity.core.settings.PaletteSettings;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Picks wall blocks: the family from the file type, as in the web app, and the brightness from the
 * burst of work the file was last edited in.
 */
public final class BuildingColors {
  private static final int MAX_GROUPS = 4;
  private static final double SECONDS_PER_DAY = 86_400;
  private static final JsonArray FAMILIES = loadFamilies();
  private static final List<String> NAMES = names();
  private static final String[][] BLOCKS = blocks();

  private final PaletteSettings palette;
  private final List<NaturalBreaks.Group> groups;
  private final ColorStep[] steps;

  public BuildingColors(Collection<FileNode> files, Instant scannedAt, PaletteSettings palette) {
    this.palette = palette;
    List<Long> days = new ArrayList<>();
    for (FileNode f : files) {
      Instant edited = date(f.modified());
      if (edited != null) days.add(epochDay(edited));
    }
    groups = NaturalBreaks.of(days, MAX_GROUPS);

    double[] sum = new double[groups.size()];
    for (FileNode f : files) {
      int g = group(f);
      if (g >= 0) sum[g] += recency(f.modified(), scannedAt, palette.halfLifeDays());
    }
    steps = new ColorStep[groups.size()];
    for (int g = 0; g < steps.length; g++) {
      steps[g] = ColorStep.of(sum[g] / groups.get(g).count());
    }
  }

  /** A file type's hue, from the palette or a hash. A port of getHue in color.ts. */
  public static int hue(String extension, PaletteSettings p) {
    Integer known = p.hueByExtension().get(extension);
    if (known != null) return known;
    // JavaScript shifts in 32 bits but adds beyond them, and charCodeAt(0) reads
    // only the first half of an emoji.
    long hash = 0;
    for (int i = 0; i < extension.length(); ) {
      hash = extension.charAt(i) + ((long) ((int) hash << 5) - hash);
      i += Character.charCount(extension.codePointAt(i));
    }
    return (int) (Math.abs(hash) % 360);
  }

  /** The dye closest to a hue as the eye sees it. Red, the first, wraps past 359. */
  public static int family(int hue) {
    int found = 0;
    for (int i = 1; i < FAMILIES.size(); i++) if (hue >= fromHue(i)) found = i;
    return hue >= fromHue(0) ? 0 : found;
  }

  /** Every color a file type can have, by Minecraft's name for it. */
  public static List<String> families() {
    return NAMES;
  }

  private static List<String> names() {
    List<String> names = new ArrayList<>();
    FAMILIES.forEach(f -> names.add(f.getAsJsonObject().get("name").getAsString()));
    return List.copyOf(names);
  }

  private static int fromHue(int family) {
    return FAMILIES.get(family).getAsJsonObject().get("from_hue").getAsInt();
  }

  /** 1 for just edited, 0.5 at the half-life or when the date is unknown. */
  public static double recency(String modified, Instant scannedAt, double halfLifeDays) {
    Instant edited = date(modified);
    if (edited == null) return 0.5;
    double seconds = scannedAt.getEpochSecond() - edited.getEpochSecond();
    double days = Math.max(0, seconds / SECONDS_PER_DAY);
    return 1 / (1 + days / Math.max(1, halfLifeDays));
  }

  public ColorStep step(FileNode f) {
    int g = group(f);
    return g < 0 ? ColorStep.MUTED : steps[g];
  }

  public String wall(FileNode f) {
    return block(f.extension(), step(f));
  }

  public String vivid(FileNode f) {
    return block(f.extension(), ColorStep.VIVID);
  }

  private String block(String extension, ColorStep step) {
    return ofFamily(NAMES.indexOf(color(extension, palette)), step);
  }

  /** A file type's color, always one of {@link #families}: its own if set, else its hue's. */
  public static String color(String extension, PaletteSettings p) {
    String own = p.colorByExtension().get(extension);
    return own != null && NAMES.contains(own) ? own : NAMES.get(family(hue(extension, p)));
  }

  /** The block for one family, in the order of colour-families.json. */
  public static String ofFamily(int family, ColorStep step) {
    return BLOCKS[family][step.ordinal()];
  }

  static String block(int hue, ColorStep step) {
    return BLOCKS[family(hue)][step.ordinal()];
  }

  private int group(FileNode f) {
    Instant edited = date(f.modified());
    if (edited == null) return -1;
    long day = epochDay(edited);
    for (int g = 0; g < groups.size(); g++) {
      if (day <= groups.get(g).lastDay()) return g;
    }
    return -1;
  }

  // UTC, so everyone on every server sees the same city.
  private static long epochDay(Instant t) {
    return LocalDate.ofInstant(t, ZoneOffset.UTC).toEpochDay();
  }

  static Instant date(String iso) {
    if (iso == null) return null;
    try {
      return iso.length() == 10
          ? LocalDate.parse(iso).atStartOfDay(ZoneOffset.UTC).toInstant()
          : OffsetDateTime.parse(iso).toInstant();
    } catch (DateTimeParseException e) {
      return null;
    }
  }

  private static String[][] blocks() {
    String[][] out = new String[FAMILIES.size()][];
    for (int i = 0; i < out.length; i++) {
      var family = FAMILIES.get(i).getAsJsonObject();
      out[i] =
          new String[] {
            family.get("vivid").getAsString(),
            family.get("muted").getAsString(),
            family.get("faded").getAsString()
          };
    }
    return out;
  }

  private static JsonArray loadFamilies() {
    try (InputStream in =
        BuildingColors.class.getResourceAsStream("/codecity/colour-families.json")) {
      if (in == null) throw new IllegalStateException("colour-families.json is missing");
      return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
          .getAsJsonArray();
    } catch (IOException e) {
      throw new IllegalStateException("colour-families.json can't be read", e);
    }
  }
}
