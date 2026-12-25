package io.codecity.editor;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Optional;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;

/** Opens the workshop, and shows labels in it. */
public final class EditorClient implements ClientModInitializer {
  static final String BUTTON = "Edit tile packs";
  private static final String FOLDER = "codecity-pack-editor";

  private static KeyMapping menu;
  private static boolean opened;
  private static boolean arriving;

  @Override
  public void onInitializeClient() {
    menu =
        KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                "Open the pack editor's menus", InputConstants.KEY_R, KeyMapping.Category.MISC));
    ScreenEvents.AFTER_INIT.register(
        (mc, screen, width, height) -> {
          if (!(screen instanceof TitleScreen)) return;
          Screens.getWidgets(screen)
              .add(
                  Button.builder(Component.literal(BUTTON), b -> open(mc, screen))
                      .bounds(6, 6, 110, 20)
                      .build());
          // Started for the editor, so go straight in; a test presses the button itself.
          if (!opened && System.getProperty("fabric.client.gametest") == null) {
            opened = true;
            mc.schedule(() -> open(mc, screen));
          }
        });
    ClientTickEvents.END_CLIENT_TICK.register(EditorClient::tick);
    HudElementRegistry.addLast(
        Identifier.fromNamespaceAndPath("codecity-editor", "bar"), EditorClient::bar);
  }

  static void open(Minecraft mc, Screen from) {
    arriving = true;
    if (mc.getLevelSource().levelExists(FOLDER)) {
      mc.createWorldOpenFlows().openWorld(FOLDER, () -> mc.gui.setScreen(from));
      return;
    }
    LevelSettings settings =
        new LevelSettings(
            EditorMod.WORLD, GameType.CREATIVE,
            new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true,
            WorldDataConfiguration.DEFAULT);
    mc.createWorldOpenFlows()
        .createFreshLevel(
            FOLDER, settings, new WorldOptions(0, false, false),
            all -> {
              var ground =
                  new FlatLevelGeneratorSettings(
                          Optional.empty(),
                          all.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS), List.of())
                      .withBiomeAndLayers(
                          List.of(
                              new FlatLayerInfo(64, Blocks.STONE),
                              new FlatLayerInfo(1, Blocks.GRASS_BLOCK)),
                          Optional.empty(),
                          all.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
              return WorldPresets.createNormalWorldDimensions(all)
                  .replaceOverworldGenerator(all, new FlatLevelSource(ground));
            },
            from);
  }

  private static BlockPos pointedAt(Minecraft mc) {
    return mc.hitResult instanceof BlockHitResult h ? h.getBlockPos() : null;
  }

  private static void tick(Minecraft mc) {
    Workshop.Shown shown = EditorScreen.shown();
    if (mc.level == null || mc.player == null || shown.packs().isEmpty()) return;
    if (arriving && mc.gui.screen() == null) {
      arriving = false;
      EditorScreen.open(mc);
    }
    while (menu.consumeClick()) if (mc.gui.screen() == null) EditorScreen.open(mc);
    if (mc.gui.screen() instanceof EditorScreen s) {
      if (s.tab() != s.tiles || s.tiles.tile() == null) return;
      outline(mc, shown, s.tiles.name());
      s.tiles.picked().forEach(p -> Look.picked(mc.level, p));
      return;
    }
    BlockPos at = pointedAt(mc);
    Workshop.Name name = at == null ? null : shown.at(at);
    if (name == null) return;
    outline(mc, shown, name);
    var mark = shown.tile(name).marks().get(at.subtract(shown.places().get(name).at()));
    if (mark == null || !mark.contains(Tile.LABEL)) return;
    String label = mark.getStringOr(Tile.LABEL, "");
    int color = Look.color(labels(shown, name), label);
    mc.gui.hud.setOverlayMessage(Component.literal(label).withColor(color), false);
  }

  private static List<String> labels(Workshop.Shown shown, Workshop.Name name) {
    return shown.packs().get(name.pack()).draft().labels();
  }

  private static void outline(Minecraft mc, Workshop.Shown shown, Workshop.Name name) {
    Workshop.Place place = shown.places().get(name);
    if (place == null) return;
    Look.tile(place);
    Look.labels(mc.level, place, shown.tile(name), labels(shown, name));
  }

  /** What to press, for as long as no menu is open. */
  private static void bar(GuiGraphicsExtractor g) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.gui.screen() != null || EditorScreen.shown().packs().isEmpty()) return;
    boolean changed = !EditorScreen.shown().unsavedPacks().isEmpty();
    String says = "Press " + menu.getTranslatedKeyMessage().getString() + " for the menus";
    int wide = mc.font.width(says) + (changed ? mc.font.width("  Not saved yet") : 0);
    g.fill(4, 4, 16 + wide, 20, Look.PANEL);
    g.text(mc.font, says, 10, 8, Look.TEXT);
    if (changed) g.text(mc.font, "  Not saved yet", 10 + mc.font.width(says), 8, Look.YELLOW);
  }
}
