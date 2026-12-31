package io.codecity.mod;

import com.mojang.blaze3d.platform.InputConstants;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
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
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;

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
  private String says = "";
  private boolean wrong;
  /** The repo someone is on their way to, or empty. */
  private String going = "";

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
    ClientPlayNetworking.registerGlobalReceiver(
        Atlas.Says.TYPE,
        (news, context) -> {
          if (context.client().gui.screen() instanceof AtlasScreen open) open.hears(news);
        });
  }

  /** Old news may still arrive after picking another repo. A book opened on the way has none yet. */
  private void hears(Atlas.Says news) {
    if (going.isEmpty()) going = news.repo();
    if (!news.repo().equalsIgnoreCase(going)) return;
    says = news.text();
    wrong = news.over();
    if (news.over()) going = "";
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
          if (going.isEmpty()) says = "";
          suggest();
          allow();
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
      wrong = true;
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
    if (repo.equalsIgnoreCase(going)) return;
    going = repo;
    wrong = false;
    says = "On the way...";
    ClientPlayNetworking.send(how);
  }

  @Override
  public boolean keyPressed(KeyEvent key) {
    if (getFocused() == line
        && (key.key() == InputConstants.KEY_RETURN || key.key() == InputConstants.KEY_NUMPADENTER)) {
      enter();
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
      g.centeredText(font, part, width / 2, y, wrong ? WRONG : -1);
      y += font.lineHeight;
    }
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
      if (map == null)
        g.blit(
            GuiPipeline.TEXTURED, MapDrawer.PAGE, x, y, 0, 0, size, size, size, size,
            ARGB.opaque(SettingsLoader.mapColors().tint()));
      else CityPicture.add(g, map, x, y, size);
      if (isHighlighted()) g.outline(x, y, size, size, LIT);
      name(g, x + size / 2f, y + size + 3 + font.lineHeight / 2f, size);
    }

    /** A long name is written smaller, as far as it can still be read. */
    private void name(GuiGraphicsExtractor g, float x, float y, int room) {
      String name = of.name();
      float small = Math.clamp((float) room / font.width(name), SMALLEST, 1);
      if (font.width(name) * small > room)
        name = font.plainSubstrByWidth(name, (int) (room / small) - font.width("...")) + "...";
      g.pose().pushMatrix();
      g.pose().translate(x, y).scale(small);
      g.centeredText(font, name, 0, -font.lineHeight / 2, isHighlighted() ? LIT : -1);
      g.pose().popMatrix();
    }
  }
}
