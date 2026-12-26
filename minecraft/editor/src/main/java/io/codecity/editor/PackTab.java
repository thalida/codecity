package io.codecity.editor;

import io.codecity.core.pack.PackDraft;
import java.util.List;
import java.util.Optional;

/** What the whole pack has in common, beside one of its buildings. */
final class PackTab extends EditorScreen.Tab {
  PackTab(EditorScreen ui) {
    super("About", ui);
  }

  @Override
  int left() {
    return EditorScreen.RAIL;
  }

  @Override
  WorldView world() {
    return ui.preview.world();
  }

  @Override
  String hint() {
    PackState s = ui.state();
    return EditorScreen.count(s.buildings().size(), "building") + " and "
        + EditorScreen.count(ui.draft().palettes().size(), "palette") + " in this pack.";
  }

  @Override
  void draw() {
    ui.preview.ask();
    if (world() == null) {
      int x = ui.middle();
      ui.box(x, EditorScreen.TOP, ui.width - x, ui.height, Look.MIDDLE);
      ui.text("No buildings yet. Add one in Buildings.", x + 16, EditorScreen.TOP + 16, Look.TEXT);
    }
    panel(ui.draft());
  }

  private void panel(PackDraft d) {
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    int y = ui.heading("Name", x, ui.panel("About this pack"));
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
        "A building that leaves more is skipped, unless nothing fits better.", x, y + 24, w,
        Look.HINT);
    y = ui.lines("Blocks kept free on each side for the yard", x, y + 6, w, Look.QUIET) + 3;
    ui.field(
        "Free blocks", x, y, half, d.leastAround() == 0 ? "" : "" + d.leastAround(), "0", null,
        s -> ui.edit(p -> p.edit(q -> q.setLeastAround(s.isBlank() ? 0 : Ui.number(s)))));
    String light = "Light the real builds of this era are mostly shown in";
    y = ui.lines(light, x, y + 26, w, Look.QUIET) + 3;
    ui.dayOrNight(x, y, w, d.atNight(), night -> ui.edit(p -> p.edit(q -> q.setAtNight(night))));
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

  void add() {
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
          ui.then(
              () -> {
                ui.use(id);
                ui.go(this);
              });
        });
  }
}
