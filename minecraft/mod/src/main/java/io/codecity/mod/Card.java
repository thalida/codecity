package io.codecity.mod;

import com.mojang.blaze3d.platform.Window;
import io.codecity.core.city.FileIcons;
import io.codecity.core.render.Shortened;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.AirNames;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.entity.state.AllayRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

/**
 * Draws every card the same way: a column of pictures on the left, and all words from one edge on.
 * Lines that belong together are right under each other, with the same room between those parts.
 */
@Environment(EnvType.CLIENT)
final class Card {
  private static final int WHITE = 0xFFFFFFFF;
  private static final String LEFT_OUT = "\u2026";
  /** How wide the column of pictures is, and a line of words high. */
  private static final int COLUMN = 16;
  private static final int LINE = 11;
  private static final int GAP = 6;
  /** The panel of the game's own notifications, how much of it is its edge, and the room inside. */
  private static final Identifier PANEL =
      Identifier.withDefaultNamespace("textures/gui/sprites/toast/advancement.png");
  private static final int PANEL_WIDE = 160;
  private static final int PANEL_HIGH = 32;
  private static final int CORNER = 4;
  private static final int INSIDE = 0xFF212121;
  private static final int EDGE = 8;
  /** One icon's part of the sheet, in pixels of any size, since only its share of it counts. */
  private static final int CELL = 128;

  /** How high a bar is, and the dark line around it. */
  private static final int BAR = 3;
  private static final int AROUND = 0xFF0C0C0C;
  /** How big the diamonds on a bar are, with the dark line around them. */
  private static final int DIAMOND = 11;

  private Card() {}

  /**
   * A picture in the left column.
   *
   * @param draw draws it from its upper left corner on
   */
  record Mark(int size, Consumer<GuiGraphicsExtractor> draw) {
    /** As big as the game draws items, and small enough for a line. */
    private static final int ITEM = 16;
    private static final int SMALL = 12;
    private static final int SQUARE = 7;
    private static final int ARROW = 9;
    private static final float ALLAY_TURNS = -25;
    /** How many blocks fit in the room for an allay, with wings and all. */
    private static final float ALLAY_BLOCKS = 0.8f;

    /** One of the icons of files, on its badge. */
    static Mark sheet(String icon, int color) {
      return new Mark(
          COLUMN,
          g -> {
            spot(g, FileIcons.BADGE, WHITE);
            spot(g, FileIcons.spot(icon), color);
          });
    }

    private static void spot(GuiGraphicsExtractor g, FileIcons.Spot s, int color) {
      int wide = Math.round(CELL / (s.right() - s.left()));
      int high = Math.round(CELL / (s.bottom() - s.top()));
      g.blit(
          GuiPipeline.TEXTURED, IconRenderer.SHEET, 0, 0, s.left() * wide, s.top() * high, COLUMN,
          COLUMN, CELL, CELL, wide, high, color);
    }

    /** One of the game's own items, or null for an empty name. */
    static Mark item(String name) {
      if (name.isEmpty()) return null;
      return new Mark(
          SMALL,
          g -> {
            g.pose().pushMatrix();
            g.pose().scale((float) SMALL / ITEM);
            g.fakeItem(AirNames.item(name).getDefaultInstance(), 0, 0);
            g.pose().popMatrix();
          });
    }

    /** A block with something flat lying on top of it. */
    static Mark under(String block, String cover) {
      Mark one = item(block);
      Mark other = item(cover);
      return new Mark(
          SMALL,
          g -> {
            one.draw.accept(g);
            // How tall the side of a block is on the game's screens, seen from half above.
            double high = SMALL * 0.625 * Math.cos(Math.toRadians(30));
            at(g, 0, (float) -high, 1, other.draw);
          });
    }

    static Mark square(int color, int edge) {
      return new Mark(
          SQUARE,
          g -> {
            g.fill(0, 0, SQUARE, SQUARE, edge);
            g.fill(1, 1, SQUARE - 1, SQUARE - 1, color);
          });
    }

    /** @param turn how far to turn clockwise to go where it points, in degrees */
    static Mark arrow(double turn, int color) {
      return new Mark(
          ARROW,
          g -> {
            g.pose().pushMatrix();
            g.pose().translate(ARROW / 2f, ARROW / 2f);
            g.pose().rotate((float) Math.toRadians(turn));
            g.pose().translate(-0.5f, 0);
            for (int i = 0; i < 4; i++) g.fill(-i, i - 4, i + 1, i - 3, color);
            g.fill(0, 0, 1, 5, color);
            g.pose().popMatrix();
          });
    }

    /** One of those that fly around trees, drawn by the game as it draws mobs on its screens. */
    static Mark allay() {
      return new Mark(COLUMN, Mark::allay);
    }

    private static void allay(GuiGraphicsExtractor g) {
      AllayRenderState state = new AllayRenderState();
      state.entityType = EntityTypes.ALLAY;
      state.bodyRot = 180 + ALLAY_TURNS;
      state.boundingBoxHeight = EntityTypes.ALLAY.getHeight();
      // The game places these on the whole screen, not on what is moved and scaled.
      float scale = g.pose().m00();
      Vector2f at = g.pose().transformPosition(COLUMN / 2f, COLUMN / 2f, new Vector2f());
      int half = Math.round(COLUMN * scale / 2);
      int x = Math.round(at.x);
      int y = Math.round(at.y);
      g.entity(
          state, COLUMN * scale / ALLAY_BLOCKS,
          new Vector3f(0, state.boundingBoxHeight / 2, 0), new Quaternionf().rotateZ(Mth.PI), null,
          x - half, y - half, x + half, y + half);
    }
  }

  /**
   * A diamond along a bar.
   *
   * @param at where, from 0 to 1
   * @param ahead how many steps past the one that was reached last, or 0 or less if it was too
   */
  record Step(int color, double at, int ahead) {
    /** How clear it is, from 0 to 1. The one that comes next stands out from those after it. */
    private double clear() {
      if (ahead <= 0) return 1;
      return ahead == 1 ? SettingsLoader.fileCardAhead() : SettingsLoader.fileCardDim();
    }

    /** Cut like the gem: its upper half catches the light. */
    private void draw(GuiGraphicsExtractor g) {
      int middle = DIAMOND / 2;
      diamond(g, middle, AROUND, AROUND);
      int lit = ARGB.srgbLerp((float) clear(), INSIDE, ARGB.opaque(color));
      g.pose().translate(1, 1);
      diamond(g, middle - 1, lit, ARGB.scaleRGB(lit, 0.7f));
    }

    private static void diamond(GuiGraphicsExtractor g, int half, int upper, int lower) {
      for (int y = 0; y <= 2 * half; y++) {
        int wide = half - Math.abs(half - y);
        g.fill(half - wide, y, half + wide + 1, y + 1, y <= half ? upper : lower);
      }
    }
  }

  /**
   * A line that fills up, with a diamond for each step along it.
   *
   * @param full how far it is filled, from 0 to 1
   */
  record Bar(List<Step> steps, double full) {
    private int high() {
      return DIAMOND;
    }

    /** The least it has to be long, so there's half a diamond's room between any two. */
    private int least() {
      double closest = 1;
      for (int i = 1; i < steps.size(); i++)
        closest = Math.min(closest, steps.get(i).at - steps.get(i - 1).at);
      return high() + (int) Math.ceil(1.5 * high() / closest);
    }

    private void draw(GuiGraphicsExtractor g, int wide) {
      int edge = high() / 2;
      int long_ = wide - 2 * edge;
      int y = (high() - BAR) / 2;
      g.fill(edge - 1, y - 1, wide - edge + 1, y + BAR + 1, AROUND);
      g.fill(
          edge, y, edge + (int) Math.round(long_ * full), y + BAR, SettingsLoader.fileCardBar());
      for (Step s : steps)
        at(g, (float) (edge + long_ * s.at - DIAMOND / 2.0), 0, 1, s::draw);
    }
  }

  /**
   * One line.
   *
   * @param mark next to it, or null
   * @param size how big it is, as a share of the card's other text
   * @param bar goes here instead of words, or null
   */
  record Row(Mark mark, String says, int color, double size, Bar bar) {
    Row(Mark mark, String says, int color, double size) {
      this(mark, says, color, size, null);
    }

    static Row of(Bar bar) {
      return new Row(null, "", 0, 1, bar);
    }

    static Row of(String says, int color) {
      return new Row(null, says, color, 1);
    }

    /** @param room how long it can be, in the font's own pixels */
    private Row within(double room) {
      if (bar != null) return this;
      Font font = Minecraft.getInstance().font;
      return new Row(mark, Shortened.of(says, room, font::width), color, size);
    }

    /** How high it is with letters this many times as big. */
    private int high(float bigger) {
      // A taller picture reaches a bit over and under its line, so lines stay evenly apart.
      return bar != null ? bar.high() + 2 : (int) Math.ceil(LINE * bigger);
    }
  }

  /** A line where it goes, from the first line on. */
  private record Placed(Row row, float bigger, int y, int high) {}

  /** How long a line can be before it doesn't fit, in the font's own pixels. */
  static int widest(GuiGraphicsExtractor g, int room, double size) {
    double text = scale(SettingsLoader.fileCardSize());
    return (int) (words(g, room, text) / beside(size, text));
  }

  /** How many of the font's own pixels fit in this many letter heights. */
  static double pixels(double high, double size) {
    return high * LINE / beside(size, scale(SettingsLoader.fileCardSize()));
  }

  private static double words(GuiGraphicsExtractor g, int room, double text) {
    double most = Math.min(room, g.guiWidth() * SettingsLoader.fileCardWidest()) / text;
    return Math.max(1, most - 2 * EDGE - COLUMN - GAP);
  }

  /**
   * One card.
   *
   * @param icon of what it's about, next to its first lines, or null
   * @param parts from top to bottom. One without lines isn't there
   * @param steady whether it is always as wide as the settings say, whatever its lines need
   */
  record Side(Mark icon, List<List<Row>> parts, boolean steady) {
    boolean isEmpty() {
      return parts.stream().allMatch(List::isEmpty);
    }
  }

  /** A card's lines where they go, and how much room they take. */
  private record Laid(Mark icon, List<Placed> lines, double words, int high, boolean steady) {
    /** @param most how long a line can be. One that is longer loses its middle */
    static Laid of(Side side, double most, double text) {
      Font font = Minecraft.getInstance().font;
      int apart = (int) Math.round(LINE * SettingsLoader.fileCardRoom());
      List<Placed> lines = new ArrayList<>();
      double words = 0;
      int y = 0;
      for (List<Row> part : side.parts) {
        if (part.isEmpty()) continue;
        if (y > 0) y += apart;
        for (Row row : part) {
          float bigger = beside(row.size, text);
          Row fits = row.within(most / bigger);
          lines.add(new Placed(fits, bigger, y, row.high(bigger)));
          words =
              Math.max(words, row.bar == null ? font.width(fits.says) * bigger : row.bar.least());
          y += row.high(bigger);
        }
        // Every part ends with its letters, so the room after each is the same.
        y -= LINE - font.lineHeight;
      }
      return new Laid(
          side.icon, lines, words, 2 * EDGE + Math.max(side.icon == null ? 0 : COLUMN, y),
          side.steady);
    }

    /** Leaves out the last lines of its longest part until it is no higher than this. */
    static Laid of(Side side, double most, double text, double tallest) {
      Laid all = of(side, most, text);
      List<Row> longest =
          side.parts.stream().max(Comparator.comparingInt(List::size)).orElse(List.of());
      for (int gone = 2; all.high > tallest && gone < longest.size(); gone++) {
        List<Row> some = new ArrayList<>(longest.subList(0, longest.size() - gone));
        Row last = longest.getLast();
        some.add(Row.of(last.mark == null ? LEFT_OUT : "and " + gone + " more", last.color));
        List<List<Row>> parts = new ArrayList<>(side.parts);
        parts.set(parts.indexOf(longest), some);
        all = of(new Side(side.icon, parts, side.steady), most, text);
      }
      return all;
    }

    void draw(GuiGraphicsExtractor g, int wide) {
      Font font = Minecraft.getInstance().font;
      g.pose().pushMatrix();
      panel(g, wide, high);
      g.pose().translate(EDGE, EDGE);
      if (icon != null) icon.draw.accept(g);
      for (Placed p : lines) {
        Mark mark = p.row.mark;
        if (mark != null) {
          // Letters have a pixel of room over them and two under.
          float over = (p.high - mark.size) / 2f - 1;
          at(g, (COLUMN - mark.size) / 2f, p.y + over, 1, mark.draw);
        }
        at(
            g, COLUMN + GAP, p.y + (p.row.bar == null ? (p.high - LINE * p.bigger) / 2 : 0),
            p.row.bar == null ? p.bigger : 1,
            to -> {
              if (p.row.bar == null) to.text(font, p.row.says, 0, 0, p.row.color, false);
              else p.row.bar.draw(to, wide - 2 * EDGE - COLUMN - GAP);
            });
      }
      g.pose().popMatrix();
    }
  }

  /**
   * Draws two cards under each other where the settings put them in their room. The first grows
   * with its lines, but is never narrower than the second.
   *
   * @param hidden how much of the second is still behind the first, from 0 to 1
   */
  static void draw(
      GuiGraphicsExtractor g, List<Side> sides, int left, int top, int room, double hidden) {
    double text = scale(SettingsLoader.fileCardSize());
    double most = words(g, room, text);
    double least = Math.min(most, SettingsLoader.fileCardLooksWide() * LINE);
    float size = (float) text;
    double tallest = g.guiHeight() * SettingsLoader.fileCardTallest() / text;
    List<Laid> cards = new ArrayList<>();
    // From the last on, as the first gets what room is left, and at least half of it.
    double spare = tallest;
    for (Side s : sides.reversed()) {
      if (s.isEmpty()) continue;
      double high = s.steady ? tallest : Math.max(tallest / 2, spare);
      Laid card = Laid.of(s, s.steady ? least : most, text, high);
      cards.addFirst(card);
      spare -= card.high + SettingsLoader.fileCardApart();
    }
    g.pose().pushMatrix();
    g.pose().translate(left, top);
    for (int i = 0; i < cards.size(); i++) {
      Laid card = cards.get(i);
      double words = card.steady ? least : Math.max(card.words, cards.size() > 1 ? least : 0);
      int wide = 2 * EDGE + COLUMN + GAP + (int) Math.ceil(words);
      double tall = card.high * size;
      g.pose().pushMatrix();
      g.pose().translate((float) ((room - wide * size) * SettingsLoader.fileCardPlace()), 0);
      // It comes down from under the edge of the one before it, and shows nowhere over that.
      boolean partly = i > 0 && hidden > 0;
      if (partly) {
        g.enableScissor(0, 0, (int) Math.ceil(wide * size), (int) Math.ceil(tall));
        g.pose().translate(0, (float) (-hidden * tall));
      }
      g.pose().scale(size, size);
      if (i == 0 || hidden < 1) card.draw(g, wide);
      if (partly) g.disableScissor();
      g.pose().popMatrix();
      g.pose().translate(0, (float) (tall + SettingsLoader.fileCardApart() * size));
    }
    g.pose().popMatrix();
  }

  /** Starts on a whole pixel of the screen, as small letters lose parts between two. */
  private static void at(
      GuiGraphicsExtractor g, float x, float y, float size, Consumer<GuiGraphicsExtractor> draw) {
    g.pose().pushMatrix();
    g.pose().translate(x, y);
    double pixels = Minecraft.getInstance().getWindow().getGuiScale();
    Vector2f on = g.pose().transformPosition(0, 0, new Vector2f());
    g.pose().translate(
        (float) (Math.round(on.x * pixels) / pixels - on.x) / g.pose().m00(),
        (float) (Math.round(on.y * pixels) / pixels - on.y) / g.pose().m11());
    g.pose().scale(size, size);
    draw.accept(g);
    g.pose().popMatrix();
  }

  /** How many times bigger than the card's text something this share of its size is. */
  private static float beside(double share, double text) {
    return (float) (scale(SettingsLoader.fileCardSize() * share) / text);
  }

  /**
   * How much to scale text for a line that is this many hundredths of the window's height. At a
   * whole number of pixels, which keeps letters sharp.
   */
  private static double scale(double size) {
    Window window = Minecraft.getInstance().getWindow();
    double pixels = window.getHeight() * size / 100 / LINE;
    return Math.max(1, Math.round(pixels)) / (double) window.getGuiScale();
  }

  /** The game's own notification at any size: only its middle repeats, never its edge. */
  private static void panel(GuiGraphicsExtractor g, int wide, int high) {
    for (int[] y : parts(high, PANEL_HIGH))
      for (int[] x : parts(wide, PANEL_WIDE))
        g.blit(
            GuiPipeline.TEXTURED, PANEL, x[0], y[0], x[1], y[1], x[2], y[2], PANEL_WIDE,
            PANEL_HIGH);
  }

  /** Where each part goes, where it comes from in the panel, and how long it is. */
  private static List<int[]> parts(int length, int panel) {
    List<int[]> out = new ArrayList<>();
    int middle = panel - 2 * CORNER;
    out.add(new int[] {0, 0, CORNER});
    for (int at = CORNER; at < length - CORNER; at += middle)
      out.add(new int[] {at, CORNER, Math.min(middle, length - CORNER - at)});
    out.add(new int[] {length - CORNER, panel - CORNER, CORNER});
    return out;
  }
}
