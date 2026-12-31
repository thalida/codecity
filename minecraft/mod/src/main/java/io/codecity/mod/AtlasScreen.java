package io.codecity.mod;

import com.mojang.blaze3d.platform.InputConstants;
import io.codecity.core.city.FileFacts;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.client.RepoSearch;
import io.codecity.core.render.CityMap;
import io.codecity.core.settings.SettingsLoader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** The atlas: the map of every city side by side, and a line to go to any repo. */
@Environment(EnvType.CLIENT)
final class AtlasScreen extends Screen {
  private static final int AWAY = 8;
  private static final int LINE = 20;
  private static final int GO = 60;
  private static final int ARROW = 20;
  /** How many cities are side by side, where there is room for them. */
  private static final int IN_ROW = 5;
  private static final int APART = 6;
  private static final int NAME = 13;
  private static final float SMALLEST = 0.5f;
  private static final int LONGEST = 512;

  private static final String HINT = "Enter a repo URL or owner/repo";

  private static final int WRONG = ARGB.opaque(0xFF7070);
  private static final int LIT = ARGB.opaque(0xFFD24A);
  private static final int SOFT = ARGB.opaque(0xA0A0A0);

  private final List<Atlas.City> cities;
  private final List<City> shown = new ArrayList<>();
  private final Set<Integer> asked = new HashSet<>();
  private final Map<Integer, CityMap> maps = new HashMap<>();
  private EditBox line;
  private Button go;
  private Button back;
  private Button on;
  private String typed = "";
  private int page;
  private int last;
  /** What went wrong the last time. */
  private String says = "";

  private static final int ROW = 14;
  private static final int PAD = 4;
  private static final RepoSearch GITHUB = RepoSearch.onGitHub();
  /** Repos that what was typed may be the start of, and the one picked with the keys, or -1. */
  private List<RepoSearch.Found> found = List.of();
  private int picked = -1;
  /** What to look for next, and as of when, in milliseconds. */
  private String asks = "";
  private long asksAt;

  private int top;
  private int wide;
  private int high;

  private AtlasScreen(List<Atlas.City> cities) {
    super(Component.literal(Atlas.NAME));
    this.cities = cities;
  }

  static void start() {
    ClientPlayNetworking.registerGlobalReceiver(
        Atlas.Opened.TYPE,
        (atlas, context) -> context.client().gui.setScreen(new AtlasScreen(atlas.cities())));
    ClientPlayNetworking.registerGlobalReceiver(
        Atlas.Shown.TYPE,
        (city, context) -> {
          if (context.client().gui.screen() instanceof AtlasScreen open)
            open.maps.put(city.number(), city.map());
        });
  }

  /** Someone who was on their way stays here. @param why empty if they got there */
  void stuck(String why) {
    says = why;
  }

  @Override
  protected void init() {
    wide = width - 2 * AWAY;
    top = AWAY + LINE + APART;
    high = height - top - AWAY - ARROW;
    line =
        new EditBox(
            font, AWAY, AWAY, wide - GO - APART / 2, LINE, Component.literal(HINT));
    line.setMaxLength(LONGEST);
    line.setValue(typed);
    suggest();
    line.setResponder(
        text -> {
          typed = text;
          says = "";
          suggest();
          allow();
          found = List.of();
          picked = -1;
          asks = text;
          asksAt = Util.getMillis() + (long) (1000 * SettingsLoader.atlasSearchesAfter());
        });
    addRenderableWidget(line);
    go =
        addRenderableWidget(
            Button.builder(Component.literal("Go"), b -> enter())
                .bounds(AWAY + wide - GO, line.getY(), GO, LINE)
                .build());
    int foot = height - AWAY / 2 - ARROW;
    back =
        addRenderableWidget(
            Button.builder(Component.literal("<"), b -> turn(-1))
                .bounds(AWAY, foot, ARROW, ARROW)
                .build());
    on =
        addRenderableWidget(
            Button.builder(Component.literal(">"), b -> turn(1))
                .bounds(AWAY + wide - ARROW, foot, ARROW, ARROW)
                .build());
    fill();
  }

  /** Asks GitHub once someone has stopped typing for a moment. */
  @Override
  public void tick() {
    if (asks.isEmpty() || Util.getMillis() < asksAt) return;
    String typed = asks;
    asks = "";
    if (!SettingsLoader.atlasSearches() || !Journey.to().isEmpty()) return;
    GITHUB
        .find(typed, SettingsLoader.atlasSuggests())
        .thenAcceptAsync(
            f -> {
              if (typed.equals(this.typed) && Journey.to().isEmpty()) found = f;
            },
            minecraft);
  }

  /** Which suggestion is at a spot on the screen, or -1. */
  private int suggestion(double x, double y) {
    int row = Mth.floor((y - line.getBottom()) / ROW);
    boolean on = x >= line.getX() && x < line.getRight() && row >= 0 && row < found.size();
    return on ? row : -1;
  }

  private void take(int which) {
    String name = found.get(which).name();
    line.setValue(name);
    leaves(name, new Atlas.Typed(name));
  }

  @Override
  public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
    int on = suggestion(click.x(), click.y());
    if (on >= 0 && click.isLeftMouse()) {
      take(on);
      return true;
    }
    found = List.of();
    return super.mouseClicked(click, twice);
  }

  /** As much of a name as there is room for. */
  private String cut(String name, int room) {
    if (font.width(name) <= room) return name;
    return font.plainSubstrByWidth(name, room - font.width("...")) + "...";
  }

  /** The repos GitHub knows, under the line and over the maps. */
  private void suggestions(GuiGraphicsExtractor g) {
    if (found.isEmpty()) return;
    g.nextStratum();
    int x = line.getX();
    int y = line.getBottom();
    int right = line.getRight();
    int on = suggestion(g.mouseX(), g.mouseY());
    g.fill(x, y, right, y + found.size() * ROW, Card.INSIDE);
    for (int i = 0; i < found.size(); i++) {
      RepoSearch.Found f = found.get(i);
      int at = y + i * ROW + (ROW - font.lineHeight) / 2 + 1;
      String stars = FileFacts.count(f.stars(), "star");
      int end = right - PAD - font.width(stars);
      String name = cut(f.name(), end - x - 3 * PAD);
      int from = x + PAD + font.width(name) + 2 * PAD;
      g.text(font, name, x + PAD, at, i == on || i == picked ? LIT : -1);
      g.text(font, stars, end, at, SOFT);
      int room = end - from - 2 * PAD;
      if (room > 0) g.text(font, font.plainSubstrByWidth(f.about(), room), from, at, SOFT);
    }
    g.outline(x, y, right - x, found.size() * ROW, SOFT);
  }

  @Override
  protected void setInitialFocus() {
    setInitialFocus(line);
  }

  /** The game's own hint hides while someone can type, and here that is always. */
  private void suggest() {
    line.setSuggestion(typed.isEmpty() ? HINT : "");
  }

  /** Puts the cities of this page in place, in the rows that fill the most of the screen. */
  private void fill() {
    int least = SettingsLoader.atlasLeast();
    shown.forEach(this::removeWidget);
    shown.clear();
    int columns = IN_ROW;
    while (columns > 1 && across(columns) < least) columns--;
    columns = Math.clamp(cities.size(), 1, columns);
    int rows = 1;
    int needed = Math.ceilDiv(cities.size(), columns);
    for (int more = 2; more <= needed && each(columns, more) >= least; more++)
      if (more * Math.pow(each(columns, more), 2) > rows * Math.pow(each(columns, rows), 2))
        rows = more;
    int each = each(columns, rows);
    int perPage = columns * rows;
    last = Math.max(0, (cities.size() - 1) / perPage);
    page = Math.clamp(page, 0, last);
    List<Atlas.City> here =
        cities.subList(page * perPage, Math.min(cities.size(), (page + 1) * perPage));
    int deep = Math.ceilDiv(here.size(), columns) * (each + NAME + APART) - APART;
    for (int i = 0; i < here.size(); i++) {
      int row = i / columns;
      int inRow = Math.min(columns, here.size() - row * columns);
      int x = (width - inRow * (each + APART) + APART) / 2 + i % columns * (each + APART);
      int y = top + (high - deep) / 2 + row * (each + NAME + APART);
      City city = new City(x, y, each, here.get(i));
      shown.add(city);
      addRenderableWidget(city);
      if (asked.add(city.of.number()))
        ClientPlayNetworking.send(new Atlas.Wanted(city.of.number()));
    }
    back.setVisible(page > 0);
    on.setVisible(page < last);
    allow();
  }

  /** How big a city's map is with so many side by side. */
  private int across(int columns) {
    return (wide + APART) / columns - APART;
  }

  private int each(int columns, int rows) {
    int room = Math.min(across(columns), (high + APART) / rows - NAME - APART);
    return Math.min(room, SettingsLoader.atlasMost());
  }

  private void allow() {
    go.active = !typed.isBlank();
    boolean isNew = repo().filter(r -> !has(r)).isPresent();
    go.setMessage(Component.literal(isNew ? "Add" : "Go"));
  }

  private void turn(int by) {
    page += by;
    fill();
  }

  private void enter() {
    if (typed.isBlank()) return;
    try {
      String repo = RepoAddress.parse(typed, null).displayName();
      leaves(repo, new Atlas.Typed(typed));
    } catch (LoadException e) {
      says = e.getMessage();
    }
  }

  private Optional<String> repo() {
    try {
      return Optional.of(RepoAddress.parse(typed, null).displayName());
    } catch (LoadException e) {
      return Optional.empty();
    }
  }

  private boolean has(String repo) {
    return cities.stream().anyMatch(c -> c.name().equalsIgnoreCase(repo));
  }

  /** To this repo now, wherever they were still on their way to. */
  private void leaves(String repo, CustomPacketPayload how) {
    if (repo.equalsIgnoreCase(Journey.to())) return;
    Journey.leaves(repo);
    found = List.of();
    asks = "";
    says = "";
    ClientPlayNetworking.send(how);
  }

  @Override
  public boolean keyPressed(KeyEvent key) {
    if (getFocused() == line
        && (key.key() == InputConstants.KEY_RETURN || key.key() == InputConstants.KEY_NUMPADENTER)) {
      if (picked >= 0 && picked < found.size()) take(picked);
      else enter();
      return true;
    }
    if (!found.isEmpty()
        && (key.key() == InputConstants.KEY_DOWN || key.key() == InputConstants.KEY_UP)) {
      int by = key.key() == InputConstants.KEY_DOWN ? 1 : -1;
      picked = Math.clamp(picked + by, -1, found.size() - 1);
      return true;
    }
    if (key.key() == InputConstants.KEY_PAGEUP && back.isVisible()) turn(-1);
    else if (key.key() == InputConstants.KEY_PAGEDOWN && on.isVisible()) turn(1);
    else return super.keyPressed(key);
    return true;
  }

  @Override
  public boolean mouseScrolled(double x, double y, double sideways, double up) {
    if (up > 0 && back.isVisible()) turn(-1);
    else if (up < 0 && on.isVisible()) turn(1);
    return true;
  }

  /** Nobody is taken anywhere once they closed it. On arrival there is no way left to go. */
  @Override
  public void removed() {
    if (Journey.to().isEmpty()) return;
    Journey.ends();
    if (ClientPlayNetworking.canSend(Atlas.Closed.TYPE))
      ClientPlayNetworking.send(new Atlas.Closed());
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor g) {
    super.extractRenderState(g);
    if (cities.isEmpty()) {
      g.centeredText(font, "No cities yet", width / 2, top + high / 2 - font.lineHeight, -1);
      g.centeredText(font, "Type a repo above to add it", width / 2, top + high / 2 + 2, SOFT);
    }
    List<FormattedCharSequence> parts =
        font.split(Component.literal(says), wide - 2 * (ARROW + APART));
    int y = height - AWAY / 2 - ARROW / 2 - parts.size() * font.lineHeight / 2;
    for (FormattedCharSequence part : parts) {
      g.centeredText(font, part, width / 2, y, WRONG);
      y += font.lineHeight;
    }
    Journey.draw(
        g, width / 2, height - AWAY / 2 - ARROW / 2 - Journey.HIGH / 2,
        wide - 2 * (ARROW + APART));
    suggestions(g);
  }

  /** One city: its map, with its name under it. */
  private final class City extends Button {
    private final Atlas.City of;

    City(int x, int y, int size, Atlas.City of) {
      super(
          x, y, size, size + NAME, Component.literal(of.name()),
          b -> leaves(of.name(), new Atlas.Chosen(of.number())), DEFAULT_NARRATION);
      this.of = of;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor g) {
      int size = getWidth();
      int x = getX();
      int y = getY();
      CityMap map = maps.get(of.number());
      CityPicture.add(g, map, x, y, size);
      if (isHighlighted()) g.outline(x, y, size, size, LIT);
      name(g, x + size / 2f, y + size + 3 + font.lineHeight / 2f, size);
    }

    /** A long name is written smaller, as far as it can still be read. */
    private void name(GuiGraphicsExtractor g, float x, float y, int room) {
      String name = of.name();
      float small = Math.clamp((float) room / font.width(name), SMALLEST, 1);
      name = cut(name, (int) Math.ceil(room / small));
      g.pose().pushMatrix();
      g.pose().translate(x, y).scale(small);
      g.centeredText(font, name, 0, -font.lineHeight / 2, isHighlighted() ? LIT : -1);
      g.pose().popMatrix();
    }
  }
}
