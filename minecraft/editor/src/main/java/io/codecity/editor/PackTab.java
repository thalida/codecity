package io.codecity.editor;

import io.codecity.core.pack.Badge;
import io.codecity.core.pack.Air;
import io.codecity.core.pack.PackDraft;
import io.codecity.mod.pack.AirNames;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
    int top = ui.panel("About this pack");
    int y = ui.heading("Name", x, ui.scroll("about", x, top, w + 4, ui.bottom() - 30 - top));
    ui.field(
        "Pack name", x, y, w, d.name(), "", null, to -> ui.edit(s -> s.edit(n -> n.rename(to))));
    y = ui.lines("Icon next to its name on cards", x, y + 26, w, Look.QUIET) + 3;
    ui.field(
        "Card icon", x, y, w, d.badge(0).icon(), "none, like minecraft:lantern", null,
        s -> {
          if (!s.isBlank()) AirNames.item(s.strip());
          ui.edit(p -> p.edit(q -> q.setIcon(s)));
        });
    y = ui.lines("Color of its mark on cards", x, y + 26, w, Look.QUIET) + 3;
    ui.field(
        "Card color", x, y, w, d.badge(0).color(), "that of the bar, #d0504a", null,
        s -> {
          Badge as = new Badge(d.name(), "", s.strip(), 0);
          ui.edit(p -> p.edit(q -> q.setColor(as.color())));
        });
    y = ui.lines("Its era's place, where 1 is the oldest", x, y + 26, w, Look.QUIET) + 3;
    int half = (w - 20) / 2;
    ui.field(
        "Era", x, y, half, d.era().map(String::valueOf).orElse(""), "not used", null,
        s -> ui.edit(p -> p.edit(q -> q.setEra(optional(s)))));
    y = ui.lines(
        "Packs with the same number share an era. How many edit weeks each takes is worked out from"
            + " Weeks to the last era in the settings.", x, y + 24, w, Look.HINT);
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
    ui.endScroll(air(d.air(), x, y + 28, w));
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

  /** Its particles, music and what answers whoever walks by. Gives back where it ends. */
  private int air(Air air, int x, int top, int w) {
    String drifts = "Particles on its streets. Under each, how many when new and when old";
    int y = ui.lines(drifts, x, top, w, Look.QUIET) + 3;
    int half = (w - 4) / 2;
    for (int i = 0; i <= air.drifts().size(); i++) {
      int at = i;
      Air.Drift d = i < air.drifts().size() ? air.drifts().get(i) : new Air.Drift("", 1, 1);
      ui.field(
          "Particle " + (i + 1), x, y, w, d.particle(), "add one, like end_rod", null,
          s -> drift(at, new Air.Drift(s.strip(), d.fresh(), d.old())));
      y += 22;
      if (!d.particle().isEmpty()) {
        ui.field(
            "New streets' particle " + (i + 1), x, y, half, amount(d.fresh()),
            "none", null, s -> drift(at, new Air.Drift(d.particle(), Ui.decimal(s), d.old())));
        ui.field(
            "Old streets' particle " + (i + 1), x + half + 4, y, half, amount(d.old()),
            "none", null,
            s -> drift(at, new Air.Drift(d.particle(), d.fresh(), Ui.decimal(s))));
        y += 28;
      }
    }
    y = ui.lines("Music on its streets", x, y + 2, w, Look.QUIET) + 3;
    ui.field(
        "Music", x, y, w, air.music(), "the game's own pick", null,
        s -> {
          if (!s.isBlank()) AirNames.sound(s.strip());
          Air now = ui.draft().air();
          setAir(new Air(now.drifts(), s.strip(), now.light(), now.touches(), now.arrival()));
        });
    y = ui.lines("Color of its lamps' light", x, y + 26, w, Look.QUIET) + 3;
    ui.field(
        "Lamp light", x, y, w, air.light(), "the game's own, #ffd88c", null,
        s -> {
          Air now = ui.draft().air();
          setAir(new Air(now.drifts(), now.music(), s.strip(), now.touches(), now.arrival()));
        });
    String answers = "Blocks that answer as you walk by, their sound and particle";
    y = ui.lines(answers, x, y + 26, w, Look.QUIET) + 3;
    for (int i = 0; i <= air.touches().size(); i++) {
      int at = i;
      Air.Touch t = i < air.touches().size() ? air.touches().get(i) : new Air.Touch("", "", "", 1);
      ui.field(
          "Answering blocks " + (i + 1), x, y, w, t.blocks(), "add some, like amethyst_cluster",
          null, s -> touch(at, new Air.Touch(s.strip(), t.sound(), t.particle(), t.loud())));
      y += 22;
      if (t.blocks().isEmpty()) continue;
      ui.field(
          "Answering sound " + (i + 1), x, y, half, t.sound(), "no sound", null,
          s -> touch(at, new Air.Touch(t.blocks(), s.strip(), t.particle(), t.loud())));
      ui.field(
          "Answering particle " + (i + 1), x + half + 4, y, half, t.particle(), "no particle", null,
          s -> touch(at, new Air.Touch(t.blocks(), t.sound(), s.strip(), t.loud())));
      y += 22;
      ui.field(
          "Answering loudness " + (i + 1), x, y, half, amount(t.loud()), "how loud, 0 to 1", null,
          s -> touch(at, new Air.Touch(t.blocks(), t.sound(), t.particle(), Ui.decimal(s))));
      y += 28;
    }
    return arrival(air.arrival(), x, y, w);
  }

  /** What plays on the way in under an arch. */
  private int arrival(Air.Arrival a, int x, int top, int w) {
    String says = "Sound of going in under an arch. Then its notes, from -12 to 12, and 0 as it is";
    int y = ui.lines(says, x, top + 2, w, Look.QUIET) + 3;
    ui.field(
        "Arch sound", x, y, w, a.sound(), "none, or one like block.note_block.bell", null,
        s -> {
          if (!s.isBlank()) AirNames.sound(s.strip());
          arrive(new Air.Arrival(s.strip(), a.notes(), a.apart(), a.fades(), a.loud()));
        });
    y += 22;
    if (a.sound().isEmpty()) return y;
    String notes = a.notes().stream().map(String::valueOf).collect(Collectors.joining(", "));
    ui.field(
        "Arch notes", x, y, w, notes, "notes, like 0, 4, 7", null,
        s -> {
          List<Integer> all = Stream.of(s.split(",")).map(n -> whole(n.strip())).toList();
          arrive(new Air.Arrival(a.sound(), all, a.apart(), a.fades(), a.loud()));
        });
    String how = "Seconds between notes, how loud each is next to the last, and the first one's";
    y = ui.lines(how, x, y + 26, w, Look.QUIET) + 3;
    int third = (w - 8) / 3;
    ui.field(
        "Seconds between notes", x, y, third, amount(a.apart()), "0.2", null,
        s -> arrive(new Air.Arrival(a.sound(), a.notes(), Ui.decimal(s), a.fades(), a.loud())));
    ui.field(
        "Notes fade by", x + third + 4, y, third, amount(a.fades()), "1", null,
        s -> arrive(new Air.Arrival(a.sound(), a.notes(), a.apart(), Ui.decimal(s), a.loud())));
    ui.field(
        "Arch loudness", x + 2 * (third + 4), y, third, amount(a.loud()), "0.5", null,
        s -> arrive(new Air.Arrival(a.sound(), a.notes(), a.apart(), a.fades(), Ui.decimal(s))));
    return y + 28;
  }

  /** Unlike most numbers here, a note can be below 0. */
  private static int whole(String s) {
    double n = Ui.decimal(s);
    if (n != Math.rint(n)) throw new IllegalArgumentException("notes are whole numbers");
    return (int) n;
  }

  private void arrive(Air.Arrival a) {
    Air air = ui.draft().air();
    setAir(new Air(air.drifts(), air.music(), air.light(), air.touches(), a));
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
    setAir(new Air(all, air.music(), air.light(), air.touches(), air.arrival()));
  }

  /** One without blocks goes. */
  private void touch(int at, Air.Touch t) {
    Air air = ui.draft().air();
    List<Air.Touch> all = new ArrayList<>(air.touches());
    if (at < all.size()) all.remove(at);
    if (!t.blocks().isEmpty()) {
      AirNames.blocks(t.blocks());
      if (!t.sound().isEmpty()) AirNames.sound(t.sound());
      if (!t.particle().isEmpty()) AirNames.particle(t.particle());
      all.add(Math.min(at, all.size()), t);
    }
    setAir(new Air(air.drifts(), air.music(), air.light(), all, air.arrival()));
  }

  private void setAir(Air air) {
    if (!air.equals(ui.draft().air())) ui.edit(s -> s.edit(d -> d.setAir(air)));
  }

  private static String amount(double n) {
    return n == Math.rint(n) ? "" + (long) n : "" + n;
  }

  private static Optional<Integer> optional(String s) {
    return s.isBlank() ? Optional.empty() : Optional.of(Ui.number(s));
  }

  private void beside(String s) {
    var most = optional(s);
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
