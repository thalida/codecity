package io.codecity.editor;

import io.codecity.core.pack.PackDraft;
import io.codecity.core.settings.WorldSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The menus: what they share, around whichever tab is open. */
final class EditorScreen extends Ui {
  static final int TOP = 26;
  static final int RAIL = 112;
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

    /** How much of the left is taken, before the world shows. */
    int left() {
      return RAIL + LIST;
    }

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

    /** A list hanging from its button leaves the rest as it was. */
    default boolean dims() {
      return true;
    }
  }

  private static String openPack = "";
  private static String openTab = "Buildings";
  private static boolean inSettings;

  final BuildingsTab buildings = new BuildingsTab(this);
  final LabelsTab labels = new LabelsTab(this);
  final PalettesTab palettes = new PalettesTab(this);
  final PreviewTab preview = new PreviewTab(this);
  final PackTab pack = new PackTab(this);
  final SettingsTab settings = new SettingsTab(this);
  private final List<Tab> parts = List.of(pack, buildings, labels, palettes, preview);
  private final PopUp packList =
      new PopUp() {
        @Override
        public void draw() {
          choosePack();
        }

        @Override
        public boolean dims() {
          return false;
        }
      };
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
        inSettings = false;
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
    if (inSettings) return settings;
    return parts.stream().filter(t -> t.name.equals(openTab)).findFirst().orElse(pack);
  }

  void go(Tab to) {
    inSettings = to == settings;
    if (!inSettings) openTab = to.name;
    popUp = null;
  }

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
    return tab().left();
  }

  int bottom() {
    return height - BOTTOM;
  }

  @Override
  void draw() {
    if (shown().packs().isEmpty()) return;
    Tab tab = tab();
    tab.draw();

    box(0, 0, width, TOP, Look.TOP);
    button("Settings", 4, 4, 64, inSettings ? Style.ON : Style.PLAIN, () -> go(settings));
    button("Packs", 72, 4, 52, inSettings ? Style.PLAIN : Style.ON, () -> inSettings = false);
    String id = packId();
    var city = EditorMod.city();
    boolean back = inSettings ? city.now().canUndo() : shown().undo().contains(id);
    boolean again = inSettings ? city.now().canRedo() : shown().redo().contains(id);
    button("Undo", width - 142, 4, 40, back ? Style.PLAIN : Style.OFF, this::undo);
    button("Redo", width - 98, 4, 40, again ? Style.PLAIN : Style.OFF, this::redo);
    button("Save", width - 54, 4, 50, Style.GO, this::save);
    boolean changed = city.unsaved() || !shown().unsavedPacks().isEmpty();
    String state = saidFor > 0 ? said : changed ? "Not saved yet" : "";
    text(
        state, width - 150 - font.width(state), 9,
        saidFor <= 0 ? Look.YELLOW : wrong ? 0xFFFF9A8F : Look.TEXT);

    if (!inSettings) pack();
    int from = inSettings ? 0 : RAIL;
    box(from, height - BOTTOM, width - from, BOTTOM, Look.TOP);
    text(tab.hint(), from + PAD, height - BOTTOM + 5, width - from - 2 * PAD, Look.QUIET);

    if (popUp != null) {
      over(popUp.dims());
      popUp.draw();
    }
  }

  /** The pack that's open, a way to open or add another, and the open one's parts. */
  private void pack() {
    box(0, TOP, RAIL, height - TOP, Look.RAIL);
    int w = RAIL - 2 * PAD;
    int y = TOP + 6;
    String name = font.plainSubstrByWidth(draft().name(), w - 24);
    button(name + "  \u25BC", PAD, y, w, Style.PLAIN, () -> show(packList));
    button("Add pack", PAD, y + 22, w, Style.GO, pack::add);
    y += 50;
    for (Tab t : parts) y = row(t.name, 9, y, t == tab(), () -> go(t));
  }

  /** Every pack, hanging from the button that shows the open one. */
  private void choosePack() {
    spot(0, 0, width, height, "", this::close);
    int w = RAIL - 2 * PAD;
    int y = TOP + 6 + BUTTON;
    var all = shown().packs();
    int tall = Math.min(all.size() * 20 + 4, bottom() - y);
    frame(PAD, y, w, tall);
    y = scroll("choose pack", PAD, y + 2, w, tall - 4);
    for (var e : all.entrySet()) {
      String id = e.getKey();
      String name = e.getValue().draft().name();
      line(PAD, y, w, 19, id.equals(packId()), name, () -> {
        close();
        openPack = id;
      });
      text(name, PAD + 8, y + 6, w - 16, Look.TEXT);
      y += 20;
    }
    endScroll(y);
  }

  private int row(String says, int in, int y, boolean on, Runnable then) {
    if (on || hovers(0, y, RAIL, 20)) box(0, y, RAIL, 20, Look.ROW);
    if (on) box(0, y, 2, 20, Look.YELLOW);
    text(says, in, y + 6, RAIL - in - PAD, on ? 0xFFFFFFFF : Look.TEXT);
    spot(0, y, RAIL, 20, says, then);
    return y + 21;
  }

  /** Everything that's changed, whichever screen it was on. */
  private void save() {
    EditorMod.city().save();
    onServer(
        w -> {
          for (String id : w.shown().unsavedPacks()) {
            String saved = w.save(id);
            minecraft.execute(
                () -> {
                  if (id.equals(openPack)) use(saved);
                });
          }
          minecraft.execute(() -> say("Saved", false));
        });
  }

  private void undo() {
    if (inSettings) {
      EditorMod.city().change(WorldSettings::undo);
      return;
    }
    String id = packId();
    onServer(w -> w.undo(id));
  }

  private void redo() {
    if (inSettings) {
      EditorMod.city().change(WorldSettings::redo);
      return;
    }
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
