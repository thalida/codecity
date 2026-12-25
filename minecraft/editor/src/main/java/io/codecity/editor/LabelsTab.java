package io.codecity.editor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The pack's one list of labels, and everywhere each of them is used. */
final class LabelsTab extends EditorScreen.Tab {
  /** Where a label is used: the names of layouts, tiles and palettes. */
  private record Uses(List<String> layouts, List<String> tiles, List<String> palettes) {
    String says() {
      String all =
          Stream.of(
                  layouts.isEmpty() ? "" : EditorScreen.count(layouts.size(), "layout"),
                  tiles.isEmpty() ? "" : EditorScreen.count(tiles.size(), "tile"),
                  palettes.isEmpty() ? "" : EditorScreen.count(palettes.size(), "palette"))
              .filter(s -> !s.isEmpty())
              .collect(Collectors.joining(", "));
      return all.isEmpty() ? "Not used yet" : all;
    }

    boolean none() {
      return layouts.isEmpty() && tiles.isEmpty() && palettes.isEmpty();
    }
  }

  private static final int ROW = 20;

  private String open = "";
  private String fresh = "";
  private PackState counted;
  private Map<String, Uses> uses = Map.of();

  LabelsTab(EditorScreen ui) {
    super("Labels", ui);
  }

  @Override
  String hint() {
    return "Labels go on blocks inside tiles, on whole tiles, and on spots in layouts.";
  }

  private Map<String, Uses> uses() {
    PackState now = ui.state();
    if (now == counted) return uses;
    counted = now;
    Map<String, Uses> out = new HashMap<>();
    var draft = ui.draft();
    for (String l : draft.labels())
      out.put(
          l,
          new Uses(
              now.layouts().entrySet().stream()
                  .filter(e -> PackState.uses(e.getValue(), l))
                  .map(Map.Entry::getKey)
                  .toList(),
              now.tiles().entrySet().stream()
                  .filter(e -> e.getValue().uses(l))
                  .map(Map.Entry::getKey)
                  .toList(),
              draft.palettes().stream()
                  .filter(p -> draft.rows(p, io.codecity.core.pack.PackDraft.Rows.LABELS).contains(l))
                  .toList()));
    uses = out;
    return out;
  }

  @Override
  void draw() {
    int x = EditorScreen.RAIL;
    int top = EditorScreen.TOP;
    int w = ui.width - EditorScreen.SIDE - x;
    ui.box(x, top, w, ui.height - top, Look.MIDDLE);
    int button = 64;
    ui.field(
        "New label", x + 8, top + 8, w - 24 - button, fresh, "New label", s -> fresh = s, null);
    ui.button("Add label", x + w - 8 - button, top + 8, button, Ui.Style.GO, this::add);
    List<String> labels = ui.draft().labels();
    if (!labels.contains(open)) open = labels.isEmpty() ? "" : labels.getFirst();
    int y = ui.scroll("all labels", x, top + 32, w, ui.bottom() - top - 32);
    for (String l : labels) {
      boolean on = l.equals(open);
      ui.line(x + 8, y, w - 18, ROW - 1, on, l, () -> open = l);
      ui.box(x + 16, y + 6, 8, 8, ui.color(l));
      ui.text(l, x + 30, y + 6, w / 2 - 30, on ? 0xFFFFFFFF : Look.TEXT);
      ui.text(uses().get(l).says(), x + w / 2, y + 6, w / 2 - 16, Look.QUIET);
      y += ROW;
    }
    ui.endScroll(y);
    if (open.isEmpty()) ui.panel("No labels yet");
    else panel(uses().get(open));
  }

  private void panel(Uses in) {
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    String label = open;
    int y = ui.heading("Name", x, ui.panel(label));
    ui.field(
        "Label name", x, y, w, label, "", null,
        to -> ui.edit(s -> s.renameLabel(label, to), () -> open = to));
    y = ui.heading("Used in", x, y + 26);
    y = ui.scroll("used in", x, y, w + 4, ui.bottom() - 30 - y);
    if (in.none()) ui.text("Nothing yet", x, y + 2, Look.HINT);
    for (String l : in.layouts) y = place(Layout.title(l), "Layout", x, y, w, () -> ui.layouts.show(l));
    for (String p : in.palettes) y = place(p, "Palette", x, y, w, () -> ui.palettes.show(p));
    for (String t : in.tiles)
      y = place(Workshop.title(t), "Tile", x, y, w, () -> ui.tiles.show(t));
    ui.endScroll(y);
    ui.button("Delete", x, ui.bottom() - 24, w, Ui.Style.BAD, () -> delete(label, in));
  }

  private int place(String name, String kind, int x, int y, int w, Runnable go) {
    ui.line(x, y, w - 4, 17, false, name, go);
    int side = ui.getFont().width(kind);
    ui.text(name, x + 7, y + 5, w - 24 - side, Look.TEXT);
    ui.text(kind, x + w - 10 - side, y + 5, Look.HINT);
    return y + 18;
  }

  private void add() {
    String name = fresh.strip();
    ui.edit(
        s -> s.edit(d -> d.addLabel(name)),
        () -> {
          open = name;
          fresh = "";
          ui.type("New label", "");
        });
  }

  private void delete(String label, Uses in) {
    if (in.none()) {
      ui.ask("Delete " + label + "?", "You can undo this.", () -> remove(label, null));
      return;
    }
    List<EditorScreen.Option> options = new ArrayList<>();
    options.add(new EditorScreen.Option("Nothing, just remove it", 0, () -> sure(label, null)));
    List<String> rest = new ArrayList<>(ui.draft().labels());
    rest.remove(label);
    options.addAll(ui.labelOptions(rest, l -> sure(label, l)));
    ui.choose("What takes over from " + label + "?", options);
  }

  private void sure(String label, String instead) {
    ui.ask(
        "Delete " + label + "?",
        (instead == null ? "It comes off everything that uses it. " : instead + " takes over. ")
            + "You can undo this.",
        () -> remove(label, instead));
  }

  private void remove(String label, String instead) {
    ui.edit(s -> s.removeLabel(label, instead));
  }
}
