package io.codecity.editor;

import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.SkyDay;
import io.codecity.core.settings.WorldSettings.Part;
import io.codecity.core.settings.WorldSettings.Setting;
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

  private String open = settings().settings().getFirst().title();
  /** Which value of a table or list is being changed. */
  private int part;

  SettingsTab(EditorScreen ui) {
    super("Settings", ui);
  }

  private static WorldSettings settings() {
    return EditorMod.city().now();
  }

  private Setting opened() {
    return settings().settings().stream()
        .filter(s -> s.title().equals(open))
        .findFirst()
        .orElseThrow();
  }

  private String group() {
    return opened().parts().get(part).field().group();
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
    return switch (group()) {
      case "WATER", "POND", "PLAINS", "WILD", "UNDERSIDE", "FOREST" ->
          "These are for every pack. To see all of what they do, open a city.";
      default -> "These are for every pack. Cities follow them the next time they're opened.";
    };
  }

  /** The time and weather that the open group is about. */
  CityDay.Shown sky() {
    double near = SettingsLoader.skyDay().near();
    return switch (group()) {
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
    switch (group()) {
      case "TREES", "FOREST", "TREE_LIGHT", "FIREFLIES", "ALLAYS", "YOUNG_TREES",
          "SUMMER_TREES" -> ui.preview.askTrees(Month.JULY);
      case "WINTER_TREES" -> ui.preview.askTrees(Month.JANUARY);
      case "SPRING_TREES" -> ui.preview.askTrees(Month.APRIL);
      case "FALL_TREES" -> ui.preview.askTrees(Month.OCTOBER);
      case "LEAVES", "TREE_WOOD", "TREE_LITTER" -> ui.preview.askTrees(null);
      default -> {
        use(group()).ifPresent(PreviewTab::use);
        ui.preview.ask();
      }
    }
    int x = 0;
    int top = EditorScreen.TOP;
    int w = left();
    ui.box(x, top, w, ui.height - top, Look.PANEL);
    int y = ui.scroll("city", x, top + 4, w, ui.bottom() - top - 4);
    String heading = "";
    for (Setting f : settings().settings()) {
      if (!heading.equals(f.heading())) y = ui.heading(f.heading(), x + 7, y + 7);
      heading = f.heading();
      String value =
          f.parts().size() == 1 ? says(f.parts().getFirst()) : Integer.toString(f.parts().size());
      row(
          f.title(), value, settings().isChanged(f), f.title().equals(open), x + 6, y, w - 14,
          () -> {
            open = f.title();
            part = 0;
            ui.scrollBack("setting");
          });
      y += ROW;
    }
    ui.endScroll(y);
    panel(opened());
  }

  /** A name with its value behind it, in yellow once that isn't the usual. */
  private void row(
      String title, String value, boolean changed, boolean on, int x, int y, int w, Runnable then) {
    int side = Math.min(w / 2, ui.getFont().width(value));
    ui.line(x, y, w, ROW - 1, on, title, then);
    ui.text(title, x + 7, y + 5, w - 20 - side, Look.TEXT);
    ui.text(value, x + w - 5 - side, y + 5, side, changed ? Look.YELLOW : Look.HINT);
  }

  private static String says(Part p) {
    var value = settings().value(p.field());
    return switch (p.kind(value)) {
      case "toggle" -> value.getAsBoolean() ? "On" : "Off";
      case "tierWidths" -> EditorScreen.count(value.getAsJsonArray().size(), "width");
      case "block" -> Pictures.name(value.getAsString());
      case "number" -> plain(value.getAsDouble());
      default -> value.getAsString();
    };
  }

  private void panel(Setting s) {
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD - 4;
    int top = ui.panel(s.title());
    int start = ui.scroll("setting", x, top, w + 4, ui.bottom() - top);
    int y = ui.lines(s.tip(), x, start, w, Look.QUIET) + 8;
    if (s.parts().size() == 1) y = control(s.parts().getFirst(), x, y, w);
    else {
      String table = "";
      for (int i = 0; i < s.parts().size(); i++) {
        int at = i;
        Part p = s.parts().get(i);
        if (!table.equals(p.row())) y = ui.heading(p.row(), x, y + 7);
        table = p.row();
        row(
            p.title(), says(p), settings().isChanged(p.field()), i == part, x, y, w,
            () -> part = at);
        y += ROW;
        if (i == part) y = control(p, x, y + 3, w) + 3;
      }
    }
    ui.endScroll(y + 24);
  }

  /** What one value is changed with. Gives back where it ends. */
  private int control(Part p, int x, int y, int w) {
    var f = p.field();
    var value = settings().value(f);
    String id = f.group() + " " + f.key();
    switch (p.kind(value)) {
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
        var options = p.options();
        int widest = options.stream().mapToInt(ui.getFont()::width).max().orElseThrow();
        int across = Math.clamp((w + 4) / (widest + 14), 1, options.size());
        int each = (w + 4) / across;
        for (int i = 0; i < options.size(); i++) {
          String option = options.get(i);
          boolean on = option.equals(value.getAsString());
          ui.button(
              option, x + i % across * each, y + i / across * 22, each - 4, on ? Ui.Style.ON : Ui.Style.PLAIN,
              () -> change(s -> s.choose(f, option)));
        }
        y += (options.size() + across - 1) / across * 22 + 4;
      }
      case "color" -> {
        ui.box(x, y, 18, 18, 0xFF000000 | Integer.parseInt(value.getAsString().substring(1), 16));
        ui.field(
            id, x + 22, y, w - 22, value.getAsString(), "", null,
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
          y = number(id, value.getAsDouble(), p.step(), x, y, w, (s, n) -> s.set(f, n)) + 4;
    }
    if (!settings().isChanged(f)) return y;
    ui.button(
        "Back to the usual", x, y, w, Ui.Style.PLAIN,
        () -> change(s -> s.reset(f)));
    return y + 22;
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
