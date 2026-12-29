package io.codecity.mod;

import io.codecity.core.city.CityLoader;
import io.codecity.core.city.Styles;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.store.CityStore;
import io.codecity.core.store.VisitedCities;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Type a repo or pick a city you've visited, and go straight in. Opened from the title screen. */
@Environment(EnvType.CLIENT)
public final class CitiesScreen extends Screen {
  private static final int WIDE = 300;
  private static final int BUTTON = 70;
  private static final int LONGEST = 512;
  private static final int GAP = 6;
  private static final int ROW = 24;
  private static final int TOP = 16;
  private static final int MESSAGE_LINES = 2;
  private static final int WHITE = 0xFFFFFFFF;
  private static final int YELLOW = 0xFFFFFF55;
  private static final int GRAY = 0xFFA0A0A0;
  /** From one of the title screen's rows to the next. */
  private static final int TITLE_ROW = 24;
  private static final int TITLE_GAP = 4;
  private static final int ICON = 16;

  private final Screen from;
  private final CityLoader loader = new CityLoader(CodeCityMod.HANDOVER.giving(CodeCityMod.codeCity()), 1, Styles.NONE);
  private List<CityStore.Entry> visited = List.of();
  private String typed = "";
  private Component told = Component.empty();
  private MultiLineTextWidget message;
  private EditBox box;
  /** The repo being loaded, or null while someone is still choosing. */
  private RepoAddress looking;
  private CityLoader.Step step;
  private boolean left;

  public CitiesScreen(Screen from) {
    super(Component.translatable("codecity.cities.title"));
    this.from = from;
  }

  static void start() {
    ScreenEvents.AFTER_INIT.register(
        (mc, screen, width, height) -> {
          if (screen instanceof TitleScreen) addTo(screen);
        });
  }

  /** At the end of the game's row of icons, where there is room, so nothing of it has to move. */
  private static void addTo(Screen title) {
    List<AbstractWidget> widgets = Screens.getWidgets(title);
    Component realms = Component.translatable("menu.online");
    AbstractWidget above =
        widgets.stream().filter(w -> w.getMessage().equals(realms)).findFirst().orElse(null);
    if (above == null) return;
    int y = above.getY() + TITLE_ROW;
    int x =
        widgets.stream()
            .filter(w -> w.getY() < y + above.getHeight() && w.getBottom() > y)
            .mapToInt(w -> w.getRight() + TITLE_GAP)
            .max()
            .orElse(above.getX());
    var button =
        SpriteIconButton.builder(
                Component.translatable("codecity.cities.title"),
                b -> Minecraft.getInstance().gui.setScreen(new CitiesScreen(title)),
                SpriteIconButton.DisplayState.ICON_ONLY)
            .width(above.getHeight())
            .sprite(CodeCityMod.id("icon/gem"), ICON, ICON)
            .withTootip()
            .build();
    button.setPosition(x, y);
    // After the row's others for someone who moves through them with the keyboard.
    int last = widgets.indexOf(above);
    for (AbstractWidget w : widgets) if (w.getY() == y) last = Math.max(last, widgets.indexOf(w));
    widgets.add(last + 1, button);
  }

  @Override
  protected void init() {
    if (looking != null) {
      addRenderableWidget(LoadingLook.cancel(width, height, this::again));
      return;
    }
    CodeCityMod.HANDOVER.clear();
    visited =
        VisitedCities.update(
            minecraft.gameDirectory.toPath().resolve(CodeCityMod.ID).resolve("visited.json"),
            minecraft.getLevelSource().getBaseDir(),
            CodeCityMod.ID);
    int x = (width - WIDE) / 2;
    int line = font.lineHeight;
    int high = Button.DEFAULT_HEIGHT;
    addRenderableWidget(
        new StringWidget((width - font.width(title)) / 2, TOP, font.width(title), line, title, font));

    int y = TOP + line + 2 * GAP;
    Component hint = Component.translatable("codecity.cities.hint");
    box = new EditBox(font, x, y, WIDE - BUTTON - GAP, high, hint);
    box.setMaxLength(LONGEST);
    box.setValue(typed);
    box.setHint(hint);
    box.setResponder(s -> typed = s);
    addRenderableWidget(box);
    addRenderableWidget(
        Button.builder(Component.translatable("codecity.cities.visit"), b -> visitTyped())
            .bounds(x + WIDE - BUTTON, y, BUTTON, high)
            .build());
    y += high + GAP;
    message = addRenderableWidget(new MultiLineTextWidget(x, y, told, font).setMaxWidth(WIDE));
    y += MESSAGE_LINES * line + GAP;

    int back = height - high - GAP;
    if (!visited.isEmpty()) {
      Component label = Component.translatable("codecity.cities.visited");
      addRenderableWidget(new StringWidget(x, y, font.width(label), line, label, font));
      y += line + GAP;
      addRenderableWidget(new Visited(y, back - GAP - y));
    }
    addRenderableWidget(
        Button.builder(Component.translatable("gui.back"), b -> onClose())
            .bounds((width - WIDE / 2) / 2, back, WIDE / 2, high)
            .build());
    setInitialFocus(box);
  }

  @Override
  public void extractRenderState(GuiGraphicsExtractor g) {
    super.extractRenderState(g);
    if (looking != null) LoadingLook.draw(g, font, looking.displayName(), step);
  }

  /** Leaving this screen is what stops a load. */
  private void again() {
    CitiesScreen fresh = new CitiesScreen(from);
    fresh.typed = typed;
    minecraft.gui.setScreen(fresh);
  }

  @Override
  public boolean keyPressed(KeyEvent key) {
    if (key.isConfirmation() && getFocused() == box) {
      visitTyped();
      return true;
    }
    return super.keyPressed(key);
  }

  private void visitTyped() {
    try {
      visit(RepoAddress.parse(typed, null));
    } catch (LoadException e) {
      wrong(e.getMessage());
    }
  }

  /** A city that was never here is loaded first, as this is the place to say it can't be. */
  private void visit(RepoAddress repo) {
    Path kept = minecraft.getLevelSource().getBaseDir().resolve(StartInCity.WORLD);
    if (VisitedCities.in(kept.resolve(CodeCityMod.ID)).stream()
        .anyMatch(e -> e.key().equals(repo.key()))) {
      go(repo, CityLoader.Stage.RESOLVING);
      return;
    }
    looking(repo);
    loader
        .load(repo, UUID.randomUUID(), s -> minecraft.execute(() -> step = s))
        .whenCompleteAsync(
            (city, failure) -> {
              if (left) {
                CodeCityMod.HANDOVER.clear();
                return;
              }
              if (failure == null) {
                go(repo, CityLoader.Stage.BUILDING);
                return;
              }
              looking(null);
              wrong(reason(failure));
            },
            minecraft);
  }

  /** Should the world not open, a new screen takes over, as this one is done by then. */
  private void go(RepoAddress repo, CityLoader.Stage reached) {
    StartInCity.open(minecraft, new CitiesScreen(from), repo, reached);
  }

  private static String reason(Throwable failure) {
    Throwable cause = failure instanceof CompletionException ? failure.getCause() : failure;
    if (cause instanceof LoadException e) return e.getMessage();
    CodeCityMod.LOG.error("Can't load a city", cause);
    return "Something went wrong. The game's log says why";
  }

  private void looking(RepoAddress repo) {
    looking = repo;
    told = Component.empty();
    step = new CityLoader.Step(CityLoader.Stage.RESOLVING);
    rebuildWidgets();
  }

  private void wrong(String why) {
    tell(Component.literal(why).withStyle(ChatFormatting.RED));
  }

  private void tell(Component what) {
    told = what;
    message.setMessage(what);
  }

  @Override
  public void onClose() {
    minecraft.gui.setScreen(from);
  }

  @Override
  public void removed() {
    left = true;
    loader.close();
  }

  /** The cities, the last visited on top. One click goes there. */
  private final class Visited extends ObjectSelectionList<Visited.City> {
    Visited(int y, int high) {
      super(CitiesScreen.this.minecraft, CitiesScreen.this.width, high, y, ROW);
      visited.forEach(e -> addEntry(new City(e)));
    }

    @Override
    public int getRowWidth() {
      return WIDE;
    }

    private final class City extends ObjectSelectionList.Entry<City> {
      private final CityStore.Entry city;
      private final String where;

      City(CityStore.Entry city) {
        this.city = city;
        String url = city.repo().url();
        String host = url.substring(url.indexOf("//") + 2, url.length() - city.name().length() - 1);
        String branch = city.repo().branch();
        this.where = branch == null ? host : host + ", " + branch;
      }

      @Override
      public void extractContent(GuiGraphicsExtractor g, boolean over) {
        int y = getContentYMiddle() - font.lineHeight / 2;
        int right = getContentRight() - font.width(where) - GAP;
        int room = right - GAP - getContentX() - GAP;
        String name = font.plainSubstrByWidth(city.name(), room);
        g.text(font, name, getContentX() + GAP, y, over ? YELLOW : WHITE);
        g.text(font, where, right, y, GRAY);
      }

      @Override
      public Component getNarration() {
        return Component.translatable("codecity.cities.visit").append(" " + city.name());
      }

      @Override
      public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
        visit(city.repo());
        return true;
      }

      @Override
      public boolean keyPressed(KeyEvent key) {
        if (!key.isConfirmation()) return false;
        visit(city.repo());
        return true;
      }
    }
  }
}
