package io.codecity.editor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/** Floor plans on a grid: what stands on each square, and which tiles can go there. */
final class LayoutsTab extends EditorScreen.Tab {
  private static final int NEW_SIZE = 9;
  private static final int REPEAT = 11;
  private static final String MAIN = "main";
  private static final String[] LEVELS = {"", "ground", "middle", "top"};
  private static final String[] LEVEL_NAMES = {"Whole building", "Ground", "Middle", "Top"};
  private static final int[] PARTS = {
    0xFFB98A4E, 0xFF6F8FB5, 0xFF9A78B0, 0xFF7FA06A, 0xFFB56F6F, 0xFF8C8C8C
  };
  private static final int PLOT = 0xFF4C6B3A;

  private String open = "";
  private String revealed = "";
  private int floor = 1;
  private final Set<BlockPos> picked = new LinkedHashSet<>();
  private BlockPos first;
  private PackState readFrom;
  private Layout layout;

  LayoutsTab(EditorScreen ui) {
    super("Layouts", ui);
  }

  void show(String name) {
    open = name;
    floor = 1;
    readFrom = null;
    picked.clear();
    ui.go(this);
  }

  @Override
  String hint() {
    return "Click a square to change it, and again to let go. Shift-click picks everything between. "
        + "The street is at the bottom.";
  }

  @Override
  void draw() {
    var all = ui.state().layouts();
    if (!all.containsKey(open)) {
      open = all.isEmpty() ? "" : all.keySet().iterator().next();
      picked.clear();
    }
    int x = EditorScreen.RAIL;
    int top = EditorScreen.TOP;
    ui.box(x, top, EditorScreen.LIST, ui.height - top, Look.PANEL);
    ui.button("New layout", x + 6, top + 6, EditorScreen.LIST - 12, Ui.Style.GO, this::add);
    int area = ui.bottom() - top - 30;
    int start = ui.scroll("layouts", x, top + 30, EditorScreen.LIST, area);
    int y = start;
    for (String l : all.keySet()) {
      boolean on = l.equals(open);
      if (on && !revealed.equals(l)) ui.reveal("layouts", y - start, 20, area);
      if (on) revealed = l;
      ui.line(x + 6, y, EditorScreen.LIST - 18, 19, on, Layout.title(l), () -> show(l));
      ui.text(
          Layout.title(l), x + 14, y + 6, EditorScreen.LIST - 32, on ? 0xFFFFFFFF : Look.TEXT);
      y += 20;
    }
    ui.endScroll(y);
    x = ui.middle();
    int w = ui.width - EditorScreen.SIDE - x;
    ui.box(x, top, w, ui.height - top, Look.MIDDLE);
    if (open.isEmpty()) {
      layout = null;
      ui.panel("No layouts yet");
      return;
    }
    if (readFrom != ui.state()) {
      readFrom = ui.state();
      layout = Layout.of(all.get(open));
      floor = Math.min(floor, layout.floors());
      picked.removeIf(p -> !inside(p));
    }
    floors(x + 8, top + 6);
    grid(x + 8, top + 28, w - 16, ui.bottom() - top - 34);
    if (picked.isEmpty()) about();
    else square();
  }

  private boolean inside(BlockPos p) {
    return p.getX() < layout.size().getX() && p.getY() < layout.size().getY()
        && p.getZ() < layout.size().getZ();
  }

  private void change(UnaryOperator<Layout> by) {
    String name = open;
    ui.edit(s -> s.withLayout(name, by.apply(Layout.of(s.layouts().get(name))).write()));
  }

  private void floors(int x, int y) {
    for (int f = 1; f <= layout.floors(); f++) {
      int at = f;
      ui.button("Floor " + f, x, y, 46, f == floor ? Ui.Style.ON : Ui.Style.PLAIN, () -> go(at));
      x += 49;
    }
    ui.button("+", x, y, 18, Ui.Style.PLAIN, this::addFloor);
    ui.tip("Add a floor like the top one", x, y, 18, 18);
    if (layout.floors() == 1) return;
    ui.button(
        "\u2212", x + 21, y, 18, Ui.Style.PLAIN,
        () -> {
          go(Math.min(floor, layout.floors() - 1));
          change(l -> l.resized(0, -1, 0));
        });
    ui.tip("Remove the top floor", x + 21, y, 18, 18);
  }

  private void go(int to) {
    floor = to;
    picked.clear();
  }

  private void addFloor() {
    int last = layout.floors();
    change(
        l -> {
          Layout next = l.resized(0, 1, 0);
          for (var e : l.spots().entrySet())
            if (e.getKey().getY() == last) next = next.with(e.getKey().above(), e.getValue().copy());
          return next;
        });
  }

  private void grid(int x, int y, int w, int h) {
    int wide = layout.size().getX();
    int deep = layout.size().getZ();
    int cell = Math.max(5, Math.min(24, Math.min((w - REPEAT - 3) / wide, (h - REPEAT - 3) / deep)));
    int left = x + REPEAT + 3 + (w - REPEAT - 3 - cell * wide) / 2;
    int top = y + REPEAT + 3;
    for (int i = 0; i < wide; i++) {
      int column = i;
      repeat(
          left + i * cell, y, cell - 1, REPEAT, layout.column(i), "This column repeats",
          on ->
              change(l -> l.change(p -> p.getX() == column, s -> Layout.repeat(s, Layout.WIDTH, on))));
    }
    for (int i = 0; i < deep; i++) {
      int row = i;
      repeat(
          left - REPEAT - 3, top + i * cell, REPEAT, cell - 1, layout.row(i), "This row repeats",
          on -> change(l -> l.change(p -> p.getZ() == row, s -> Layout.repeat(s, Layout.DEPTH, on))));
    }
    ui.box(left - 1, top - 1, wide * cell + 1, deep * cell + 1, 0xFF33472A);
    for (int i = 0; i < wide; i++)
      for (int j = 0; j < deep; j++) {
        BlockPos p = new BlockPos(i, floor, j);
        one(p, layout.spots().get(p), left + i * cell, top + j * cell, cell - 1);
      }
  }

  private void repeat(int x, int y, int w, int h, boolean on, String says, Consumer<Boolean> to) {
    boolean over = ui.hovers(x, y, w, h);
    ui.box(x, y, w, h, on ? Look.YELLOW : over ? Look.BAR : Look.ROW);
    ui.tip(on ? says + " to fill bigger plots" : "Doesn't repeat", x, y, w, h);
    ui.spot(x, y, w, h, says, () -> to.accept(!on));
  }

  private void one(BlockPos p, CompoundTag spot, int x, int y, int s) {
    int color = spot == null ? PLOT : PARTS[parts().indexOf(name(spot)) % PARTS.length];
    ui.box(x, y, s, s, color);
    if (spot != null) {
      if (Layout.repeats(spot, Layout.WIDTH) || Layout.repeats(spot, Layout.DEPTH))
        ui.box(x, y, s, s, 0x38FFFFFF);
      String main = most(spot);
      if (wall(p) && main != null) {
        int line = Math.max(1, s / 6);
        int c = ui.color(main);
        ui.box(x, y, s, line, c);
        ui.box(x, y + s - line, s, line, c);
        ui.box(x, y, line, s, c);
        ui.box(x + s - line, y, line, s, c);
      }
      if (spot.contains("door")) ui.box(x + s / 3, y + s / 4, s / 3 + 1, s - s / 4, 0xFF1D1600);
    }
    if (ui.hovers(x, y, s, s)) {
      ui.box(x, y, s, s, 0x30FFFFFF);
      ui.tip(spot == null ? "Empty" : says(spot), x, y, s, s);
    }
    if (picked.contains(p)) ui.g.outline(x - 1, y - 1, s + 2, s + 2, 0xFFFFFFFF);
    ui.spot(x, y, s, s, "Square " + p.getX() + " " + p.getZ(), () -> pick(p));
  }

  private String says(CompoundTag spot) {
    CompoundTag labels = spot.getCompoundOrEmpty("labels");
    String part = title(name(spot)) + (spot.contains("door") ? ", door" : "");
    if (labels.isEmpty()) return part;
    return part + ": " + String.join(", ", labels.keySet());
  }

  private void pick(BlockPos p) {
    if (Minecraft.getInstance().hasShiftDown() && first != null && first.getY() == floor) {
      BlockPos.betweenClosed(first, p).forEach(q -> picked.add(q.immutable()));
      return;
    }
    boolean again = picked.equals(Set.of(p));
    picked.clear();
    if (!again) picked.add(p);
    first = again ? null : p;
  }

  private static String name(CompoundTag spot) {
    return spot.getStringOr("name", MAIN);
  }

  private static String title(String part) {
    return part.equals(MAIN) ? "Main building" : Workshop.title(part);
  }

  private List<String> parts() {
    Set<String> out = new LinkedHashSet<>(List.of(MAIN));
    for (CompoundTag s : layout.spots().values()) out.add(name(s));
    return List.copyOf(out);
  }

  /** Whether the outside of its part is right beside this square. */
  private boolean wall(BlockPos p) {
    String own = name(layout.spots().get(p));
    for (BlockPos q : List.of(p.north(), p.south(), p.east(), p.west())) {
      CompoundTag next = layout.spots().get(q);
      if (next == null || !name(next).equals(own)) return true;
    }
    return false;
  }

  private static String most(CompoundTag spot) {
    CompoundTag labels = spot.getCompoundOrEmpty("labels");
    String best = null;
    for (String l : labels.keySet())
      if (best == null || labels.getDoubleOr(l, 0) > labels.getDoubleOr(best, 0)) best = l;
    return best;
  }

  private static String percent(double d) {
    return d == Math.rint(d) ? "" + (long) d : "" + d;
  }

  private void about() {
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    String name = open;
    CompoundTag about = layout.about();
    int y = ui.panel("Layout");
    y = ui.scroll("layout", x, y, w + 4, ui.bottom() - y - 30);
    y = ui.heading("Name", x, y);
    ui.field("Layout name", x, y, w, Layout.title(name), "", null, this::rename);
    y = ui.heading("Used for", x, y + 26);
    String level = about.getStringOr("level", "");
    String group = layout.goesWith().isEmpty() ? "" : layout.goesWith().getFirst();
    for (int i = 0; i < LEVELS.length; i++) {
      String l = LEVELS[i];
      int half = (w - 4) / 2;
      ui.button(
          LEVEL_NAMES[i], x + i % 2 * (half + 4), y + i / 2 * 21, half,
          l.equals(level) ? Ui.Style.ON : Ui.Style.PLAIN,
          () -> change(o -> o.stands(l, group.isEmpty() ? Layout.title(name) : group)));
    }
    y += 48;
    if (!level.isEmpty()) {
      y = ui.heading("Stacks with other floors named", x, y);
      ui.field("Group", x, y, w, group, "", null, to -> change(o -> o.stands(level, to)));
      y += 26;
    }
    y = ui.heading("Frequency", x, y);
    int often = about.getIntOr("often", 1);
    ui.field(
        "Frequency", x, y, w, "" + often, "", null,
        to -> {
          int n = Ui.number(to);
          change(o -> o.about(a -> a.putInt("often", n)));
        });
    y = ui.lines(PalettesTab.share(often, together(level, group)), x, y + 22, w, Look.HINT) + 6;
    y = ui.heading("For files with this many floors", x, y);
    CompoundTag floors = about.getCompoundOrEmpty("floors");
    int half = (w - 20) / 2;
    limit("from", floors, "1", x, y, half);
    ui.text("to", x + half + 6, y + 5, Look.QUIET);
    limit("to", floors, "any", x + half + 20, y, half);
    y += 28;
    ui.steps("Width", y, layout.size().getX(), 1, by -> change(o -> o.resized(by, 0, 0)));
    ui.steps("Depth", y + 20, layout.size().getZ(), 1, by -> change(o -> o.resized(0, 0, by)));
    ui.endScroll(y + 44);
    ui.copyDelete(
        ui.bottom() - 24, () -> make(ui.state().layouts().get(name), Layout.title(name) + " copy"),
        () ->
            ui.ask(
                "Delete " + Layout.title(name) + "?", "You can undo this.",
                () -> ui.edit(s -> s.withLayout(name, null))));
  }

  /** How often every layout this one takes turns with gets picked, added up. */
  private int together(String level, String group) {
    int all = 0;
    for (CompoundTag l : ui.state().layouts().values()) {
      Layout other = Layout.of(l);
      if (!other.about().getStringOr("level", "").equals(level)) continue;
      if (!level.isEmpty() && !other.goesWith().contains(group)) continue;
      all += other.about().getIntOr("often", 1);
    }
    return all;
  }

  private void limit(String end, CompoundTag floors, String none, int x, int y, int w) {
    ui.field(
        "Floors " + end, x, y, w, floors.contains(end) ? "" + floors.getIntOr(end, 1) : "", none,
        null,
        to -> {
          int n = to.isBlank() ? 0 : Ui.number(to);
          change(
              o ->
                  o.about(
                      a -> {
                        CompoundTag f = a.getCompoundOrEmpty("floors").copy();
                        if (n == 0) f.remove(end);
                        else f.putInt(end, n);
                        if (f.isEmpty()) a.remove("floors");
                        else a.put("floors", f);
                      }));
        });
  }

  private void rename(String title) {
    String from = open;
    String to = Layout.file(title);
    if (to.equals(from)) return;
    ui.edit(
        s -> {
          if (s.layouts().containsKey(to))
            throw new IllegalArgumentException(title + " is already used");
          return s.withLayout(to, s.layouts().get(from)).withLayout(from, null);
        },
        () -> show(to));
  }

  private void add() {
    Layout plain = Layout.empty(NEW_SIZE, NEW_SIZE);
    for (int x = 1; x < NEW_SIZE - 1; x++)
      for (int z = 1; z < NEW_SIZE - 1; z++) plain = plain.with(new BlockPos(x, 1, z), part(MAIN));
    int mid = NEW_SIZE / 2;
    plain =
        plain
            .change(p -> p.getX() == mid, s -> Layout.repeat(s, Layout.WIDTH, true))
            .change(p -> p.getZ() == mid, s -> Layout.repeat(s, Layout.DEPTH, true));
    make(plain.write(), "New layout");
  }

  private void make(CompoundTag like, String title) {
    String to = Layout.file(title);
    for (int i = 2; ui.state().layouts().containsKey(to); i++) to = Layout.file(title + " " + i);
    String name = to;
    ui.edit(s -> s.withLayout(name, like), () -> show(name));
  }

  private static CompoundTag part(String name) {
    CompoundTag s = new CompoundTag();
    s.putString("name", name);
    s.put("labels", new CompoundTag());
    return s;
  }

  private void square() {
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    List<BlockPos> full = picked.stream().filter(p -> layout.spots().containsKey(p)).toList();
    int y = ui.panel(EditorScreen.count(picked.size(), "square"));
    y = ui.scroll("square", x, y, w + 4, ui.bottom() - y - 30);
    y = ui.heading("Part of the building", x, y);
    CompoundTag spot = full.isEmpty() ? null : layout.spots().get(full.getFirst());
    boolean all = full.size() == picked.size();
    for (String p : parts()) {
      boolean on = all && full.stream().allMatch(s -> name(layout.spots().get(s)).equals(p));
      ui.line(x, y, w - 4, 17, on, title(p), () -> put(p));
      ui.box(x + 7, y + 5, 7, 7, PARTS[parts().indexOf(p) % PARTS.length]);
      ui.text(title(p), x + 20, y + 5, w - 30, Look.TEXT);
      y += 18;
    }
    ui.button("New part", x, y + 2, w - 4, Ui.Style.PLAIN, this::newPart);
    y += 28;
    if (spot != null) y = filled(full, spot, x, y, w - 4);
    ui.endScroll(y);
    int half = (w - 4) / 2;
    ui.button("Done", x, ui.bottom() - 24, half, Ui.Style.PLAIN, picked::clear);
    if (!full.isEmpty())
      ui.button(
          "Empty", x + half + 4, ui.bottom() - 24, half, Ui.Style.BAD,
          () -> {
            List<BlockPos> gone = List.copyOf(full);
            change(
                l -> {
                  Layout next = l;
                  for (BlockPos p : gone) next = next.with(p, null);
                  return next;
                });
          });
  }

  private int filled(List<BlockPos> full, CompoundTag spot, int x, int y, int w) {
    String own = name(spot);
    boolean wall = wall(full.getFirst());
    if (!own.equals(MAIN)) {
      y = ui.heading("Name of this part", x, y);
      ui.field(
          "Part name", x, y, w, title(own), "", null,
          to -> {
            if (to.isBlank()) throw new IllegalArgumentException("a name can't be empty");
            String next = to.strip().toLowerCase();
            change(l -> l.change(p -> name(l.spots().get(p)).equals(own), s -> s.putString("name", next)));
          });
      y += 26;
    }
    y = ui.heading(wall ? "Labels of tiles that can go here" : "On the roof above here", x, y);
    CompoundTag labels = spot.getCompoundOrEmpty("labels");
    for (String l : List.copyOf(labels.keySet())) {
      ui.box(x, y, w, 19, Look.ROW);
      ui.box(x + 6, y + 6, 7, 7, ui.color(l));
      ui.text(l, x + 18, y + 6, w - 72, Look.TEXT);
      ui.field(
          "Percent " + l, x + w - 52, y, 30, percent(labels.getDoubleOr(l, 0)), "", null,
          to -> {
            double n = Ui.number(to);
            mix(labels, m -> m.putDouble(l, n));
          });
      ui.button("\u00d7", x + w - 18, y, 18, Ui.Style.PLAIN, () -> mix(labels, m -> m.remove(l)));
      y += 21;
    }
    List<String> rest = new ArrayList<>(ui.draft().labels());
    rest.removeAll(labels.keySet());
    ui.button(
        "Add a label", x, y, w, Ui.Style.PLAIN,
        () ->
            ui.choose(
                "Add a label",
                ui.labelOptions(rest, l -> mix(labels, m -> m.putInt(l, labels.isEmpty() ? 100 : 10)))));
    y += 24;
    if (wall) {
      boolean door = spot.contains("door");
      ui.button(
          "Front door", x, y, w, door ? Ui.Style.ON : Ui.Style.PLAIN,
          () ->
              each(
                  s -> {
                    if (door) s.remove("door");
                    else s.putInt("door", 1);
                  }));
      y += 24;
    }
    int half = (w - 4) / 2;
    ui.button("Pick this wall", x, y, half, wall ? Ui.Style.PLAIN : Ui.Style.OFF, () -> run(own));
    ui.button("Pick this part", x + half + 4, y, half, Ui.Style.PLAIN, () -> whole(own));
    y = ui.heading("Roof runs", x, y + 28);
    String ridge = spot.getStringOr("ridge", "");
    String[] says = {"Any way", "Side to side", "Front to back"};
    String[] ways = {"", "side", "street"};
    for (int i = 0; i < ways.length; i++) {
      String way = ways[i];
      ui.option(
          new EditorScreen.Option(says[i], 0, null), x, y, w, ridge.equals(way),
          () ->
              part(
                  own,
                  s -> {
                    if (way.isEmpty()) s.remove("ridge");
                    else s.putString("ridge", way);
                  }));
      y += 18;
    }
    y = ui.heading("Kind of roof", x, y + 6);
    ui.field(
        "Kind of roof", x, y, w, spot.getStringOr("roof", ""), "Any roof", null,
        to ->
            part(
                own,
                s -> {
                  if (to.isBlank()) s.remove("roof");
                  else s.putString("roof", to.strip());
                }));
    return y + 24;
  }

  private void each(Consumer<CompoundTag> how) {
    Set<BlockPos> these = Set.copyOf(picked);
    change(l -> l.change(these::contains, how));
  }

  private void part(String name, Consumer<CompoundTag> how) {
    change(l -> l.change(p -> name(l.spots().get(p)).equals(name), how));
  }

  /** Gives every picked square the same mix, changed from the one shown. */
  private void mix(CompoundTag from, Consumer<CompoundTag> how) {
    CompoundTag next = from.copy();
    how.accept(next);
    each(s -> s.put("labels", next.copy()));
  }

  private void put(String part) {
    List<BlockPos> these = List.copyOf(picked);
    change(
        l -> {
          Layout next = l;
          for (BlockPos p : these) {
            CompoundTag s = l.spots().containsKey(p) ? l.spots().get(p).copy() : part(part);
            s.putString("name", part);
            if (l.column(p.getX())) Layout.repeat(s, Layout.WIDTH, true);
            if (l.row(p.getZ())) Layout.repeat(s, Layout.DEPTH, true);
            next = next.with(p, s);
          }
          return next;
        });
  }

  private void newPart() {
    put(EditorScreen.free("part", parts()));
  }

  /** Every wall square in a straight line with the first one, along the same side. */
  private void run(String own) {
    BlockPos from = picked.iterator().next();
    boolean across = open(from.north(), own) || open(from.south(), own);
    BlockPos step = across ? new BlockPos(1, 0, 0) : new BlockPos(0, 0, 1);
    for (int way : new int[] {1, -1})
      for (BlockPos p = from; !open(p, own) && wall(p); p = p.offset(step.multiply(way)))
        picked.add(p.immutable());
  }

  private boolean open(BlockPos p, String own) {
    CompoundTag s = layout.spots().get(p);
    return s == null || !name(s).equals(own);
  }

  private void whole(String own) {
    layout.spots().forEach((p, s) -> { if (p.getY() == floor && name(s).equals(own)) picked.add(p); });
  }

  @Override
  void escape() {
    if (picked.isEmpty()) super.escape();
    picked.clear();
  }
}
