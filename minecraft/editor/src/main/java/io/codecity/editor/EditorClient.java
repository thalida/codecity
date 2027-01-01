package io.codecity.editor;

import com.mojang.blaze3d.platform.InputConstants;
import io.codecity.core.settings.SkyDay;
import io.codecity.mod.Allays;
import io.codecity.mod.CityAir;
import io.codecity.mod.CityDay;
import io.codecity.mod.CityForest;
import io.codecity.mod.CityIcons;
import io.codecity.mod.CityLife;
import io.codecity.mod.GemRenderer;
import io.codecity.mod.Hover;
import io.codecity.mod.IconRenderer;
import io.codecity.mod.PictureRenderer;
import io.codecity.mod.StreetNameRenderer;
import io.codecity.mod.pack.Building;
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
  static final String BUTTON = "Edit building packs";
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
    Night.showWhen(EditorClient::atNight);
    CityDay.show(EditorClient::sky);
    IconRenderer.alsoShow(EditorClient::icon);
    StreetNameRenderer.alsoShow(EditorClient::street);
    GemRenderer.alsoShow(EditorClient::gem);
    Allays.alsoShow(EditorClient::forest);
    Hover.alsoOn(EditorClient::lookedAt);
    CityLife.alsoOn(EditorClient::street);
    PictureRenderer.alsoShow(EditorClient::pictures);
    CityAir.clearWhen(() -> previewing() instanceof PreviewTab p && p.showsTrees());
    HudElementRegistry.addLast(
        Identifier.fromNamespaceAndPath("codecity-editor", "bar"), EditorClient::bar);
  }

  /** Not while building, which is easier by day. */
  private static boolean atNight() {
    if (!(Minecraft.getInstance().gui.screen() instanceof EditorScreen s)) return false;
    if (EditorScreen.shown().packs().isEmpty()) return false;
    if (s.tab() == s.pack) return s.draft().atNight();
    return s.tab() == s.settings || s.tab() == s.preview && s.preview.atNight();
  }

  /** The editor's own world stands still, so it's night unless a setting is about the day. */
  private static Optional<CityDay.Shown> sky() {
    return Optional.of(
        Minecraft.getInstance().gui.screen() instanceof EditorScreen s && s.tab() == s.settings
            ? s.settings.sky()
            : new CityDay.Shown(SkyDay.MIDNIGHT, 0));
  }

  /** Over the preview's building, as over a file's building in a city. */
  private static List<CityIcons.Icon> icon() {
    return previewing() instanceof PreviewTab p ? p.icon() : List.of();
  }

  private static List<Record> lookedAt() {
    return previewing() instanceof PreviewTab p ? p.lookedAt() : List.of();
  }

  private static CityForest forest() {
    return previewing() instanceof PreviewTab p ? p.forest() : null;
  }

  private static List<CityIcons.Street> street() {
    return previewing() instanceof PreviewTab p ? p.street() : List.of();
  }

  private static List<CityIcons.Gem> gem() {
    return previewing() instanceof PreviewTab p ? p.gem() : List.of();
  }

  private static PictureRenderer.More pictures() {
    return previewing() instanceof PreviewTab p
        ? p.pictures()
        : new PictureRenderer.More("", List.of());
  }

  private static PreviewTab previewing() {
    if (!(Minecraft.getInstance().gui.screen() instanceof EditorScreen s)) return null;
    if (EditorScreen.shown().packs().isEmpty()) return null;
    return s.tab() == s.preview || s.tab() == s.settings ? s.preview : null;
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
                              new FlatLayerInfo(64, Blocks.AIR),
                              new FlatLayerInfo(1, Ground.BLOCK)),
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
      s.tab().outline(mc.level);
      return;
    }
    BlockPos at = pointedAt(mc);
    Workshop.Name name = at == null ? null : shown.at(at);
    if (name == null) return;
    Look.box(shown.places().get(name));
    var mark = shown.building(name).marks().get(at.subtract(shown.places().get(name).at()));
    if (mark == null || !mark.contains(Building.LABEL)) return;
    String label = mark.getStringOr(Building.LABEL, "");
    int color = Look.color(labels(shown, name), label);
    mc.gui.hud.setOverlayMessage(Component.literal(label).withColor(color), false);
  }

  private static List<String> labels(Workshop.Shown shown, Workshop.Name name) {
    return shown.packs().get(name.pack()).draft().labels();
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
