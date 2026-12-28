package io.codecity.editor;

import io.codecity.core.pack.Air;
import io.codecity.core.pack.PackDraft;
import io.codecity.mod.pack.AirNames;
import java.util.ArrayList;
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
    String light = "Light the real builds of this era are mostly shown in";
    y = ui.lines(light, x, y + 26, w, Look.QUIET) + 3;
    ui.dayOrNight(x, y, w, d.atNight(), night -> ui.edit(p -> p.edit(q -> q.setAtNight(night))));
    air(d.air(), x, y + 28, w);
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

  /** A line for each kind of particle and an empty one to add another, then the music. */
  private void air(Air air, int x, int top, int w) {
    int y = ui.lines("Particles on its streets, how many when new and when old", x, top, w, Look.QUIET) + 3;
    int many = 34;
    for (int i = 0; i <= air.drifts().size(); i++) {
      int at = i;
      Air.Drift d = i < air.drifts().size() ? air.drifts().get(i) : new Air.Drift("", 1, 1);
      ui.field(
          "Particle " + (i + 1), x, y, w - 2 * many - 8, d.particle(), "add one, like end_rod", null,
          s -> drift(at, new Air.Drift(s.strip(), d.fresh(), d.old())));
      if (!d.particle().isEmpty()) {
        ui.field(
            "New streets' particle " + (i + 1), x + w - 2 * many - 4, y, many, amount(d.fresh()),
            "", null, s -> drift(at, new Air.Drift(d.particle(), Ui.decimal(s), d.old())));
        ui.field(
            "Old streets' particle " + (i + 1), x + w - many, y, many, amount(d.old()), "", null,
            s -> drift(at, new Air.Drift(d.particle(), d.fresh(), Ui.decimal(s))));
      }
      y += 24;
    }
    y = ui.lines("Music on its streets", x, y + 2, w, Look.QUIET) + 3;
    ui.field(
        "Music", x, y, w, air.music(), "the game's own pick", null,
        s -> {
          if (!s.isBlank()) AirNames.music(s.strip());
          setAir(new Air(ui.draft().air().drifts(), s.strip()));
        });
  }

  /** One without a name goes. */
  private void drift(int at, Air.Drift d) {
    Air air = ui.draft().air();
    List<Air.Drift> all = new ArrayList<>(air.drifts());
    if (at < all.size()) all.remove(at);
    if (!d.particle().isEmpty()) {
      AirNames.particle(d.particle());
      all.add(Math.min(at, all.size()), d);
    }
    setAir(new Air(all, air.music()));
  }

  private void setAir(Air air) {
    if (!air.equals(ui.draft().air())) ui.edit(s -> s.edit(d -> d.setAir(air)));
  }

  private static String amount(double n) {
    return n == Math.rint(n) ? "" + (long) n : "" + n;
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
