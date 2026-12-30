package io.codecity.mod;

import com.mojang.blaze3d.platform.Window;
import io.codecity.core.city.FileIcons;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.mod.pack.AirNames;
import java.util.ArrayList;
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
  private static final int EDGE = 8;
  /** One icon's part of the sheet, in pixels of any size, since only its share of it counts. */
  private static final int CELL = 128;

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
   * One line.
   *
   * @param mark next to it, or null
   * @param size how big it is, as a share of the card's other text
   */
  record Row(Mark mark, String says, int color, double size) {
    static Row of(String says, int color) {
      return new Row(null, says, color, 1);
    }

    /** How high it is with letters this many times as big. */
    private int high(float bigger) {
      int letters = (int) Math.ceil(LINE * bigger);
      return mark == null ? letters : Math.max(letters, mark.size + 1);
    }
  }

  /** A line where it goes, from the first line on. */
  private record Placed(Row row, float bigger, int y, int high) {}

  /** How long a line can be before it gets smaller letters, in the font's own pixels. */
  static int widest(GuiGraphicsExtractor g, int room, double size) {
    double text = scale(SettingsLoader.fileCardSize());
    return (int) (words(g, room, text) / beside(size, text));
  }

  private static double words(GuiGraphicsExtractor g, int room, double text) {
    double most = Math.min(room, g.guiWidth() * SettingsLoader.fileCardWidest()) / text;
    return Math.max(1, most - 2 * EDGE - COLUMN - GAP);
  }

  /**
   * Where the settings put it in its room, made smaller if it's too tall. A line that is too long
   * gets smaller on its own.
   *
   * @param icon of what the card is about, next to its first lines
   * @param parts from top to bottom. One without lines isn't there
   */
  static void draw(
      GuiGraphicsExtractor g, Mark icon, List<List<Row>> parts, int left, int top, int room) {
    Font font = Minecraft.getInstance().font;
    double text = scale(SettingsLoader.fileCardSize());
    double most = words(g, room, text);
    int apart = (int) Math.round(LINE * SettingsLoader.fileCardRoom());
    List<Placed> placed = new ArrayList<>();
    double words = 0;
    int y = 0;
    for (List<Row> part : parts) {
      if (part.isEmpty()) continue;
      if (y > 0) y += apart;
      for (Row row : part) {
        float bigger = beside(row.size, text);
        double wide = font.width(row.says);
        float fits = size(bigger, most / wide, text);
        placed.add(new Placed(row, fits, y, row.high(bigger)));
        words = Math.max(words, wide * fits);
        y += row.high(bigger);
      }
      // Every part ends with its letters, so the room after each is the same.
      y -= LINE - font.lineHeight;
    }
    int wide = 2 * EDGE + COLUMN + GAP + (int) Math.ceil(words);
    int high = 2 * EDGE + Math.max(COLUMN, y);
    double tallest = g.guiHeight() * SettingsLoader.fileCardTallest() / high;
    float size = size((float) text, Math.min(tallest, (double) room / wide), 1);
    double free = room - wide * size;
    g.pose().pushMatrix();
    g.pose().translate((float) (left + free * SettingsLoader.fileCardPlace()), top);
    g.pose().scale(size, size);
    panel(g, wide, high);
    g.pose().translate(EDGE, EDGE);
    icon.draw.accept(g);
    for (Placed p : placed) {
      Mark mark = p.row.mark;
      if (mark != null) {
        // Letters have a pixel of room over them and two under.
        float over = (p.high - mark.size) / 2f - 1;
        at(g, (COLUMN - mark.size) / 2f, p.y + over, 1, mark.draw);
      }
      at(
          g, COLUMN + GAP, p.y + (p.high - LINE * p.bigger) / 2, p.bigger,
          to -> to.text(font, p.row.says, 0, 0, p.row.color, false));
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

  /**
   * The size asked for, or the biggest sharp one that still fits.
   *
   * @param inside how big what it's in is drawn
   */
  private static float size(float wanted, double most, double inside) {
    if (most >= wanted) return wanted;
    double pixels = Minecraft.getInstance().getWindow().getGuiScale() * inside;
    double fits = Math.floor(most * pixels) / pixels;
    return (float) (fits > 0 ? fits : most);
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
