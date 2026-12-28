package io.codecity.editor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * A screen drawn afresh each frame from what the pack says at that moment, so nothing on it can be
 * out of date. Drawing something clickable also says what the click does.
 */
abstract class Ui extends Screen {
  static final int BUTTON = 18;

  enum Style {
    PLAIN(0xFF454D59, 0xFF66707E, 0xFF2C323A, 0xFFFFFFFF),
    GO(0xFF4F8F35, 0xFF78BB5B, 0xFF33641F, 0xFFFFFFFF),
    BAD(0xFFA83A3A, 0xFFD06A6A, 0xFF6F2020, 0xFFFFFFFF),
    ON(0xFFFFD84A, 0xFFFFE994, 0xFFB8962A, 0xFF1D1600),
    OFF(0xFF343B45, 0xFF3E4651, 0xFF272D35, 0xFF8B95A2);

    final int fill;
    final int top;
    final int bottom;
    final int text;

    Style(int fill, int top, int bottom, int text) {
      this.fill = fill;
      this.top = top;
      this.bottom = bottom;
      this.text = text;
    }
  }

  /** Something to click. */
  record Spot(int x, int y, int w, int h, int layer, String says, Runnable then) {
    boolean has(double mx, double my) {
      return mx >= x && my >= y && mx < x + w && my < y + h;
    }
  }

  private static final class Field {
    EditBox box;
    Consumer<String> done;
    String given = "";
    int layer;
    boolean live;
  }

  /** A part that scrolls. */
  private record Area(String id, int x, int y, int w, int h, int layer) {
    boolean has(double mx, double my) {
      return mx >= x && my >= y && mx < x + w && my < y + h;
    }
  }

  private final List<Spot> spots = new ArrayList<>();
  private final List<Area> areas = new ArrayList<>();
  private final Map<String, Integer> scrolled = new HashMap<>();
  private final Map<String, Integer> longest = new HashMap<>();
  private final Map<String, Field> fields = new HashMap<>();
  private Area inside;
  private String pulling;
  private int layer;
  private int topLayer;
  private String tip;
  GuiGraphicsExtractor g;

  Ui(String title) {
    super(Component.literal(title));
  }

  abstract void draw();

  /** What clicking does where nothing was drawn. */
  abstract boolean clickedElsewhere(MouseButtonEvent e);

  List<Spot> spots() {
    return spots;
  }

  @Override
  public final void extractRenderState(GuiGraphicsExtractor to) {
    g = to;
    spots.clear();
    areas.clear();
    tip = null;
    layer = 0;
    int above = topLayer;
    topLayer = 0;
    Set<String> gone = new HashSet<>(fields.keySet());
    fields.values().forEach(f -> f.live = false);
    // Things under a pop-up shouldn't light up, and it's only drawn after them.
    under = above;
    draw();
    for (String id : gone)
      if (!fields.get(id).live) removeWidget(fields.remove(id).box);
    if (tip != null) g.setTooltipForNextFrame(Component.literal(tip), g.mouseX(), g.mouseY());
  }

  private int under;

  @Override
  public void extractBackground(GuiGraphicsExtractor g) {}

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  /** Everything drawn after this is above, and takes every click. */
  void over(boolean dims) {
    layer++;
    topLayer = layer;
    g.nextStratum();
    if (dims) g.fill(0, 0, width, height, 0x99000000);
  }

  boolean hovers(int x, int y, int w, int h) {
    return layer >= under && hits(x, y, w, h, g.mouseX(), g.mouseY());
  }

  private boolean hits(int x, int y, int w, int h, double mx, double my) {
    return mx >= x && my >= y && mx < x + w && my < y + h
        && (inside == null || inside.has(mx, my));
  }

  void spot(int x, int y, int w, int h, String says, Runnable then) {
    if (inside != null) {
      int low = Math.max(y, inside.y);
      int high = Math.min(y + h, inside.y + inside.h);
      if (high <= low) return;
      y = low;
      h = high - low;
    }
    spots.add(new Spot(x, y, w, h, layer, says, then));
  }

  void box(int x, int y, int w, int h, int color) {
    g.fill(x, y, x + w, y + h, color);
  }

  void text(String s, int x, int y, int color) {
    g.text(font, s, x, y, color, false);
  }

  /** Cuts long words short, and shows them whole under the mouse. */
  void text(String s, int x, int y, int room, int color) {
    if (font.width(s) <= room) {
      text(s, x, y, color);
      return;
    }
    text(font.plainSubstrByWidth(s, room - font.width("...")) + "...", x, y, color);
    if (hovers(x, y - 4, room, 16)) tip = s;
  }

  void tip(String s, int x, int y, int w, int h) {
    if (hovers(x, y, w, h)) tip = s;
  }

  /** Text over as many lines as it needs. Gives back where the next thing goes. */
  int lines(String s, int x, int y, int room, int color) {
    for (var line : font.split(Component.literal(s), room)) {
      g.text(font, line, x, y, color, false);
      y += 10;
    }
    return y;
  }

  void button(String says, int x, int y, int w, Style style, Runnable then) {
    box(x, y, w, BUTTON, style.fill);
    box(x, y, w, 1, style.top);
    box(x, y + BUTTON - 1, w, 1, style.bottom);
    if (style != Style.OFF && hovers(x, y, w, BUTTON)) box(x, y, w, BUTTON, 0x22FFFFFF);
    text(says, x + (w - font.width(says)) / 2, y + 5, style.text);
    if (style != Style.OFF) spot(x, y, w, BUTTON, says, then);
  }

  /** A line in a list, marked at its left when it's the one that's open. */
  void line(int x, int y, int w, int h, boolean on, String says, Runnable then) {
    box(x, y, w, h, on ? Look.ROW_ON : hovers(x, y, w, h) ? Look.ROW_HOVER : Look.ROW);
    if (on) box(x, y, 2, h, Look.YELLOW);
    spot(x, y, w, h, says, then);
  }

  /** Two buttons side by side, with the one that's on lit up. */
  void dayOrNight(int x, int y, int w, boolean night, Consumer<Boolean> to) {
    int half = (w - 4) / 2;
    button("Day", x, y, half, night ? Style.PLAIN : Style.ON, () -> to.accept(false));
    button("Night", x + half + 4, y, half, night ? Style.ON : Style.PLAIN, () -> to.accept(true));
  }

  /** The value goes to {@code each} while typing, or to {@code done} on Enter or leaving. */
  void field(
      String id, int x, int y, int w, String value, String hint, Consumer<String> each,
      Consumer<String> done) {
    Field f = fields.get(id);
    if (f == null) {
      f = new Field();
      f.box = new EditBox(font, x + 5, y + 5, w - 10, 10, Component.literal(id));
      f.box.setBordered(false);
      f.box.setTextShadow(false);
      f.box.setMaxLength(200);
      f.box.setHint(Component.literal(hint).withColor(Look.HINT));
      f.box.setValue(value);
      f.box.moveCursorToStart(false);
      f.given = value;
      fields.put(id, f);
      addWidget(f.box);
    } else if (!f.given.equals(value)) {
      // Something else changed it: undo, or another building opening.
      f.given = value;
      if (!f.box.getValue().equals(value)) f.box.setValue(value);
      f.box.moveCursorToStart(false);
    }
    f.box.setResponder(each == null ? s -> {} : each);
    f.box.setRectangle(w - 10, 10, x + 5, y + 5);
    f.done = done;
    f.layer = layer;
    f.live = true;
    box(x, y, w, BUTTON, f.box.isFocused() ? Look.YELLOW : Look.LINE);
    box(x + 1, y + 1, w - 2, BUTTON - 2, Look.FIELD);
    f.box.extractRenderState(g);
    spot(x, y, w, BUTTON, id, null);
  }

  String typed(String id) {
    Field f = fields.get(id);
    return f == null ? "" : f.box.getValue();
  }

  void type(String id, String value) {
    Field f = fields.get(id);
    if (f != null) f.box.setValue(value);
      f.box.moveCursorToStart(false);
  }

  /** Says why something typed can't be used. */
  abstract void refused(String why);

  final void leave() {
    for (Field f : List.copyOf(fields.values()))
      if (f.box.isFocused()) {
        f.box.setFocused(false);
        finish(f);
      }
    setFocused(null);
  }

  private void finish(Field f) {
    if (f.done != null && !f.box.getValue().equals(f.given))
      try {
        f.done.accept(f.box.getValue().strip());
      } catch (IllegalArgumentException e) {
        refused(e.getMessage());
      }
    // Matches no value, so the box shows what the pack really has if the new one was refused.
    if (f.done != null) f.given = "\0";
  }

  /** Starts a part that scrolls, and gives back where its first thing goes. */
  int scroll(String id, int x, int y, int w, int h) {
    inside = new Area(id, x, y, w, h, layer);
    areas.add(inside);
    g.enableScissor(x, y, x + w, y + h);
    return y - scrolled.getOrDefault(id, 0);
  }

  /** Ends it, given where the last thing ended. */
  void endScroll(int end) {
    Area a = inside;
    int long_ = end - (a.y - scrolled.getOrDefault(a.id, 0));
    longest.put(a.id, long_);
    scrollTo(a, scrolled.getOrDefault(a.id, 0));
    inside = null;
    g.disableScissor();
    if (long_ <= a.h) return;
    int bar = Math.max(12, a.h * a.h / long_);
    int at = a.y + (a.h - bar) * scrolled.get(a.id) / (long_ - a.h);
    box(a.x + a.w - 4, a.y, 4, a.h, Look.FIELD);
    box(a.x + a.w - 4, at, 4, bar, Look.BAR);
  }

  private void scrollTo(Area a, int to) {
    scrolled.put(a.id, Math.clamp(to, 0, Math.max(0, longest.getOrDefault(a.id, 0) - a.h)));
  }

  void scrollBack(String id) {
    scrolled.remove(id);
  }

  /** Brings something into view, given how far down its list it is. */
  void reveal(String id, int down, int tall, int room) {
    int now = scrolled.getOrDefault(id, 0);
    if (down < now || down + tall > now + room) scrolled.put(id, Math.max(0, down - room / 2));
  }

  void click() {
    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
  }

  @Override
  public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
    if (e.isLeftMouse())
      for (Area a : areas.reversed())
        if (a.layer == topLayer && a.has(e.x(), e.y()) && e.x() >= a.x + a.w - 5
            && longest.getOrDefault(a.id, 0) > a.h) {
          pulling = a.id;
          return true;
        }
    for (Spot s : spots.reversed()) {
      if (s.layer != topLayer || !s.has(e.x(), e.y())) continue;
      if (!e.isLeftMouse()) return true;
      Field f = s.then == null ? fields.get(s.says) : null;
      if (f == null || !f.box.isFocused()) leave();
      if (f == null) {
        click();
        s.then.run();
      } else {
        setFocused(f.box);
        f.box.setFocused(true);
        f.box.mouseClicked(e, twice);
      }
      return true;
    }
    leave();
    return topLayer > 0 || clickedElsewhere(e);
  }

  @Override
  public boolean mouseReleased(MouseButtonEvent e) {
    pulling = null;
    return super.mouseReleased(e);
  }

  @Override
  public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
    if (pulling == null) return false;
    for (Area a : areas)
      if (a.id.equals(pulling)) {
        int long_ = longest.get(a.id);
        int bar = Math.max(12, a.h * a.h / long_);
        double part = (e.y() - a.y - bar / 2.0) / (a.h - bar);
        scrollTo(a, (int) (part * (long_ - a.h)));
      }
    return true;
  }

  @Override
  public boolean mouseScrolled(double x, double y, double sideways, double up) {
    for (Area a : areas.reversed())
      if (a.layer == topLayer && a.has(x, y)) {
        scrollTo(a, scrolled.getOrDefault(a.id, 0) - (int) (up * 24));
        return true;
      }
    return topLayer > 0;
  }

  static int number(String s) {
    try {
      return Math.max(0, Integer.parseInt(s.replace("%", "").strip()));
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("that needs a number", e);
    }
  }

  static double decimal(String s) {
    try {
      return Double.parseDouble(s);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("that isn't a number", e);
    }
  }

  boolean typing() {
    return fields.values().stream().anyMatch(f -> f.box.isFocused());
  }

  @Override
  public boolean keyPressed(KeyEvent e) {
    for (Field f : List.copyOf(fields.values()))
      if (f.box.isFocused()) {
        if (e.isEscape() || e.isConfirmation() && e.key() != 32 && e.key() != 44) {
          leave();
          return true;
        }
        f.box.keyPressed(e);
        return true;
      }
    return super.keyPressed(e);
  }
}
