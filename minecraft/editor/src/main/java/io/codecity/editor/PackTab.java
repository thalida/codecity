package io.codecity.editor;

import io.codecity.core.pack.PackDraft;
import java.util.List;
import java.util.Optional;

/** The pack being edited, the others in the project, and new ones. */
final class PackTab extends EditorScreen.Tab {
  private static final int ROW = 30;

  PackTab(EditorScreen ui) {
    super("Pack", ui);
  }

  @Override
  String hint() {
    return "Click a pack to open it. Save pack writes your changes to CodeCity's files.";
  }

  @Override
  void draw() {
    int x = EditorScreen.RAIL;
    int top = EditorScreen.TOP;
    int w = ui.width - EditorScreen.SIDE - x;
    ui.box(x, top, w, ui.height - top, Look.MIDDLE);
    ui.text("CodeCity's packs", x + 8, top + 10, 0xFFFFFFFF);
    ui.button("New pack", x + w - 88, top + 5, 80, Ui.Style.GO, this::add);
    int y = ui.scroll("packs", x, top + 30, w, ui.bottom() - top - 30);
    var all = EditorScreen.shown().packs();
    for (var e : all.entrySet()) {
      PackDraft d = e.getValue().draft();
      boolean on = e.getKey().equals(ui.packId());
      ui.line(x + 8, y, w - 18, ROW - 2, on, d.name(), () -> ui.use(e.getKey()));
      ui.text(d.name(), x + 18, y + 5, w - 40, on ? 0xFFFFFFFF : Look.TEXT);
      ui.text(says(e.getValue(), d), x + 18, y + 16, w - 40, Look.QUIET);
      y += ROW;
    }
    ui.endScroll(y);
    panel(ui.draft());
  }

  private static String says(PackState s, PackDraft d) {
    String ages =
        d.ages().map(a -> "File ages " + a.from() + " to " + a.to()).orElse("No file ages yet");
    return ages + ", " + EditorScreen.count(s.buildings().size(), "building") + ", "
        + EditorScreen.count(d.palettes().size(), "palette");
  }

  private void panel(PackDraft d) {
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    int y = ui.heading("Name", x, ui.panel("Pack"));
    ui.field(
        "Pack name", x, y, w, d.name(), "", null, to -> ui.edit(s -> s.edit(n -> n.rename(to))));
    y = ui.lines("File ages, from 0 (brand new) to 100 (oldest)", x, y + 26, w, Look.QUIET) + 3;
    int half = (w - 20) / 2;
    int from = d.ages().map(PackDraft.Ages::from).orElse(0);
    int to = d.ages().map(PackDraft.Ages::to).orElse(100);
    boolean set = d.ages().isPresent();
    ui.field(
        "Youngest file age", x, y, half, set ? "" + from : "", "0", null,
        s -> ages(Ui.number(s), to));
    ui.text("to", x + half + 6, y + 5, Look.QUIET);
    ui.field(
        "Oldest file age", x + half + 20, y, half, set ? "" + to : "", "100", null,
        s -> ages(from, Ui.number(s)));
    y = ui.lines("Most empty blocks beside a building", x, y + 26, w, Look.QUIET) + 3;
    ui.field(
        "Empty blocks", x, y, half, d.mostBeside().map(String::valueOf).orElse(""), "any", null,
        this::beside);
    y = ui.lines(
        "A building that leaves more is skipped, unless nothing fits better.", x, y + 24, w, Look.HINT);
    y = ui.lines("Blocks kept free on each side for the yard", x, y + 6, w, Look.QUIET) + 3;
    ui.field(
        "Free blocks", x, y, half, d.leastAround() == 0 ? "" : "" + d.leastAround(), "0", null,
        s -> ui.edit(p -> p.edit(q -> q.setLeastAround(s.isBlank() ? 0 : Ui.number(s)))));
    ui.copyDelete(
        ui.bottom() - 24, () -> copy(d),
        () ->
            ui.ask(
                "Delete " + d.name() + "?",
                "This deletes its files from the project too. Undo can't bring them back.",
                () -> {
                  String gone = ui.packId();
                  ui.onServer(s -> s.removePack(gone));
                }));
  }

  private void ages(int from, int to) {
    ui.edit(s -> s.edit(d -> d.setAges(from, to)));
  }

  private void beside(String s) {
    var most = s.isBlank() ? Optional.<Integer>empty() : Optional.of(Ui.number(s));
    ui.edit(p -> p.edit(d -> d.setMostBeside(most)));
  }

  private void add() {
    make(new PackState(java.util.Map.of(), PackDraft.create("x").write()), "New pack");
  }

  private void copy(PackDraft d) {
    make(ui.state(), d.name() + " copy");
  }

  private void make(PackState like, String name) {
    List<String> used =
        EditorScreen.shown().packs().values().stream().map(s -> s.draft().name()).toList();
    String own = EditorScreen.free(name, used);
    PackState pack = like.edit(d -> d.rename(own));
    ui.onServer(
        w -> {
          String id = w.addPack(pack);
          ui.then(() -> ui.use(id));
        });
  }
}
