package io.codecity.mod;

import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.presets.WorldPreset;

/** Asks which repo a new CodeCity world starts in. */
@Environment(EnvType.CLIENT)
public final class StartScreen extends Screen {
  public static final ResourceKey<WorldPreset> PRESET =
      ResourceKey.create(Registries.WORLD_PRESET, CodeCityMod.id("city"));

  private static final int WIDE = 260;
  private static final int LONGEST = 512;
  private static final int GAP = 8;

  private static String typed = "";

  private final CreateWorldScreen from;
  private final String button;
  private final Runnable then;
  private StringWidget wrong;

  /** Only to choose the repo, going back to where it was opened from. */
  public StartScreen(CreateWorldScreen from) {
    this(from, "gui.done", () -> {});
  }

  /**
   * @param button what the button says that takes the repo
   * @param then what happens once there is one
   */
  public StartScreen(CreateWorldScreen from, String button, Runnable then) {
    super(Component.translatable("codecity.start.title"));
    this.from = from;
    this.button = button;
    this.then = then;
  }

  /** The repo to start in, or null if none was typed yet. */
  public static RepoAddress repo() {
    try {
      return typed.isBlank() ? null : RepoAddress.parse(typed, null);
    } catch (LoadException e) {
      return null;
    }
  }

  @Override
  protected void init() {
    int x = (width - WIDE) / 2;
    int y = height / 3;
    addRenderableWidget(
        new StringWidget(x, y - 2 * font.lineHeight, WIDE, font.lineHeight, title, font));
    EditBox box =
        new EditBox(font, x, y, WIDE, Button.DEFAULT_HEIGHT, Component.translatable("codecity.start.repo"));
    box.setMaxLength(LONGEST);
    box.setValue(typed);
    box.setHint(Component.translatable("codecity.start.hint"));
    box.setResponder(s -> typed = s);
    addRenderableWidget(box);
    wrong =
        addRenderableWidget(
            new StringWidget(
                x, y + Button.DEFAULT_HEIGHT + GAP, WIDE, font.lineHeight, Component.empty(), font));
    int half = (WIDE - GAP) / 2;
    int low = y + Button.DEFAULT_HEIGHT + 4 * GAP;
    addRenderableWidget(
        Button.builder(Component.translatable(button), b -> done())
            .bounds(x, low, half, Button.DEFAULT_HEIGHT)
            .build());
    addRenderableWidget(
        Button.builder(Component.translatable("gui.cancel"), b -> onClose())
            .bounds(x + half + GAP, low, half, Button.DEFAULT_HEIGHT)
            .build());
    setInitialFocus(box);
  }

  private void done() {
    try {
      RepoAddress.parse(typed, null);
      onClose();
      then.run();
    } catch (LoadException e) {
      wrong.setMessage(Component.literal(e.getMessage()).withStyle(ChatFormatting.RED));
    }
  }

  @Override
  public void onClose() {
    minecraft.gui.setScreen(from);
  }
}
