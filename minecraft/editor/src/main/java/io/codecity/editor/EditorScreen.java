package io.codecity.editor;

import io.codecity.core.pack.PackDraft;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The menus: what they share, around whichever tab is open. */
final class EditorScreen extends Ui {
  static final int TOP = 26;
  static final int RAIL = 62;
  static final int LIST = 156;
  static final int SIDE = 168;
  static final int BOTTOM = 18;
  static final int PAD = 6;
  private static final int WIDTH_WANTED = 760;

  /** One screen of the editor. */
  abstract static class Tab {
    final String name;
    final EditorScreen ui;

    Tab(String name, EditorScreen ui) {
      this.name = name;
      this.ui = ui;
    }

    abstract void draw();

    abstract String hint();

    /** Whether the world shows in the middle, and where to look at it from. */
    WorldView world() {
      return null;
    }

    boolean clicked(MouseButtonEvent e) {
      return false;
    }

    void dragged(MouseButtonEvent e) {}

    void escape() {
      ui.onClose();
    }

    /** Draws round things in the world. */
    void outline(ClientLevel level) {}
  }

  /** A question on top of everything, or a list to choose from. */
  interface PopUp {
    void draw();
  }

  private static String openPack = "";
  private static String openTab = "Buildings";

  final BuildingsTab buildings = new BuildingsTab(this);
  final LabelsTab labels = new LabelsTab(this);
  final PalettesTab palettes = new PalettesTab(this);
  final PreviewTab preview = new PreviewTab(this);
  final PackTab pack = new PackTab(this);
  private final List<Tab> tabs = List.of(labels, buildings, palettes, preview);
  private PopUp popUp;
  private String said = "";
  private boolean wrong;
  private int saidFor;
  private PackState drafted;
  private PackDraft draft;

  EditorScreen() {
    super("Pack editor");
  }

  static Workshop.Shown shown() {
    Workshop w = EditorMod.workshop();
    return w == null ? Workshop.Shown.NOTHING : w.shown();
  }

  /** Starts on the building the player was pointing at. */
  static void open(Minecraft mc) {
    if (shown().packs().isEmpty()) return;
    EditorScreen s = new EditorScreen();
    if (mc.hitResult instanceof BlockHitResult h) {
      Workshop.Name at = shown().at(h.getBlockPos());
      if (at != null) {
        openPack = at.pack();
        openTab = "Buildings";
        BuildingsTab.remember(at);
      }
    }
    var window = mc.getWindow();
    if (window.getGuiScaledWidth() < WIDTH_WANTED) {
      mc.options.guiScale().set(Math.max(1, window.getWidth() / WIDTH_WANTED));
      mc.resizeGui();
    }
    mc.gui.setScreen(s);
  }

  String packId() {
    var packs = shown().packs();
    if (!packs.containsKey(openPack)) openPack = packs.keySet().iterator().next();
    return openPack;
  }

  PackState state() {
    return shown().packs().get(packId());
  }

  PackDraft draft() {
    PackState now = state();
    if (drafted == null || !now.pack().equals(drafted.pack())) {
      drafted = now;
      draft = now.draft();
    }
    return draft;
  }

  Tab tab() {
    if (openTab.equals(pack.name)) return pack;
    return tabs.stream().filter(t -> t.name.equals(openTab)).findFirst().orElse(buildings);
  }

  void go(Tab to) {
    openTab = to.name;
    popUp = null;
  }

  /** Opens another pack, and stays on the same tab. */
  void use(String id) {
    openPack = id;
  }

  void then(Runnable task) {
    minecraft.execute(task);
  }

  void edit(UnaryOperator<PackState> change) {
    edit(change, () -> {});
  }

  /** Changes the pack, and then does what the menus need once they can see it. */
  void edit(UnaryOperator<PackState> change, Runnable after) {
    String id = packId();
    onServer(
        w -> {
          w.change(id, change);
          minecraft.execute(after);
        });
  }

  void onServer(Consumer<Workshop> task) {
    var server = minecraft.getSingleplayerServer();
    if (server == null) return;
    server.execute(
        () -> {
          Workshop w = EditorMod.workshop();
          if (w == null) return;
          try {
            task.accept(w);
          } catch (IllegalArgumentException refused) {
            minecraft.execute(() -> refused(refused.getMessage()));
          }
        });
  }

  @Override
  void refused(String why) {
    say(Character.toUpperCase(why.charAt(0)) + why.substring(1), true);
  }

  void say(String s, boolean wrong) {
    said = s;
    this.wrong = wrong;
    saidFor = 80;
  }

  void show(PopUp p) {
    popUp = p;
  }

  void close() {
    popUp = null;
  }

  int middle() {
    return RAIL + LIST;
  }

  int bottom() {
    return height - BOTTOM;
  }

  @Override
  void draw() {
    if (shown().packs().isEmpty()) return;
    Tab tab = tab();
    tab.draw();

    String id = packId();
    box(0, 0, width, TOP, Look.TOP);
    int x = PAD - 2;
    String name = draft().name();
    int wide = font.width(name) + 16;
    button(name, x, 4, wide, tab == pack ? Style.ON : Style.PLAIN, () -> go(pack));
    x += wide + 4;
    button("Undo", x, 4, 40, shown().undo().contains(id) ? Style.PLAIN : Style.OFF, this::undo);
    button(
        "Redo", x + 44, 4, 40, shown().redo().contains(id) ? Style.PLAIN : Style.OFF, this::redo);
    boolean changed = shown().unsavedPacks().contains(id);
    button("Save pack", width - 74, 4, 70, Style.GO, this::save);
    String state = saidFor > 0 ? said : changed ? "Not saved yet" : "";
    text(
        state, width - 82 - font.width(state), 9,
        saidFor <= 0 ? Look.YELLOW : wrong ? 0xFFFF9A8F : Look.TEXT);

    box(0, TOP, RAIL, height - TOP, Look.RAIL);
    int y = TOP + 6;
    for (Tab t : tabs) {
      boolean on = t == tab;
      if (on || hovers(0, y, RAIL, 20)) box(0, y, RAIL, 20, Look.ROW);
      if (on) box(0, y, 2, 20, Look.YELLOW);
      text(t.name, 9, y + 6, on ? 0xFFFFFFFF : Look.QUIET);
      spot(0, y, RAIL, 20, t.name, () -> go(t));
      y += 22;
    }
    box(RAIL, height - BOTTOM, width - RAIL, BOTTOM, Look.TOP);
    text(tab.hint(), RAIL + PAD, height - BOTTOM + 5, width - RAIL - 2 * PAD, Look.QUIET);

    if (popUp != null) {
      over();
      popUp.draw();
    }
  }

  private void save() {
    String id = packId();
    onServer(
        w -> {
          String saved = w.save(id);
          minecraft.execute(
              () -> {
                if (id.equals(openPack)) use(saved);
                say("Saved", false);
              });
        });
  }

  private void undo() {
    String id = packId();
    onServer(w -> w.undo(id));
  }

  private void redo() {
    String id = packId();
    onServer(w -> w.redo(id));
  }

  /** The panel on the right, under its title. Gives back where the first thing goes. */
  int panel(String title) {
    int x = width - SIDE;
    box(x, TOP, SIDE, height - TOP - BOTTOM, Look.PANEL);
    text(title, x + PAD, TOP + 10, SIDE - 2 * PAD, 0xFFFFFFFF);
    return TOP + 26;
  }

  /** A small heading over something in the panel. */
  int heading(String says, int x, int y) {
    text(says, x, y, Look.QUIET);
    return y + 12;
  }

  /** Copy and Delete, side by side. */
  void copyDelete(int y, Runnable copy, Runnable delete) {
    int x = width - SIDE + PAD;
    int half = (SIDE - 2 * PAD - 4) / 2;
    box(x, y - 6, SIDE - 2 * PAD, 1, Look.LINE);
    button("Copy", x, y, half, Style.PLAIN, copy);
    button("Delete", x + half + 4, y, half, Style.BAD, delete);
  }

  /** A row with its label, less, the number, and more. */
  void steps(String says, int y, int value, int least, Consumer<Integer> by) {
    int x = width - SIDE + PAD;
    int end = width - PAD;
    text(says, x, y + 5, Look.QUIET);
    String n = String.valueOf(value);
    button("-", end - 62, y, 18, value > least ? Style.PLAIN : Style.OFF, () -> by.accept(-1));
    text(n, end - 31 - font.width(n) / 2, y + 5, Look.TEXT);
    button("+", end - 18, y, 18, Style.PLAIN, () -> by.accept(1));
  }

  /** Asks before deleting something. */
  void ask(String title, String says, Runnable delete) {
    show(
        () -> {
          int w = 230;
          int tall = 62 + 10 * font.split(net.minecraft.network.chat.Component.literal(says), w - 24).size();
          int x = (width - w) / 2;
          int y = (height - tall) / 2;
          frame(x, y, w, tall);
          text(title, x + 12, y + 12, 0xFFFFFFFF);
          lines(says, x + 12, y + 26, w - 24, Look.QUIET);
          int half = (w - 28) / 2;
          button("Keep it", x + 12, y + tall - 28, half, Style.PLAIN, this::close);
          button(
              "Delete", x + 16 + half, y + tall - 28, half, Style.BAD,
              () -> {
                close();
                delete.run();
              });
        });
  }

  void frame(int x, int y, int w, int h) {
    box(x - 1, y - 1, w + 2, h + 2, Look.LINE);
    box(x, y, w, h, Look.TOP);
  }

  /** One thing to choose, with a color beside it or 0. */
  record Option(String says, int color, Runnable then) {}

  /** A searchable list on top of everything. */
  void choose(String title, List<Option> options) {
    String[] search = {""};
    scrollBack("choose");
    show(
        () -> {
          int w = 220;
          int h = Math.min(height - 60, 60 + options.size() * 18);
          int x = (width - w) / 2;
          int y = (height - h) / 2;
          frame(x, y, w, h);
          text(title, x + 10, y + 10, w - 40, 0xFFFFFFFF);
          button("\u00d7", x + w - 24, y + 5, 18, Style.PLAIN, this::close);
          field("choose search", x + 10, y + 28, w - 20, search[0], "Search", s -> search[0] = s, null);
          int at = scroll("choose", x + 10, y + 50, w - 20, h - 58);
          for (Option o : options) {
            if (!o.says.toLowerCase().contains(search[0].toLowerCase())) continue;
            option(o, x + 10, at, w - 26, false, () -> {
              close();
              o.then.run();
            });
            at += 18;
          }
          endScroll(at);
        });
  }

  void option(Option o, int x, int y, int w, boolean on, Runnable then) {
    line(x, y, w, 17, on, o.says, then);
    int in = 8;
    if (o.color != 0) {
      box(x + 7, y + 5, 7, 7, o.color);
      in = 20;
    }
    text(o.says, x + in, y + 5, w - in - 4, Look.TEXT);
  }

  List<Option> labelOptions(List<String> from, Consumer<String> then) {
    List<Option> out = new ArrayList<>();
    for (String l : from) out.add(new Option(l, color(l), () -> then.accept(l)));
    return out;
  }

  int color(String label) {
    return Look.color(draft().labels(), label);
  }

  static String count(int n, String one) {
    return n + " " + one + (n == 1 ? "" : "s");
  }

  /** A name nothing else has yet: with a number after it if need be. */
  static String free(String name, java.util.Collection<String> used) {
    String out = name;
    for (int i = 2; used.contains(out); i++) out = name + " " + i;
    return out;
  }

  @Override
  boolean clickedElsewhere(MouseButtonEvent e) {
    return tab().clicked(e);
  }

  boolean inWorld(double x, double y) {
    return popUp == null && y > TOP && y < bottom() && x > middle() && x < width - SIDE;
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
    if (super.mouseDragged(e, dx, dy)) return true;
    WorldView world = tab().world();
    if (world == null || !inWorld(e.x(), e.y())) return false;
    if (e.isRightMouse()) world.turn(dx, dy);
    else tab().dragged(e);
    return true;
  }

  @Override
  public boolean mouseScrolled(double x, double y, double sideways, double up) {
    if (super.mouseScrolled(x, y, sideways, up)) return true;
    WorldView world = tab().world();
    if (world == null || !inWorld(x, y)) return false;
    world.zoom(up);
    return true;
  }

  @Override
  public boolean keyPressed(KeyEvent e) {
    boolean saves =
        e.hasControlDownWithQuirk() && e.key() == com.mojang.blaze3d.platform.InputConstants.KEY_S;
    if (typing() && saves) leave();
    if (typing()) return super.keyPressed(e);
    if (e.isEscape()) {
      if (popUp != null) close();
      else tab().escape();
      return true;
    }
    if (e.hasControlDownWithQuirk()) {
      if (e.key() == com.mojang.blaze3d.platform.InputConstants.KEY_Z) {
        if (e.hasShiftDown()) redo();
        else undo();
        return true;
      }
      if (e.key() == com.mojang.blaze3d.platform.InputConstants.KEY_S) {
        save();
        return true;
      }
    }
    return super.keyPressed(e);
  }

  @Override
  public void tick() {
    if (shown().packs().isEmpty()) {
      onClose();
      return;
    }
    if (saidFor > 0) saidFor--;
    LocalPlayer me = minecraft.player;
    if (me == null) return;
    // Floating, so nobody falls while the menus are open.
    me.getAbilities().flying = true;
    me.onUpdateAbilities();
    me.setDeltaMovement(Vec3.ZERO);
    if (tab().world() != null) tab().world().hold(me);
  }

  /** The player's hand and hotbar would only be in the way. */
  @Override
  public void added() {
    super.added();
    if (!minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle();
  }

  @Override
  public void removed() {
    super.removed();
    if (minecraft.gui.hud.isHidden()) minecraft.gui.hud.toggle();
  }
}
