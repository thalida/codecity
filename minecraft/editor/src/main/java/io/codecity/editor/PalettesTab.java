package io.codecity.editor;

import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.PackDraft.Choice;
import io.codecity.core.pack.PackDraft.Rows;
import io.codecity.core.pack.PackDraft.Stage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** What each label turns into in each palette, as buildings age. */
final class PalettesTab extends EditorScreen.Tab {
  private static final int CELL = 24;
  private static final int NAMES = 100;
  private static final Map<Stage, String> SAYS =
      Map.of(Stage.NEW, "New", Stage.WORN, "Worn", Stage.GROWN, "Grown over", Stage.GONE, "Gone");
  private static final Map<Stage, String> WHEN =
      Map.of(
          Stage.NEW, "empty: as drawn", Stage.WORN, "what it wears into", Stage.GROWN, "with moss",
          Stage.GONE, "what is left");
  private static final Map<Rows, String> PAGES = new LinkedHashMap<>();

  static {
    PAGES.put(Rows.LABELS, "Blocks");
    PAGES.put(Rows.WALLS, "Wall colors");
    PAGES.put(Rows.WINDOWS, "Window colors");
    PAGES.put(Rows.LIGHTS, "Window light");
  }

  /** One block in the table. */
  private record Cell(Rows rows, String row, Stage stage, int index) {}

  private String open = "";
  private Rows page = Rows.LABELS;
  private Cell picked;

  PalettesTab(EditorScreen ui) {
    super("Palettes", ui);
  }

  void show(String palette) {
    open = palette;
    picked = null;
    ui.go(this);
  }

  @Override
  String hint() {
    return "Click a block to change it, or + to add one. An empty age keeps the blocks from before.";
  }

  private void edit(Consumer<PackDraft> change) {
    ui.edit(s -> s.edit(change));
  }

  @Override
  void draw() {
    PackDraft d = ui.draft();
    List<String> all = d.palettes();
    if (!all.contains(open)) show(all.isEmpty() ? "" : all.getFirst());
    int x = EditorScreen.RAIL;
    int top = EditorScreen.TOP;
    ui.box(x, top, EditorScreen.LIST, ui.height - top, Look.PANEL);
    ui.button("Add palette", x + 6, top + 6, EditorScreen.LIST - 12, Ui.Style.GO, this::add);
    int y = ui.scroll("palettes", x, top + 30, EditorScreen.LIST, ui.bottom() - top - 30);
    for (String p : all) {
      ui.line(x + 6, y, EditorScreen.LIST - 18, 19, p.equals(open), p, () -> show(p));
      ui.text(
          Workshop.title(p), x + 14, y + 6, EditorScreen.LIST - 32,
          p.equals(open) ? 0xFFFFFFFF : Look.TEXT);
      y += 20;
    }
    ui.endScroll(y);
    x = ui.middle();
    ui.box(x, top, ui.width - EditorScreen.SIDE - x, ui.height - top, Look.MIDDLE);
    if (open.isEmpty()) {
      ui.panel("No palettes yet");
      return;
    }
    table(d, x + 8, top + 6, ui.width - EditorScreen.SIDE - x - 16);
    if (picked != null && picked.index < choices(d).size()) block(d);
    else palette(d);
  }

  private void add() {
    String name = EditorScreen.free("New palette", ui.draft().palettes());
    ui.edit(s -> s.edit(d -> d.addPalette(name)), () -> show(name));
  }

  private void table(PackDraft d, int x, int y, int w) {
    int at = x;
    for (var p : PAGES.entrySet()) {
      int wide = ui.getFont().width(p.getValue()) + 16;
      boolean on = p.getKey() == page;
      ui.text(p.getValue(), at + 8, y + 5, on ? 0xFFFFFFFF : Look.QUIET);
      if (on) ui.box(at, y + 17, wide, 2, Look.YELLOW);
      ui.spot(
          at, y, wide, 19, p.getValue(),
          () -> {
            page = p.getKey();
            picked = null;
            ui.scrollBack("table");
          });
      at += wide;
    }
    ui.box(x, y + 19, w, 1, Look.LINE);
    y += 26;
    List<Stage> stages = List.of(Stage.values());
    int each = (w - NAMES - 26) / stages.size();
    ui.text(page == Rows.LABELS ? "Label" : "File color", x, y, Look.TEXT);
    for (Stage a : stages) {
      int cx = x + NAMES + a.ordinal() * each;
      ui.text(SAYS.get(a), cx, y, Look.TEXT);
      ui.text(WHEN.get(a), cx, y + 10, Look.HINT);
    }
    y += 24;
    y = ui.scroll("table", x, y, w + 4, ui.bottom() - y);
    for (String row : d.rows(open, page)) y = row(d, row, x, y, w, stages, each);
    if (page == Rows.LABELS) y = under(d, x, y, w);
    else {
      if (page == Rows.WALLS)
        y = ui.lines(
            "A color left empty uses its own concrete and terracotta.", x, y + 6, w,
            Look.HINT);
      if (page == Rows.LIGHTS)
        y = ui.lines(
            "A color left empty uses the blocks of the \"window light\" label.", x, y + 6, w,
            Look.HINT);
      ui.button(
          "Use these for every palette", x, y + 6, 160, Ui.Style.PLAIN,
          () -> {
            String from = open;
            Rows rows = page;
            edit(n -> n.copyToEveryPalette(from, rows));
          });
      y += 30;
    }
    ui.endScroll(y);
  }

  private int row(PackDraft d, String row, int x, int y, int w, List<Stage> stages, int each) {
    int fit = Math.max(1, (each - 4) / CELL);
    int tall = 1;
    for (Stage a : stages)
      tall = Math.max(tall, (d.blocks(open, page, row, a).size() + fit) / fit);
    int h = tall * 32 + 4;
    ui.box(x, y + h - 1, w, 1, Look.LINE);
    if (page == Rows.LABELS) {
      ui.line(x, y + 7, NAMES - 8, 18, false, row, () -> swap(row));
      ui.box(x + 5, y + 12, 7, 7, ui.color(row));
      ui.text(row, x + 16, y + 12, NAMES - 36, Look.TEXT);
      ui.text("\u25be", x + NAMES - 17, y + 12, Look.QUIET);
      ui.button(
          "\u00d7", x + w - 20, y + 7, 18, Ui.Style.PLAIN,
          () -> {
            String in = open;
            picked = null;
            edit(n -> n.removeRow(in, row));
          });
    } else {
      Pictures.block(ui.g, Pictures.block(row + "_concrete"), x, y + 8);
      ui.text(row.replace('_', ' '), x + 20, y + 12, NAMES - 26, Look.TEXT);
    }
    for (Stage a : stages) {
      List<Choice> blocks = d.blocks(open, page, row, a);
      for (int b = 0; b <= blocks.size(); b++) {
        int cx = x + NAMES + a.ordinal() * each + b % fit * CELL;
        int cy = y + 4 + b / fit * 32;
        if (b < blocks.size()) one(new Cell(page, row, a, b), blocks, cx, cy);
        else plus(new Cell(page, row, a, b), cx, cy);
      }
    }
    return y + h;
  }

  private void one(Cell c, List<Choice> blocks, int x, int y) {
    Choice choice = blocks.get(c.index);
    boolean on = c.equals(picked);
    ui.box(x, y, 20, 20, on ? Look.YELLOW : ui.hovers(x, y, 20, 20) ? Look.BAR : Look.ROW);
    Pictures.block(ui.g, Pictures.block(choice.block()), x + 2, y + 2);
    String name = Pictures.name(choice.block());
    ui.tip(name, x, y, 20, 20);
    ui.spot(x, y, 20, 20, name, () -> picked = on ? null : c);
    if (blocks.size() == 1) return;
    String percent = choice.percent() + "%";
    ui.text(percent, x + 10 - ui.getFont().width(percent) / 2, y + 21, Look.QUIET);
  }

  private void plus(Cell c, int x, int y) {
    ui.g.outline(x, y, 20, 20, ui.hovers(x, y, 20, 20) ? 0xFFFFFFFF : Look.BAR);
    ui.text("+", x + 7, y + 6, Look.TEXT);
    ui.spot(
        x, y, 20, 20, "Add to " + c.row + ", " + SAYS.get(c.stage).toLowerCase(Locale.ROOT),
        () -> ui.show(new BlockPicker(ui, b -> choices(c, old -> PackDraft.with(old, b)))));
  }

  private int under(PackDraft d, int x, int y, int w) {
    List<String> unused = d.unusedLabels(open);
    String in = open;
    ui.button(
        "Add a row", x, y + 6, 80, unused.isEmpty() ? Ui.Style.OFF : Ui.Style.GO,
        () ->
            ui.choose(
                "Add a row for", ui.labelOptions(unused, l -> edit(n -> n.addRow(in, l)))));
    return y + 30;
  }

  private void swap(String row) {
    String in = open;
    picked = null;
    ui.choose(
        "Use these blocks for",
        ui.labelOptions(
            ui.draft().unusedLabels(open), l -> edit(n -> n.switchRow(in, row, l))));
  }

  private List<Choice> choices(PackDraft d) {
    return d.rows(open, picked.rows).contains(picked.row)
        ? d.blocks(open, picked.rows, picked.row, picked.stage)
        : List.of();
  }

  private void choices(Cell c, UnaryOperator<List<Choice>> by) {
    String in = open;
    edit(
        d ->
            d.setBlocks(
                in, c.rows, c.row, c.stage, by.apply(d.blocks(in, c.rows, c.row, c.stage))));
  }

  private static List<Choice> with(List<Choice> old, int index, String block) {
    List<Choice> next = new ArrayList<>(old);
    next.set(index, new Choice(block, old.get(index).percent()));
    return next;
  }

  private void block(PackDraft d) {
    Cell c = picked;
    List<Choice> all = choices(d);
    Choice now = all.get(c.index);
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    int y = ui.panel("");
    Pictures.block(ui.g, Pictures.block(now.block()), x, EditorScreen.TOP + 7);
    ui.text(Pictures.name(now.block()), x + 21, EditorScreen.TOP + 6, w - 21, 0xFFFFFFFF);
    ui.text(
        c.row.replace('_', ' ') + ", " + SAYS.get(c.stage).toLowerCase(Locale.ROOT), x + 21, EditorScreen.TOP + 17, w - 21,
        Look.QUIET);
    y += 8;
    if (all.size() > 1) {
      y = ui.heading("Percent", x, y);
      ui.field(
          "Percent", x, y, w, String.valueOf(now.percent()), "", null,
          s -> {
            int to = Ui.number(s);
            choices(c, old -> PackDraft.withPercent(old, c.index, to));
          });
      y = ui.lines("The others share the rest.", x, y + 22, w, Look.HINT) + 8;
    }
    if (c.rows == Rows.LABELS) {
      y = ui.heading("Patch size for " + c.row, x, y);
      String in = open;
      ui.field(
          "Label patch size", x, y, w, d.patch(in, c.row).map(String::valueOf).orElse(""),
          String.valueOf(d.patch(in)), null,
          s -> {
            Optional<Integer> to =
                s.isBlank() ? Optional.empty() : Optional.of(Ui.number(s));
            edit(n -> n.setPatch(in, c.row, to));
          });
      y = ui.lines(
          "1 is each on its own. Empty goes by the palette.",
          x, y + 22, w, Look.HINT) + 8;
      boolean goes = d.all(in, c.rows, c.row);
      ui.button(
          "All of it goes", x, y, w, goes ? Ui.Style.ON : Ui.Style.PLAIN,
          () -> edit(n -> n.setAll(in, c.rows, c.row, !goes)));
      y = ui.lines(
          "None of it is left on a ruin. Else only as much goes as ruins lose. Where all its blocks"
              + " shine, it gets darker from one to the next.",
          x, y + 22, w, Look.HINT) + 8;
    }
    if (Pictures.isLight(now.block())) {
      y = ui.heading("Brightness", x, y);
      int bright = Pictures.brightness(now.block());
      ui.field(
          "Brightness", x, y, w, String.valueOf(bright), "", null,
          s -> {
            String to = now.block().split("\\[")[0] + "[level=" + Math.clamp(Ui.number(s), 0, 15) + "]";
            choices(c, old -> with(old, c.index, to));
          });
      y = ui.lines("How much light it gives, from 0 to 15.", x, y + 22, w, Look.HINT) + 8;
    }
    ui.button(
        "Change block", x, y, w, Ui.Style.PLAIN,
        () ->
            ui.show(
                new BlockPicker(
                    ui,
                    b -> choices(c, old -> with(old, c.index, b)))));
    ui.button(
        "Remove", x, y + 22, w, Ui.Style.BAD,
        () -> {
          picked = null;
          choices(c, old -> PackDraft.without(old, c.index));
        });
    ui.button("Done", x, y + 44, w, Ui.Style.PLAIN, () -> picked = null);
  }

  private int often(PackDraft d, String name, int x, int top, int w) {
    int y = ui.heading("Frequency", x, top + 26);
    ui.field(
        "Frequency", x, y, w, String.valueOf(d.frequency(name)), "", null,
        s -> {
          int to = Ui.number(s);
          edit(n -> n.setFrequency(name, to));
        });
    return ui.lines(share(d.share(name)), x, y + 22, w, Look.HINT);
  }

  private void patch(PackDraft d, String name, int x, int top, int w) {
    int y = ui.heading("Patch size", x, top + 8);
    ui.field(
        "Patch size", x, y, w, String.valueOf(d.patch(name)), "", null,
        s -> {
          int to = Ui.number(s);
          edit(n -> n.setPatch(name, to));
        });
    ui.lines("Blocks this close change together. 1 is each on its own.", x, y + 22, w, Look.HINT);
  }

  private void palette(PackDraft d) {
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    String name = open;
    int y = ui.heading("Name", x, ui.panel("Palette"));
    ui.field(
        "Palette name", x, y, w, name, "", null,
        to -> ui.edit(s -> s.edit(n -> n.renamePalette(name, to)), () -> show(to)));
    boolean next = d.next().equals(Optional.of(name));
    if (!next) y = often(d, name, x, y, w);
    y = ui.heading("Next style", x, next ? y + 26 : y + 8);
    ui.button(
        next ? "What parts turn into" : "A usual palette", x, y, w, Ui.Style.PLAIN,
        () -> edit(n -> n.setNext(name, !next)));
    y = ui.lines(
        "One palette can say what parts turn into on the way to the next style. No building is made"
            + " of it. The farther a file is, the more of its labels are used, from the top. What a building doesn't have is skipped.",
        x, y + 24, w, Look.HINT);
    if (!next) patch(d, name, x, y, w);
    ui.copyDelete(
        ui.bottom() - 24,
        () -> {
          String copy = EditorScreen.free(name + " copy", d.palettes());
          ui.edit(s -> s.edit(n -> n.copyPalette(name, copy)), () -> show(copy));
        },
        () ->
            ui.ask(
                "Delete " + name + "?", "You can undo this.",
                () -> edit(n -> n.removePalette(name))));
  }

  private static String share(double share) {
    if (share == 0) return "Never used.";
    if (share == 1) return "Every building.";
    return "About " + Math.max(1, Math.round(100 * share)) + " in 100 buildings.";
  }

  @Override
  void escape() {
    if (picked == null) super.escape();
    picked = null;
  }
}
