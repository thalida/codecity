package io.codecity.mod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.settings.SettingsLoader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;

/** The atlas: the map of every city side by side, and a line to find or add one. */
@Environment(EnvType.CLIENT)
final class AtlasScreen extends Screen {
  /** How far everything stays from the screen's sides, and how much of a wide one it uses. */
  private static final int AWAY = 12;
  private static final int WIDEST = 640;
  private static final int LINE = 20;
  private static final int GO = 60;
  private static final int ARROW = 20;
  /** How big a city's map is at least and at most, and what is under and between them. */
  private static final int LEAST = 88;
  private static final int MOST = 160;
  private static final int APART = 8;
  private static final int NAME = 13;
  private static final int LONGEST = 512;

  /** The same page as a map in the hand, and how much of it is the torn edge. */
  private static final Identifier PAGE =
      Identifier.withDefaultNamespace("textures/map/map_background.png");
  private static final double TORN = 7 / 142.0;

  private static final int WRONG = ARGB.opaque(0xFF7070);
  private static final int LIT = ARGB.opaque(0xFFD24A);
  private static final int SOFT = ARGB.opaque(0xA0A0A0);

  private static final Map<Integer, Identifier> PICTURES = new HashMap<>();

  private final List<Atlas.City> cities;
  private final List<City> shown = new ArrayList<>();
  private EditBox line;
  private Button go;
  private Button back;
  private Button on;
  private String typed = "";
  private int page;
  private int perPage = 1;
  private String says = "";
  private boolean wrong;
  private boolean leaving;

  private int left;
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
        Atlas.Picture.TYPE,
        (picture, context) -> {
          if (context.client().gui.screen() instanceof AtlasScreen) keep(context.client(), picture);
        });
    ClientPlayNetworking.registerGlobalReceiver(
        Atlas.Says.TYPE,
        (news, context) -> {
          if (context.client().gui.screen() instanceof AtlasScreen open) open.hears(news);
        });
  }

  private static void keep(Minecraft mc, Atlas.Picture picture) {
    Identifier id = CodeCityMod.id("atlas/" + picture.number());
    if (PICTURES.put(picture.number(), id) != null) mc.getTextureManager().release(id);
    mc.getTextureManager()
        .registerProvider(
            id,
            new TextureProvider2d() {
              @Override
              public TextureContents prepareState(ResourceManager all, Identifier which)
                  throws IOException {
                return new TextureContents(
                    NativeImage.read(picture.png()),
                    new TextureMetadataSection(true, true, MipmapStrategy.MEAN, 0));
              }
            });
  }

  private void hears(Atlas.Says news) {
    says = news.text();
    wrong = news.over();
    leaving = !news.over();
    allow();
  }

  @Override
  protected void init() {
    wide = Math.min(width - 2 * AWAY, WIDEST);
    left = (width - wide) / 2;
    top = AWAY + LINE + APART;
    high = height - top - AWAY - ARROW;
    line =
        new EditBox(
            font, left, AWAY, wide - GO - APART / 2, LINE,
            Component.literal("Find a city or add a repo"));
    line.setMaxLength(LONGEST);
    line.setValue(typed);
    suggest();
    line.setResponder(
        text -> {
          typed = text;
          page = 0;
          if (!leaving) says = "";
          suggest();
          fill();
        });
    addRenderableWidget(line);
    go =
        addRenderableWidget(
            Button.builder(Component.literal("Go"), b -> enter())
                .bounds(left + wide - GO, line.getY(), GO, LINE)
                .build());
    int foot = height - AWAY / 2 - ARROW;
    back =
        addRenderableWidget(
            Button.builder(Component.literal("<"), b -> turn(-1))
                .bounds(left, foot, ARROW, ARROW)
                .build());
    on =
        addRenderableWidget(
            Button.builder(Component.literal(">"), b -> turn(1))
                .bounds(left + wide - ARROW, foot, ARROW, ARROW)
                .build());
    fill();
  }

  @Override
  protected void setInitialFocus() {
    setInitialFocus(line);
  }

  /** The game's own hint hides while someone can type, and here that is always. */
  private void suggest() {
    line.setSuggestion(typed.isEmpty() ? "Find a city, or type owner/repo to add one" : "");
  }

  private List<Atlas.City> found() {
    String text = repo().orElse(typed.strip()).toLowerCase(Locale.ROOT);
    return cities.stream().filter(c -> c.name().toLowerCase(Locale.ROOT).contains(text)).toList();
  }

  /** Puts the cities of this page in place, as big as all that were found allow. */
  private void fill() {
    shown.forEach(this::removeWidget);
    shown.clear();
    List<Atlas.City> all = found();
    int each = MOST;
    while (each > LEAST && columns(each) * rows(each) < all.size()) each--;
    each = Math.min(each, Math.min(wide, high - NAME));
    int columns = columns(each);
    perPage = columns * rows(each);
    page = Math.clamp(page, 0, Math.max(0, (all.size() - 1) / perPage));
    List<Atlas.City> here =
        all.subList(page * perPage, Math.min(all.size(), (page + 1) * perPage));
    int deep = (here.size() + columns - 1) / columns * (each + NAME + APART) - APART;
    for (int i = 0; i < here.size(); i++) {
      int row = i / columns;
      int inRow = Math.min(columns, here.size() - row * columns);
      int x = (width - inRow * (each + APART) + APART) / 2 + i % columns * (each + APART);
      int y = top + (high - deep) / 2 + row * (each + NAME + APART);
      City city = new City(x, y, each, here.get(i));
      shown.add(city);
      addRenderableWidget(city);
      if (!PICTURES.containsKey(city.of.number()))
        ClientPlayNetworking.send(new Atlas.Wanted(city.of.number()));
    }
    back.setVisible(page > 0);
    on.setVisible((page + 1) * perPage < all.size());
    allow();
  }

  private int columns(int each) {
    return Math.max(1, (wide + APART) / (each + APART));
  }

  private int rows(int each) {
    return Math.max(1, (high + APART) / (each + NAME + APART));
  }

  private void allow() {
    shown.forEach(c -> c.active = !leaving);
    go.active = !leaving && !typed.isBlank();
    boolean here = repo().map(this::has).orElse(!found().isEmpty());
    go.setMessage(Component.literal(here || typed.isBlank() ? "Go" : "Add"));
  }

  private void turn(int by) {
    page += by;
    fill();
  }

  /** To the repo that was typed, or else to the first city it could mean. */
  private void enter() {
    if (leaving || typed.isBlank()) return;
    List<Atlas.City> all = found();
    if (!all.isEmpty() && repo().isEmpty()) {
      choose(all.getFirst());
      return;
    }
    leaves();
    ClientPlayNetworking.send(new Atlas.Typed(typed));
  }

  /** The name of what was typed, if that's a whole repo and not only part of a name. */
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

  private void choose(Atlas.City city) {
    leaves();
    ClientPlayNetworking.send(new Atlas.Chosen(city.number()));
  }

  private void leaves() {
    leaving = true;
    wrong = false;
    says = "On the way...";
    allow();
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
  public void removed() {
    PICTURES.values().forEach(minecraft.getTextureManager()::release);
    PICTURES.clear();
    super.removed();
  }

  @Override
  public boolean isPauseScreen() {
    return false;
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor g) {
    super.extractRenderState(g);
    if (shown.isEmpty()) {
      String empty = cities.isEmpty() ? "No cities yet" : "No city by that name yet";
      g.centeredText(font, empty, width / 2, top + high / 2 - font.lineHeight, -1);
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
          x, y, size, size + NAME, Component.literal(of.name()), b -> choose(of), DEFAULT_NARRATION);
      this.of = of;
      setTooltip(Tooltip.create(Component.literal(of.name())));
    }

    @Override
    public void extractContents(GuiGraphicsExtractor g) {
      int size = getWidth();
      int x = getX();
      int y = getY();
      g.blit(
          GuiPipeline.TEXTURED, PAGE, x, y, 0, 0, size, size, size, size,
          ARGB.opaque(SettingsLoader.mapColors().tint()));
      int torn = (int) Math.ceil(size * TORN);
      Identifier picture = PICTURES.get(of.number());
      if (picture != null)
        g.blit(picture, x + torn, y + torn, x + size - torn, y + size - torn, 0, 1, 0, 1);
      if (isHighlighted()) g.outline(x, y, size, size, LIT);
      g.centeredText(
          font, fits(size), x + size / 2, y + size + 3, isHighlighted() ? LIT : -1);
    }

    /** All of the name, or only the repo's own, or as much of that as there is room for. */
    private String fits(int room) {
      if (font.width(of.name()) <= room) return of.name();
      String own = of.name().substring(of.name().lastIndexOf('/') + 1);
      if (font.width(own) <= room) return own;
      return font.plainSubstrByWidth(own, room - font.width("...")) + "...";
    }
  }
}
