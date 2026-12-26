package io.codecity.editor;

import io.codecity.core.pack.Grow.Span;
import io.codecity.core.pack.Palette;
import io.codecity.core.pack.Shape;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.Building;
import io.codecity.mod.pack.Building.Way;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Block;

/** Every building in a list, the open one standing in the world, and what can be said about it. */
final class BuildingsTab extends EditorScreen.Tab {
  private static final int ROW = 20;

  private static Workshop.Name open;
  private static boolean showsLabels = true;
  private static boolean showsPieces;

  private final Set<BlockPos> picked = new LinkedHashSet<>();
  /** Blocks this drag has already added, so passing over one twice doesn't matter. */
  private final Set<BlockPos> dragged = new HashSet<>();
  private final WorldView world;
  private boolean adding;
  private String search = "";
  private String labelSearch = "";
  private Workshop.Name revealed;
  private Building counted;
  private String canHave = "";

  BuildingsTab(EditorScreen ui) {
    super("Buildings", ui);
    world = new WorldView(ui);
  }

  static void remember(Workshop.Name n) {
    open = n;
  }

  /** The building being edited. */
  Workshop.Name name() {
    var all = ui.state().buildings();
    if (open == null || !open.pack().equals(ui.packId()) || !all.containsKey(open.building()))
      open = all.isEmpty() ? null : new Workshop.Name(ui.packId(), all.keySet().iterator().next());
    return open;
  }

  Building building() {
    Workshop.Name n = name();
    return n == null ? null : EditorScreen.shown().building(n);
  }

  private Workshop.Place place() {
    return EditorScreen.shown().places().get(open);
  }

  Set<BlockPos> picked() {
    return picked;
  }

  WorldView view() {
    return world;
  }

  void show(String building) {
    open = new Workshop.Name(ui.packId(), building);
    picked.clear();
    ui.go(this);
  }

  @Override
  WorldView world() {
    if (name() == null || place() == null) return null;
    world.show(Look.around(place()));
    return world;
  }

  @Override
  String hint() {
    return "Click a block or drag over several. Right-drag turns, scroll zooms. "
        + "Press Esc to build with real blocks.";
  }

  @Override
  void outline(ClientLevel level) {
    Building b = building();
    if (b == null || place() == null) return;
    Look.box(place());
    Look.growth(place(), b);
    if (showsLabels) Look.labels(level, place(), b, ui.draft().labels());
    if (showsPieces && b.isYard()) Look.pieces(place(), b);
    picked.forEach(p -> Look.picked(level, p));
  }

  @Override
  void draw() {
    list();
    if (building() == null) {
      ui.box(ui.middle(), EditorScreen.TOP, ui.width, ui.height, Look.MIDDLE);
      ui.panel("No buildings yet");
      return;
    }
    Minecraft mc = Minecraft.getInstance();
    picked.removeIf(p -> mc.level.getBlockState(p).isAir());
    ui.button(
        showsLabels ? "Hide labels" : "Show labels", ui.middle() + 8, EditorScreen.TOP + 8, 74,
        Ui.Style.PLAIN, () -> showsLabels = !showsLabels);
    if (building().isYard())
      ui.button(
          showsPieces ? "Hide pieces" : "Show pieces", ui.middle() + 86, EditorScreen.TOP + 8, 74,
          Ui.Style.PLAIN, () -> showsPieces = !showsPieces);
    if (picked.isEmpty()) about();
    else blocks();
  }

  private void list() {
    int x = EditorScreen.RAIL;
    int top = EditorScreen.TOP;
    int w = EditorScreen.LIST - 18;
    ui.box(x, top, EditorScreen.LIST, ui.height - top, Look.PANEL);
    ui.button("Add building", x + 6, top + 6, EditorScreen.LIST - 12, Ui.Style.GO, this::add);
    ui.field(
        "Search buildings", x + 6, top + 28, EditorScreen.LIST - 12, search, "Search",
        s -> search = s, null);
    int area = ui.bottom() - top - 52;
    int start = ui.scroll("buildings", x, top + 52, EditorScreen.LIST, area);
    int y = start;
    for (var e : ui.state().buildings().entrySet()) {
      String title = Workshop.title(e.getKey());
      if (!title.toLowerCase().contains(search.toLowerCase())) continue;
      Workshop.Name name = new Workshop.Name(ui.packId(), e.getKey());
      boolean on = name.equals(open);
      if (on && !name.equals(revealed)) {
        ui.reveal("buildings", y - start, ROW, area);
        revealed = name;
      }
      ui.line(x + 6, y, w, ROW - 1, on, title, () -> show(e.getKey()));
      if (y > top - ROW && y < ui.height)
        Pictures.building(ui.g, name, e.getValue(), x + 10, y + 1, 17);
      boolean unsaved = EditorScreen.shown().unsaved().contains(name);
      ui.text(title, x + 31, y + 6, w - 29 - (unsaved ? 8 : 0), on ? 0xFFFFFFFF : Look.TEXT);
      if (unsaved) ui.box(x + w - 1, y + 8, 4, 4, Look.YELLOW);
      y += ROW;
    }
    ui.endScroll(y);
  }

  private void about() {
    Building b = building();
    String n = open.building();
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    int y = ui.panel(Workshop.title(n));
    int from = ui.scroll("about", x, y, w + 4, ui.bottom() - y - 30);
    int in = w - 4;
    y = ui.heading("Name", x, from);
    ui.field("Building name", x, y, in, Workshop.title(n), "", null, this::rename);
    y += 24;
    int half = (in - 4) / 2;
    Ui.Style on = Ui.Style.ON;
    Ui.Style off = Ui.Style.PLAIN;
    ui.button("Building", x, y, half, b.isYard() ? off : on, () -> change(o -> o.asYard(false)));
    ui.button(
        "Yard", x + half + 4, y, half, b.isYard() ? on : off, () -> change(o -> o.asYard(true)));
    y += 22;
    if (b.isYard())
      y = ui.lines(
              "Goes around the building on every plot. Its gate lines up with the building's door. "
                  + "Pick all of a bench or a bed to make it one piece: a building that needs the "
                  + "room leaves out whole pieces.",
              x, y, in, Look.HINT) + 4;
    Vec3i s = b.size();
    ui.steps("Width", y, s.getX(), 1, by -> change(o -> o.resized(0, 0, by, 0, 0)));
    ui.steps("Height", y + 20, s.getY(), 1, by -> change(o -> o.resized(0, 0, 0, 0, by)));
    ui.steps("Depth", y + 40, s.getZ(), 1, by -> change(o -> o.resized(0, 0, 0, by, 0)));
    ui.button(
        "Trim empty edges", x, y + 62, in, Ui.Style.PLAIN, () -> change(Building::trimmed));
    y = ui.heading("Repeats", x, y + 90);
    boolean none = true;
    for (Way way : Way.values())
      for (Span span : b.repeats(way)) {
        none = false;
        y = row(says(way, span), Look.WAYS.get(way), () -> repeat(way, span), x, y, in);
      }
    String hint =
        none
            ? "Pick blocks to say what repeats."
            : "Parts right next to each other take turns, so a building isn't all copies.";
    y = ui.lines(hint, x, y, in, Look.HINT) + 4;
    if (!b.isYard()) y = floors(b, x, y, in);
    if (!b.isYard()) {
      y = ui.heading("Most floors", x, y);
      ui.field(
          "Most floors", x, y, in, b.most().isEmpty() ? "" : "" + b.most().getAsInt(), "any", null,
          t -> {
            OptionalInt to = t.isBlank() ? OptionalInt.empty() : OptionalInt.of(Ui.number(t));
            change(o -> o.withMost(to));
          });
      y += 26;
    }
    y = ui.heading("Frequency", x, y);
    ui.field(
        "Building frequency", x, y, in, "" + b.frequency(), "", null,
        t -> {
          int to = Ui.number(t);
          change(o -> o.withFrequency(to));
        });
    if (b.frequency() == 0) ui.text("Never used.", x, y + 22, Look.HINT);
    ui.endScroll(y + 36);
    ui.copyDelete(
        ui.bottom() - 24, this::copy,
        () ->
            ui.ask(
                "Delete " + Workshop.title(n) + "?", "You can undo this.",
                () -> ui.edit(p -> p.with(n, null))));
  }

  private int floors(Building b, int x, int y, int in) {
    y = ui.heading("Floors", x, y + 6);
    for (int i = 0; i < b.floors().size(); i++) {
      int at = b.floors().get(i);
      y = row("Floor " + (i + 1) + ": row " + (at + 1), Look.FLOOR, () -> floor(at), x, y, in);
    }
    if (b.floors().isEmpty())
      y = ui.lines("Pick a block to say where a floor starts.", x, y, in, Look.HINT) + 4;
    y = ui.lines(canHave(b), x, y + 3, in, Look.QUIET) + 6;
    if (!b.uses(Palette.WALL))
      y = ui.lines("Label some blocks wall color, or it can't show a file's color.", x, y, in,
              Look.YELLOW) + 6;
    return y;
  }

  private int row(String says, int color, Runnable remove, int x, int y, int w) {
    ui.box(x, y, w, 17, Look.ROW);
    ui.box(x + 6, y + 5, 7, 7, color);
    ui.text(says, x + 18, y + 5, w - 40, Look.TEXT);
    ui.button("\u00d7", x + w - 18, y, 18, Ui.Style.PLAIN, remove);
    ui.tip("Remove", x + w - 18, y, 18, 18);
    return y + 19;
  }

  private static String says(Way way, Span span) {
    String which = way == Way.ACROSS ? "column" : "row";
    String what =
        span.from() == span.to()
            ? which + " " + (span.from() + 1)
            : which + "s " + (span.from() + 1) + " to " + (span.to() + 1);
    return grows(way) + ": " + what;
  }

  private static String grows(Way way) {
    return switch (way) {
      case ACROSS -> "Wider";
      case BACK -> "Deeper";
      case UP -> "Taller";
    };
  }

  /** Which files' floors it can reach, worked out again only when the building changes. */
  private String canHave(Building b) {
    if (b == counted) return canHave;
    counted = b;
    List<Span> runs = b.shape().floorsItCanHave(SettingsLoader.worldLayout().maxFloors());
    canHave =
        runs.isEmpty()
            ? "No file can use it yet: it needs a floor."
            : "Can have "
                + runs.stream()
                    .map(r -> r.from() == r.to() ? "" + r.from() : r.from() + " to " + r.to())
                    .collect(Collectors.joining(", "))
                + (runs.equals(List.of(new Span(1, 1))) ? " floor." : " floors.");
    return canHave;
  }

  private void blocks() {
    Minecraft mc = Minecraft.getInstance();
    Building b = building();
    BlockPos foot = place().at();
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    Set<Block> kinds = new LinkedHashSet<>();
    Set<String> has = new HashSet<>();
    for (BlockPos p : picked) {
      kinds.add(mc.level.getBlockState(p).getBlock());
      has.add(b.label(p.subtract(foot)));
    }
    Set<OptionalInt> pieces =
        picked.stream().map(p -> b.piece(p.subtract(foot))).collect(Collectors.toSet());
    boolean one = pieces.size() == 1 && !pieces.contains(OptionalInt.empty());
    int y = ui.panel("");
    Block first = kinds.iterator().next();
    Pictures.block(ui.g, first, x, EditorScreen.TOP + 7);
    ui.text(
        kinds.size() == 1 ? Pictures.name(first) : kinds.size() + " kinds of block", x + 21,
        EditorScreen.TOP + 6, w - 21, 0xFFFFFFFF);
    ui.text(EditorScreen.count(picked.size(), "block"), x + 21, EditorScreen.TOP + 17, Look.QUIET);
    y += 4;
    ui.button("Pick every one like this", x, y, w, Ui.Style.PLAIN, () -> alike(kinds));
    if (b.isYard()) {
      y += 22;
      ui.button(
          "This is one piece", x, y, w, one ? Ui.Style.ON : Ui.Style.PLAIN,
          () -> piece(!one));
    }
    y = ui.heading("Repeat this part to grow", x, y + 26);
    int third = (w - 8) / 3;
    for (Way way : Way.values()) {
      Span span = span(way);
      boolean on = b.repeats(way).contains(span);
      ui.button(
          grows(way), x + way.ordinal() * (third + 4), y, third,
          on ? Ui.Style.ON : Ui.Style.PLAIN, () -> repeat(way, span));
    }
    y += 22;
    int low = span(Way.UP).from();
    ui.button(
        "A floor starts here", x, y, w, b.floors().contains(low) ? Ui.Style.ON : Ui.Style.PLAIN,
        () -> floor(low));
    y += 22;
    boolean in = picked.stream().allMatch(p -> b.isWayIn(p.subtract(foot)));
    ui.button(
        "This is the way in", x, y, w, in ? Ui.Style.ON : Ui.Style.PLAIN,
        () -> {
          List<BlockPos> spots = List.copyOf(picked);
          ui.onServer(server -> server.wayIn(spots, !in));
        });
    ui.tip("Only needed without a door or a gate", x, y, w, 18);
    y = ui.heading("Label", x, y + 26);
    ui.field("Search labels", x, y, w, labelSearch, "Search labels", s -> labelSearch = s, null);
    y += 22;
    y = ui.scroll("labels", x, y, w + 4, ui.bottom() - y);
    ui.option(
        new EditorScreen.Option("None: always this block", 0, null), x, y, w - 4,
        has.equals(Set.of("")), () -> label(""));
    List<String> own = ui.draft().labels();
    y = ui.heading("Your labels", x, y + 24);
    if (own.isEmpty()) y = ui.lines("Make them in Labels.", x, y, w, Look.HINT) + 4;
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

  /** From the first to the last picked block in one direction. */
  private Span span(Way way) {
    var axis =
        switch (way) {
          case ACROSS -> net.minecraft.core.Direction.Axis.X;
          case BACK -> net.minecraft.core.Direction.Axis.Z;
          case UP -> net.minecraft.core.Direction.Axis.Y;
        };
    int foot = place().at().get(axis);
    var all = picked.stream().mapToInt(p -> p.get(axis) - foot).summaryStatistics();
    return new Span(all.getMin(), all.getMax());
  }

  private void repeat(Way way, Span span) {
    change(
        b -> {
          List<Span> spans = new ArrayList<>(b.repeats(way));
          if (!spans.remove(span)) {
            // Overlapping parts would each repeat what the other already did.
            spans.removeIf(s -> s.from() <= span.to() && s.to() >= span.from());
            spans.add(span);
          }
          return b.withRepeats(way, spans);
        });
  }

  private void floor(int row) {
    change(
        b -> {
          List<Integer> floors = new ArrayList<>(b.floors());
          if (!floors.remove((Integer) row)) floors.add(row);
          return b.withFloors(floors);
        });
  }

  private void alike(Set<Block> kinds) {
    Building b = building();
    BlockPos foot = place().at();
    b.blocks()
        .forEach(
            (p, s) -> {
              if (kinds.contains(s.getBlock())) picked.add(p.offset(foot));
            });
  }

  private void label(String l) {
    List<BlockPos> spots = List.copyOf(picked);
    ui.onServer(w -> w.label(spots, l));
  }

  private void piece(boolean one) {
    List<BlockPos> spots = List.copyOf(picked);
    ui.onServer(w -> w.piece(spots, one));
  }

  private void change(UnaryOperator<Building> by) {
    String n = open.building();
    ui.edit(s -> s.with(n, by.apply(s.buildings().get(n))));
  }

  private static String file(String title) {
    String own = title.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
    if (own.isEmpty()) throw new IllegalArgumentException("a name can't be empty");
    return own;
  }

  private void rename(String title) {
    String from = open.building();
    ui.edit(
        s -> file(title).equals(from) ? s : s.rename(from, file(title)), () -> show(file(title)));
  }

  private void copy() {
    String from = open.building();
    String to = unused(Workshop.title(from) + " copy");
    ui.edit(s -> s.with(to, s.buildings().get(from)), () -> show(to));
  }

  private String unused(String title) {
    Map<String, Building> used = ui.state().buildings();
    String out = file(title);
    for (int i = 2; used.containsKey(out); i++) out = file(title + " " + i);
    return out;
  }

  /** Starts as the smallest plot a file can have, one block high, and grows as it's built. */
  private void add() {
    int plot = Look.blocks(SettingsLoader.worldLayout().minWidth());
    String to = unused("New building");
    ui.edit(s -> s.with(to, Building.empty(new Vec3i(plot, 1, plot))), () -> show(to));
  }

  @Override
  boolean clicked(MouseButtonEvent e) {
    if (!ui.inWorld(e.x(), e.y()) || !e.isLeftMouse()) return false;
    BlockPos p = world.under(e.x(), e.y());
    dragged.clear();
    adding = false;
    Workshop.Name on = p == null ? null : EditorScreen.shown().at(p);
    if (on == null) {
      picked.clear();
    } else if (!on.equals(name())) {
      if (on.pack().equals(ui.packId())) show(on.building());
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
    if (picked.isEmpty()) ui.onClose();
    picked.clear();
  }
}
