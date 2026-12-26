package io.codecity.core.style;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityStreet;
import io.codecity.core.city.ColorStep;
import io.codecity.core.city.FileIcons;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.layout.Axis;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.ChunkRenderer;
import io.codecity.core.render.CityRenderer;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** One street showing every style, for approving a look before real cities use it. */
public final class SampleStreet {
  /** One building to look at. Its label names it in feedback, like "7: Victorian, medium, lived-in". */
  public record Sample(int number, String label, CityBuilding building, BuildingLook look) {}

  private static final int HALF_STREET = 8;
  /** Between the street and a wall, and between neighbours, as in a real city. */
  private static final int GAP = 2;
  private static final int BETWEEN_SIZES = 6;
  private static final int BETWEEN_STYLES = 16;
  private static final int PAVING = 6;
  private static final double NEAR = 12;
  private static final BlockRect PLAZA = new BlockRect(-56, -24, 0, 24);
  // Blue, yellow, red, green and purple.
  private static final int[] FAMILIES = {7, 2, 0, 3, 8};

  private enum Size {
    TINY(5, 2),
    SMALL(8, 3),
    MEDIUM(16, 10),
    TALL(24, 30);

    final int width;
    final int floors;

    Size(int width, int floors) {
      this.width = width;
      this.floors = floors;
    }
  }

  private static final List<Sample> SAMPLES = layOut();
  private static final City CITY = makeCity();

  /** Built on first use: only a server that opens the street needs the finished buildings. */
  private static final class Drawn {
    static final ChunkRenderer RENDERER = draw();
  }

  private SampleStreet() {}

  public static List<Sample> samples() {
    return SAMPLES;
  }

  public static City city() {
    return CITY;
  }

  public static ChunkRenderer renderer() {
    return Drawn.RENDERER;
  }

  /** The closest building within 12 blocks. */
  public static Optional<Sample> near(double x, double z) {
    return SAMPLES.stream()
        .filter(s -> distance(s, x, z) <= NEAR)
        .min(Comparator.comparingDouble(s -> distance(s, x, z)));
  }

  private static double distance(Sample s, double x, double z) {
    BlockRect r = s.building().base();
    double dx = Math.max(0, Math.max(r.minX() - x, x - r.maxX()));
    double dz = Math.max(0, Math.max(r.minZ() - z, z - r.maxZ()));
    return Math.hypot(dx, dz);
  }

  private static List<Sample> layOut() {
    List<Sample> out = new ArrayList<>();
    int x = BETWEEN_SIZES;
    for (Style style : Style.values()) {
      for (Size size : new Size[] {Size.SMALL, Size.MEDIUM, Size.TALL}) {
        add(out, style, size, Condition.PRISTINE, x, true);
        add(out, style, size, Condition.ABANDONED, x, false);
        x += size.width + BETWEEN_SIZES;
      }
      for (int i = 0; i < 3; i++) {
        add(out, style, Size.MEDIUM, Condition.LIVED_IN, x, true);
        if (i == 2) add(out, style, Size.TINY, Condition.WORN, x, false);
        x += Size.MEDIUM.width + GAP;
      }
      x += BETWEEN_STYLES;
    }
    return List.copyOf(out);
  }

  private static void add(
      List<Sample> out, Style style, Size size, Condition condition, int x, boolean left) {
    int number = out.size() + 1;
    int wall = HALF_STREET + GAP;
    BlockRect base =
        left
            ? new BlockRect(x, -wall - size.width, x + size.width, -wall)
            : new BlockRect(x, wall, x + size.width, wall + size.width);
    int family = FAMILIES[(number + number / 10) % FAMILIES.length];
    CityBuilding building =
        new CityBuilding(
            "sample/" + number,
            base,
            size.floors * BuildingAssembler.FLOOR,
            left ? Facing.SOUTH : Facing.NORTH,
            BuildingColors.ofFamily(family, step(condition)),
            BuildingColors.ofFamily(family, ColorStep.VIVID),
            FileIcons.example(
                BuildingColors.families().get(family), SettingsLoader.worldPalette(), number),
            false);
    double created = 0.95 - 0.3 * style.ordinal();
    String label = number + ": " + words(style) + ", " + words(size).toLowerCase(Locale.ROOT)
        + ", " + words(condition).toLowerCase(Locale.ROOT);
    out.add(
        new Sample(
            number,
            label,
            building,
            new BuildingLook(style, condition, created, modifiedAge(condition), family)));
  }

  private static ColorStep step(Condition condition) {
    return switch (condition) {
      case PRISTINE -> ColorStep.VIVID;
      case LIVED_IN, WORN -> ColorStep.MUTED;
      case ABANDONED -> ColorStep.FADED;
    };
  }

  private static double modifiedAge(Condition condition) {
    return switch (condition) {
      case PRISTINE -> 0.05;
      case LIVED_IN -> 0.5;
      case WORN -> 0.7;
      case ABANDONED -> 0.95;
    };
  }

  private static String words(Style style) {
    return switch (style) {
      case VICTORIAN -> "Victorian";
      case ART_DECO -> "Art deco";
      case MID_CENTURY -> "Mid-century";
      case CONTEMPORARY -> "Contemporary";
    };
  }

  private static String words(Enum<?> e) {
    return e.name().replace('_', '-');
  }

  private static City makeCity() {
    List<CityBuilding> buildings = SAMPLES.stream().map(Sample::building).toList();
    int end = buildings.stream().mapToInt(b -> b.base().maxX()).max().orElseThrow() + GAP;
    BlockRect street = new BlockRect(0, -HALF_STREET, end, HALF_STREET);
    BlockRect bounds = PLAZA.union(street);
    for (CityBuilding b : buildings) bounds = bounds.union(b.base().grow(1));
    return new City(
        "Sample street",
        new RepoAddress("https://codecity.io/sample", null),
        "sample",
        buildings,
        List.of(new CityStreet("", street, Axis.X, 0, true)),
        PLAZA,
        bounds);
  }

  private static ChunkRenderer draw() {
    // Only the ground: its own buildings are the plain boxes real cities have.
    CityRenderer ground = new CityRenderer(CITY, PAVING);
    List<BuildingModel> models =
        SAMPLES.stream().map(s -> BuildingAssembler.build(s.building(), s.look())).toList();
    return (chunkX, chunkZ, out) -> {
      ground.renderChunk(
          chunkX,
          chunkZ,
          (x, y, z, block) -> {
            if (y <= 0) out.set(x, y, z, block);
          });
      int x0 = chunkX * 16;
      int z0 = chunkZ * 16;
      BlockRect chunk = new BlockRect(x0, z0, x0 + 16, z0 + 16);
      for (BuildingModel model : models) {
        if (model.area().overlaps(chunk)) model.render(chunk, out);
      }
    };
  }
}
