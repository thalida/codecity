package io.codecity.editor;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.SkyDay;
import io.codecity.core.settings.WorldSettings.Field;
import io.codecity.core.settings.WorldSettings;
import io.codecity.mod.CityDay;
import io.codecity.mod.pack.Building.Use;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.Month;
import java.util.Optional;
import java.util.function.Consumer;

/** CodeCity's own settings: the sky, how big buildings get, and how streets are laid out. */
final class SettingsTab extends EditorScreen.Tab {
  private static final int ROW = 18;

  private Field open = WorldSettings.fields().getFirst();

  SettingsTab(EditorScreen ui) {
    super("Settings", ui);
  }

  private static WorldSettings settings() {
    return EditorMod.city().now();
  }

  /** The preview's building, for something to see the sky behind, or trees for their settings. */
  @Override
  WorldView world() {
    return ui.preview.world();
  }

  @Override
  int left() {
    return 220;
  }

  @Override
  String hint() {
    return switch (open.group()) {
      case "WATER", "POND", "PLAINS", "WILD", "UNDERSIDE", "FOREST" ->
          "These are for every pack. To see all of what they do, open a city.";
      default -> "These are for every pack. Cities follow them the next time they're opened.";
    };
  }

  /** The time and weather that the open group is about. */
  CityDay.Shown sky() {
    double near = SettingsLoader.skyDay().near();
    return switch (open.group()) {
      case "TWILIGHT_SKY" -> new CityDay.Shown(SkyDay.rising(-near), 0);
      case "SUNRISE_SKY" -> new CityDay.Shown(SkyDay.rising(near), 0);
      case "DAY", "DAY_SKY" -> new CityDay.Shown(SkyDay.NOON, 0);
      case "SUNSET_SKY" -> new CityDay.Shown(SkyDay.setting(near), 0);
      case "RAIN_SKY" -> new CityDay.Shown(SkyDay.NOON, 1);
      default -> new CityDay.Shown(SkyDay.MIDNIGHT, 0);
    };
  }

  /** What shows the settings of a group best, or empty if anything does. */
  private static Optional<Use> use(String group) {
    return switch (group) {
      case "START_GEM", "GEM" -> Optional.of(Use.MAIN);
      case "STREET_LOOK", "STREET_NAMES", "STREET_TIERS" -> Optional.of(Use.STREET);
      case "PLAZA" -> Optional.of(Use.PLAZA);
      default -> Optional.empty();
    };
  }

  @Override
  void draw() {
    switch (open.group()) {
      case "TREES", "FOREST", "TREE_LIGHT", "FIREFLIES", "ALLAYS", "YOUNG_TREES",
          "SUMMER_TREES" -> ui.preview.askTrees(Month.JULY);
      case "WINTER_TREES" -> ui.preview.askTrees(Month.JANUARY);
      case "SPRING_TREES" -> ui.preview.askTrees(Month.APRIL);
      case "FALL_TREES" -> ui.preview.askTrees(Month.OCTOBER);
      case "LEAVES", "TREE_WOOD", "TREE_LITTER" -> ui.preview.askTrees(null);
      default -> {
        use(open.group()).ifPresent(PreviewTab::use);
        ui.preview.ask();
      }
    }
    int x = 0;
    int top = EditorScreen.TOP;
    int w = left();
    ui.box(x, top, w, ui.height - top, Look.PANEL);
    int y = ui.scroll("city", x, top + 4, w, ui.bottom() - top - 4);
    String group = "";
    for (Field f : WorldSettings.fields()) {
      if (!group.equals(f.groupTitle())) y = ui.heading(f.groupTitle(), x + 7, y + 7);
      group = f.groupTitle();
      String value = says(f);
      int side = ui.getFont().width(value);
      ui.line(
          x + 6, y, w - 14, ROW - 1, f.equals(open), f.title(),
          () -> {
            open = f;
            ui.scrollBack("setting");
          });
      int color = settings().isChanged(f) ? Look.YELLOW : Look.HINT;
      ui.text(f.title(), x + 13, y + 5, w - 34 - side, Look.TEXT);
      ui.text(value, x + w - 13 - side, y + 5, color);
      y += ROW;
    }
    ui.endScroll(y);
    panel(open);
  }

  private static String says(Field f) {
    var value = settings().value(f);
    return switch (f.kind()) {
      case "toggle" -> value.getAsBoolean() ? "On" : "Off";
      case "tierWidths" -> EditorScreen.count(value.getAsJsonArray().size(), "width");
      case "block" -> Pictures.name(value.getAsString());
      default -> value.getAsString();
    };
  }

  private void panel(Field f) {
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD - 4;
    int top = ui.panel(f.title());
    int start = ui.scroll("setting", x, top, w + 4, ui.bottom() - top);
    int y = ui.lines(f.tip(), x, start, w, Look.QUIET) + 8;
    var value = settings().value(f);
    switch (f.kind()) {
      case "toggle" -> {
        boolean on = value.getAsBoolean();
        int half = (w - 4) / 2;
        ui.button(
            "On", x, y, half, on ? Ui.Style.ON : Ui.Style.PLAIN,
            () -> change(s -> s.set(f, true)));
        ui.button(
            "Off", x + half + 4, y, half, on ? Ui.Style.PLAIN : Ui.Style.ON,
            () -> change(s -> s.set(f, false)));
        y += 26;
      }
      case "select" -> {
        var options = f.options();
        int each = (w + 4) / options.size();
        for (int i = 0; i < options.size(); i++) {
          String option = options.get(i);
          boolean on = option.equals(value.getAsString());
          ui.button(
              option, x + i * each, y, each - 4, on ? Ui.Style.ON : Ui.Style.PLAIN,
              () -> change(s -> s.choose(f, option)));
        }
        y += 26;
      }
      case "color" -> {
        ui.box(x, y, 18, 18, 0xFF000000 | Integer.parseInt(value.getAsString().substring(1), 16));
        ui.field(
            f.title(), x + 22, y, w - 22, value.getAsString(), "", null,
            to -> change(s -> s.set(f, to)));
        y += 26;
      }
      case "block" -> {
        ui.button(
            Pictures.name(value.getAsString()), x, y, w, Ui.Style.PLAIN,
            () -> ui.show(new BlockPicker(ui, to -> change(s -> s.setBlock(f, to)))));
        y += 26;
      }
      case "tierWidths" -> {
        var tiers = value.getAsJsonArray();
        for (int i = 0; i < tiers.size(); i++) {
          int tier = i;
          var step = tiers.get(i).getAsJsonObject();
          int from = step.get("min_descendants").getAsInt();
          String says = from == 0 ? "Smallest folders" : "From " + from + " items";
          double width = step.get("width").getAsDouble();
          y = ui.heading(says, x, y);
          if (tier > 0) {
            ui.text("Items in the folder", x, y, Look.QUIET);
            y = number(says + " start", from, 1, x, y + 11, w, (s, n) -> s.setStart(f, tier, n));
          }
          ui.text("Width", x, y, Look.QUIET);
          y = number(says, width, 4, x, y + 11, w, (s, n) -> s.setWidth(f, tier, n));
        }
        y += 4;
      }
      default ->
          y = number(f.title(), value.getAsDouble(), f.step(), x, y, w, (s, n) -> s.set(f, n)) + 4;
    }
    if (settings().isChanged(f))
      ui.button(
          "Back to the usual", x, y, w, Ui.Style.PLAIN,
          () -> change(s -> s.reset(f)));
    ui.endScroll(y + 24);
  }

  private interface Setter {
    void set(WorldSettings s, double to);
  }

  /** Less, the number, and more. */
  private int number(String says, double now, double step, int x, int y, int w, Setter to) {
    ui.button("-", x, y, 18, Ui.Style.PLAIN, () -> change(s -> to.set(s, now - step)));
    ui.field(
        says, x + 22, y, w - 44, plain(now), "", null,
        typed -> change(s -> to.set(s, Ui.decimal(typed))));
    ui.button("+", x + w - 18, y, 18, Ui.Style.PLAIN, () -> change(s -> to.set(s, now + step)));
    return y + 24;
  }

  private static String plain(double n) {
    return new BigDecimal(n).round(MathContext.DECIMAL32).stripTrailingZeros().toPlainString();
  }

  private void change(Consumer<WorldSettings> by) {
    try {
      EditorMod.city().change(by);
    } catch (IllegalArgumentException e) {
      ui.refused(e.getMessage());
    }
  }
}
