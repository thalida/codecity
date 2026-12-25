package io.codecity.editor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** Every tile in a list, the open one standing in the world, and what can be said about it. */
final class TilesTab extends EditorScreen.Tab {
  private static final int ROW = 20;
  private static final String ANY = "any";
  private static final Map<String, String> SIDES = new java.util.LinkedHashMap<>();

  static {
    SIDES.put("top", "Above");
    SIDES.put("left", "Left");
    SIDES.put("right", "Right");
    SIDES.put("bottom", "Below");
    SIDES.put("front", "In front");
    SIDES.put("back", "Behind");
  }

  private static Workshop.Name open;

  private final Set<BlockPos> picked = new LinkedHashSet<>();
  /** Blocks this drag has already added, so passing over one twice doesn't matter. */
  private final Set<BlockPos> dragged = new HashSet<>();
  private final WorldView world;
  private boolean adding;
  private String side;
  private String search = "";
  private String labelSearch = "";
  private Workshop.Name revealed;

  TilesTab(EditorScreen ui) {
    super("Tiles", ui);
    world = new WorldView(ui);
  }

  static void remember(Workshop.Name n) {
    open = n;
  }

  /** The tile being edited. */
  Workshop.Name name() {
    PackState s = ui.state();
    if (open == null || !open.pack().equals(ui.packId()) || !s.tiles().containsKey(open.tile()))
      open = s.tiles().isEmpty() ? null : new Workshop.Name(ui.packId(), sorted().getFirst());
    return open;
  }

  Tile tile() {
    Workshop.Name n = name();
    return n == null ? null : EditorScreen.shown().tile(n);
  }

  Set<BlockPos> picked() {
    return picked;
  }

  WorldView view() {
    return world;
  }

  void show(String tile) {
    open = new Workshop.Name(ui.packId(), tile);
    picked.clear();
    side = null;
    ui.go(this);
  }

  private List<String> sorted() {
    var tiles = ui.state().tiles();
    return tiles.keySet().stream()
        .sorted(
            Comparator.comparingInt((String n) -> Workshop.KINDS.indexOf(tiles.get(n).kind()))
                .thenComparing(Workshop::set)
                .thenComparing(n -> n))
        .toList();
  }

  @Override
  WorldView world() {
    Workshop.Name n = name();
    var place = n == null ? null : EditorScreen.shown().places().get(n);
    if (place == null) return null;
    world.show(Look.around(place));
    return world;
  }

  @Override
  String hint() {
    return "Click a block to label it, or drag over several. Right-drag turns, scroll zooms. "
        + "Press Esc to build with real blocks.";
  }

  @Override
  void draw() {
    list();
    if (tile() == null) {
      ui.box(ui.middle(), EditorScreen.TOP, ui.width, ui.height, Look.MIDDLE);
      ui.panel("No tiles yet");
      return;
    }
    Minecraft mc = Minecraft.getInstance();
    picked.removeIf(p -> mc.level.getBlockState(p).isAir());
    sides();
    if (!picked.isEmpty()) blocks();
    else if (side != null) side();
    else about();
  }

  private void list() {
    int x = EditorScreen.RAIL;
    int top = EditorScreen.TOP;
    ui.box(x, top, EditorScreen.LIST, ui.height - top, Look.PANEL);
    ui.field(
        "Search tiles", x + 6, top + 6, EditorScreen.LIST - 12, search, "Search", s -> search = s,
        null);
    int area = ui.bottom() - top - 30;
    int start = ui.scroll("tiles", x, top + 30, EditorScreen.LIST, area);
    int y = start;
    var tiles = ui.state().tiles();
    List<String> all = sorted();
    int w = EditorScreen.LIST - 18;
    for (String kind : Workshop.KINDS) {
      ui.text(kind, x + 7, y + 6, Look.TEXT);
      ui.button("+", x + 6 + w - 18, y, 18, Ui.Style.GO, () -> add(kind));
      ui.tip("New tile", x + 6 + w - 18, y, 18, 18);
      y += 21;
      String set = "";
      for (String n : all) {
        Tile t = tiles.get(n);
        if (!t.kind().equals(kind)) continue;
        String own = Workshop.set(n);
        if (!(n.replace('_', ' ') + " " + kind).toLowerCase().contains(search.toLowerCase()))
          continue;
        if (!own.equals(set)) ui.text(Workshop.title(own), x + 7, y + 5, w, Look.HINT);
        if (!own.equals(set)) y += 16;
        set = own;
        Workshop.Name name = new Workshop.Name(ui.packId(), n);
        boolean on = name.equals(open);
        if (on && !name.equals(revealed)) {
          ui.reveal("tiles", y - start, ROW, area);
          revealed = name;
        }
        ui.line(x + 6, y, w, ROW - 1, on, Workshop.title(n), () -> show(n));
        if (y > top - ROW && y < ui.height)
          Pictures.tile(ui.g, name, t, x + 10, y + 1, 17);
        boolean unsaved = EditorScreen.shown().unsaved().contains(name);
        ui.text(
            Workshop.title(n), x + 31, y + 6, w - 29 - (unsaved ? 8 : 0),
            on ? 0xFFFFFFFF : Look.TEXT);
        if (unsaved) ui.box(x + w - 1, y + 8, 4, 4, Look.YELLOW);
        y += ROW;
      }
      y += 4;
    }
    ui.endScroll(y);
  }

  /** What goes next to the tile, around it as it is in the world. */
  private void sides() {
    int left = ui.middle();
    int right = ui.width - EditorScreen.SIDE;
    int middle = (left + right) / 2;
    int top = EditorScreen.TOP;
    int bottom = ui.bottom();
    int w = 84;
    int centre = (top + bottom) / 2 - 14;
    edge("top", middle - w / 2, top + 8, w);
    edge("left", left + 8, centre, w);
    edge("right", right - 8 - w, centre, w);
    edge("bottom", middle - w / 2, bottom - 36, w);
    if (connector("front") != null) edge("front", middle + w / 2 + 6, bottom - 36, w);
    if (connector("back") != null) edge("back", middle + w / 2 + 6, top + 8, w);
  }

  private void edge(String which, int x, int y, int w) {
    boolean on = which.equals(side) && picked.isEmpty();
    ui.box(x, y, w, 28, on ? Look.YELLOW : ui.hovers(x, y, w, 28) ? 0xF0343B45 : 0xD81D2127);
    String title = SIDES.get(which);
    int color = on ? 0xFF1D1600 : 0xFFFFFFFF;
    ui.text(title, x + (w - ui.getFont().width(title)) / 2, y + 5, color);
    List<String> fits = words(which, "joins");
    String says =
        fits.isEmpty() || fits.contains(ANY)
            ? "any tile"
            : fits.size() == 1 ? fits.getFirst() : fits.size() + " kinds";
    int room = Math.min(w - 8, ui.getFont().width(says));
    ui.text(says, x + (w - room) / 2, y + 16, w - 8, on ? 0xFF4A3B00 : Look.QUIET);
    ui.spot(
        x, y, w, 28, title,
        () -> {
          picked.clear();
          side = on ? null : which;
        });
  }

  private CompoundTag connector(String which) {
    for (var t : tile().about().getListOrEmpty("connectors")) {
      CompoundTag c = (CompoundTag) t;
      if (c.getStringOr("side", "").equals(which)) return c;
    }
    return null;
  }

  private List<String> words(String which, String key) {
    CompoundTag c = connector(which);
    if (c == null) return List.of();
    return c.getListOrEmpty(key).stream()
        .map(t -> t.asString().orElse(""))
        .distinct()
        .toList();
  }

  private void side() {
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    int y = ui.panel(SIDES.get(side));
    int from = ui.scroll("side", x, y, w + 4, ui.bottom() - y);
    y = ui.heading("Can go here", x, from);
    List<String> fits = words(side, "joins");
    if (fits.isEmpty() || fits.contains(ANY)) {
      ui.text("Any tile", x + 2, y + 5, Look.TEXT);
      y += 18;
    }
    y = chips(fits, "joins", x, y, w);
    y += 8;
    y = ui.heading("Counts here as", x, y);
    y = chips(words(side, "is"), "is", x, y, w);
    ui.endScroll(y);
  }

  private int chips(List<String> words, String key, int x, int y, int w) {
    for (String word : words) {
      if (word.equals(ANY)) continue;
      ui.box(x, y, w, 17, Look.ROW);
      ui.text(word, x + 7, y + 5, w - 30, Look.TEXT);
      ui.button("\u00d7", x + w - 18, y, 18, Ui.Style.PLAIN, () -> word(key, word, false));
      y += 19;
    }
    List<String> rest = new ArrayList<>(everyWord());
    rest.removeAll(words);
    String which = side;
    ui.button(
        "Add", x, y, w, Ui.Style.PLAIN,
        () ->
            ui.choose(
                SIDES.get(which), ui.labelOptions(rest, l -> word(key, l, true))));
    return y + 20;
  }

  /** Every word a side of a tile in this pack uses, and the pack's labels. */
  private Set<String> everyWord() {
    Set<String> out = new TreeSet<>(ui.draft().labels());
    for (Tile t : ui.state().tiles().values())
      for (var c : t.about().getListOrEmpty("connectors"))
        for (String key : List.of("is", "joins"))
          ((CompoundTag) c).getListOrEmpty(key).forEach(l -> l.asString().ifPresent(out::add));
    out.remove(ANY);
    return out;
  }

  private void word(String key, String word, boolean on) {
    String which = side;
    change(
        t -> {
          CompoundTag about = t.about().copy();
          ListTag all = about.getListOrEmpty("connectors").copy();
          CompoundTag c = null;
          for (var e : all)
            if (((CompoundTag) e).getStringOr("side", "").equals(which)) c = (CompoundTag) e;
          if (c == null) {
            c = new CompoundTag();
            c.put("at", Tile.ints(Tile.edge(which, t.size())));
            c.putString("side", which);
            all.add(c);
          }
          List<String> words =
              new ArrayList<>(
                  c.getListOrEmpty(key).stream().map(l -> l.asString().orElse("")).toList());
          words.remove(ANY);
          words.removeIf(word::equals);
          if (on) words.add(word);
          if (words.isEmpty() && key.equals("joins")) words.add(ANY);
          if (words.isEmpty()) c.remove(key);
          else c.put(key, PackState.list(words));
          about.put("connectors", all);
          return new Tile(t.size(), t.blocks(), t.marks(), about);
        });
  }

  private void about() {
    Tile t = tile();
    String n = open.tile();
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    int y = ui.panel(Workshop.title(n));
    int from = ui.scroll("about", x, y, w + 4, ui.bottom() - y - 30);
    y = ui.heading("Name", x, from);
    ui.field("Tile name", x, y, w, Workshop.title(n), "", null, this::rename);
    y += 24;
    Vec3i s = t.size();
    ui.steps("Width", y, s.getX(), 1, by -> change(o -> o.resized(0, 0, by, 0, 0)));
    ui.steps("Height", y + 20, s.getY(), 1, by -> change(o -> o.resized(0, 0, 0, 0, by)));
    ui.steps("Depth", y + 40, s.getZ(), 1, by -> change(o -> o.resized(0, 0, 0, by, 0)));
    y += 66;
    y = ui.heading("Labels", x, y);
    for (String l : t.labels()) {
      ui.box(x, y, w, 17, Look.ROW);
      ui.box(x + 6, y + 5, 7, 7, ui.color(l));
      ui.text(l, x + 19, y + 5, w - 42, Look.TEXT);
      ui.button("\u00d7", x + w - 18, y, 18, Ui.Style.PLAIN, () -> tileLabel(l, false));
      y += 20;
    }
    List<String> rest = new ArrayList<>(ui.draft().labels());
    rest.removeAll(t.labels());
    ui.button(
        "Add a label", x, y, w, Ui.Style.PLAIN,
        () -> ui.choose("Add a label", ui.labelOptions(rest, l -> tileLabel(l, true))));
    ui.endScroll(y + 20);
    ui.copyDelete(
        ui.bottom() - 24, this::copy,
        () ->
            ui.ask(
                "Delete " + Workshop.title(n) + "?", "You can undo this.",
                () -> ui.edit(p -> p.with(n, null))));
  }

  private void blocks() {
    Minecraft mc = Minecraft.getInstance();
    Tile t = tile();
    var place = EditorScreen.shown().places().get(open);
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    Set<net.minecraft.world.level.block.Block> kinds = new LinkedHashSet<>();
    Set<String> has = new HashSet<>();
    for (BlockPos p : picked) {
      kinds.add(mc.level.getBlockState(p).getBlock());
      CompoundTag mark = t.marks().get(p.subtract(place.at()));
      has.add(mark == null ? "" : mark.getStringOr(Tile.LABEL, ""));
    }
    int y = ui.panel("");
    var first = kinds.iterator().next();
    Pictures.block(ui.g, first, x, EditorScreen.TOP + 7);
    ui.text(
        kinds.size() == 1 ? first.getName().getString() : kinds.size() + " kinds of block", x + 21,
        EditorScreen.TOP + 6, w - 21, 0xFFFFFFFF);
    ui.text(EditorScreen.count(picked.size(), "block"), x + 21, EditorScreen.TOP + 17, Look.QUIET);
    y += 4;
    ui.field(
        "Search labels", x, y, w, labelSearch, "Search labels", s -> labelSearch = s, null);
    y += 22;
    y = ui.scroll("labels", x, y, w + 4, ui.bottom() - y);
    ui.option(
        new EditorScreen.Option("None: always this block", 0, null), x, y, w - 4,
        has.equals(Set.of("")), () -> label(""));
    y = ui.heading("Your labels", x, y + 24);
    List<String> own = ui.draft().labels();
    for (String l : own) y = labelRow(l, has, x, y, w - 4);
    y = ui.heading("Filled in by CodeCity", x, y + 6);
    for (String l : Look.FROM_THE_FILE)
      if (!own.contains(l)) y = labelRow(l, has, x, y, w - 4);
    ui.endScroll(y);
  }

  private int labelRow(String l, Set<String> has, int x, int y, int w) {
    if (!l.toLowerCase().contains(labelSearch.toLowerCase())) return y;
    ui.option(
        new EditorScreen.Option(l, ui.color(l), null), x, y, w, has.equals(Set.of(l)),
        () -> label(l));
    return y + 18;
  }

  private void label(String l) {
    List<BlockPos> spots = List.copyOf(picked);
    ui.onServer(w -> w.label(spots, l));
  }

  private void change(UnaryOperator<Tile> by) {
    String n = open.tile();
    picked.clear();
    ui.edit(s -> s.with(n, by.apply(s.tiles().get(n))));
  }

  private void tileLabel(String l, boolean on) {
    change(
        t -> {
          List<String> labels = new ArrayList<>(t.labels());
          labels.remove(l);
          if (on) labels.add(l);
          return t.withLabels(labels);
        });
  }

  private static String file(String set, String title) {
    String own = title.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    if (own.isEmpty()) throw new IllegalArgumentException("a name can't be empty");
    return set.isEmpty() ? own : set + "/" + own;
  }

  private void rename(String title) {
    String from = open.tile();
    ui.edit(
        s -> {
          String to = file(Workshop.set(from), title);
          return to.equals(from) ? s : s.renameTile(from, to);
        },
        () -> show(file(Workshop.set(from), title)));
  }

  private void copy() {
    String from = open.tile();
    String to = unused(Workshop.set(from), Workshop.title(from) + " copy");
    ui.edit(s -> s.with(to, s.tiles().get(from)), () -> show(to));
  }

  private String unused(String set, String title) {
    var used = ui.state().tiles().keySet();
    String out = file(set, title);
    for (int i = 2; used.contains(out); i++) out = file(set, title + " " + i);
    return out;
  }

  /** Starts empty, and set up like the open tile, since it most often goes with that one. */
  private void add(String kind) {
    var tiles = ui.state().tiles();
    Tile like = tile();
    String set = Workshop.set(open == null ? "" : open.tile());
    if (like == null || !like.kind().equals(kind)) {
      String first =
          sorted().stream().filter(n -> tiles.get(n).kind().equals(kind)).findFirst().orElse(null);
      like = first == null ? Tile.empty(kind) : tiles.get(first);
      set = first == null ? "" : Workshop.set(first);
    }
    Tile fresh = new Tile(like.size(), Map.of(), Map.of(), like.about()).withLabels(List.of());
    String to = unused(set, "New tile");
    ui.edit(s -> s.with(to, fresh), () -> show(to));
  }

  @Override
  boolean clicked(MouseButtonEvent e) {
    if (!ui.inWorld(e.x(), e.y()) || !e.isLeftMouse()) return false;
    BlockPos p = world.under(e.x(), e.y());
    dragged.clear();
    adding = false;
    side = null;
    Workshop.Name on = p == null ? null : EditorScreen.shown().at(p);
    if (on == null) {
      picked.clear();
    } else if (!on.equals(name())) {
      show(on.tile());
    } else {
      boolean again = picked.equals(Set.of(p));
      picked.clear();
      adding = !again;
      if (adding) picked.add(p);
      dragged.add(p);
    }
    return true;
  }

  @Override
  void dragged(MouseButtonEvent e) {
    BlockPos p = adding ? world.under(e.x(), e.y()) : null;
    if (p != null && open.equals(EditorScreen.shown().at(p)) && dragged.add(p)) picked.add(p);
  }

  @Override
  void escape() {
    if (picked.isEmpty() && side == null) ui.onClose();
    picked.clear();
    side = null;
  }
}
