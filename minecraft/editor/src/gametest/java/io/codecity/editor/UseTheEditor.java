package io.codecity.editor;

import io.codecity.mod.pack.Building;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;

/**
 * Uses the editor's own buttons and keys, straight from code. Pictures of each step go
 * in build/film/screens. With -Pfilm a mouse does it, and every moment goes in build/film.
 * It starts from no packs at all and ends with a saved one.
 */
public final class UseTheEditor implements FabricClientGameTest {
  private static final String HOUSE = "small_house";

  private static final int FRAME_TICKS = 2;
  /** Longer than any list here. */
  private static final int MOST_SCROLLS = 1000;
  /** Enough for the editor to notice blocks that changed in the world. */
  private static final int LOOK_TICKS = 8;
  /** With -Pclick="Settings,Icon size" nothing else is clicked. */
  private static final String CLICKS = System.getProperty("codecity.click", "");
  private static final boolean FILMING = Boolean.getBoolean("codecity.frames");

  private ClientGameTestContext game;
  private int frame;
  private double mouseX;
  private double mouseY;

  @Override
  public void runTest(ClientGameTestContext context) {
    game = context;
    // Screenshots leave the mouse pointer out, so draw one.
    ScreenEvents.AFTER_INIT.register(
        (mc, screen, w, h) ->
            ScreenEvents.afterExtract(screen).register((s, g) -> pointer(g)));
    try {
      open();
      if (CLICKS.isEmpty()) use();
      else justThese();
      leave();
    } catch (IOException e) {
      throw new java.io.UncheckedIOException(e);
    }
  }

  private void pointer(GuiGraphicsExtractor g) {
    for (int i = 0; i < 9; i++) {
      g.fill((int) mouseX, (int) mouseY + i, (int) mouseX + 1 + i * 2 / 3, (int) mouseY + i + 1, 0xFF000000);
      if (i > 1 && i < 8)
        g.fill((int) mouseX + 1, (int) mouseY + i, (int) mouseX + i * 2 / 3, (int) mouseY + i + 1, 0xFFFFFFFF);
    }
  }

  private void open() {
    game.getInput().resizeWindow(1708, 960);
    game.runOnClient(mc -> mc.options.guiScale().set(2));
    // The game's own usual, as its tests see much less far.
    game.runOnClient(mc -> mc.options.renderDistance().set(16));
    game.waitTicks(5);
    game.clickScreenButton(EditorClient.BUTTON);
    game.waitFor(mc -> mc.gui.screen() instanceof EditorScreen, 20 * 120);
    game.waitTicks(60);
  }

  /** Clicks only what it was told to, with a picture after each. */
  private void justThese() {
    int n = 0;
    for (String name : CLICKS.split(",")) {
      String[] typed = name.strip().split("=", 2);
      if (typed.length == 2) fill(typed[0], typed[1]);
      else click(typed[0]);
      film(20);
      // Big things take a moment to arrive in the world.
      game.waitTicks(60);
      look("just-" + ++n);
    }
  }

  private void use() throws IOException {
    Map<String, Integer> before = files();
    look("01-first-time");

    click("About");
    film(6);
    fill("Pack name", "Trial");
    enter();
    look("02-pack");
    click("Buildings");
    film(6);
    look("03-no-buildings");
    click("Add building");
    film(20);
    fill("Building name", "Small house");
    enter();
    check(pack().buildings().containsKey(HOUSE), "a building can be made from nothing");
    look("04-empty-building");

    key(InputKeys.ESCAPE);
    byHand();
    look("05-by-hand");
    house();
    key(InputKeys.R);
    game.waitTicks(40);
    look("06-house");
    click("Trim empty edges");
    game.waitTicks(20);

    click("Labels");
    for (String label : new String[] {"frame", "stone", "roof"}) {
      fill("New label", label);
      click("Add label");
      film(6);
    }
    look("07-labels");

    click("Buildings");
    game.waitTicks(30);
    BlockPos wall = pick(Blocks.SMOOTH_SANDSTONE);
    look("08-block");
    check(ask(s -> s.buildings.picked().equals(Set.of(wall))), "clicking a block picks it");
    game.getInput().pressMouse(InputKeys.LEFT);
    film(6);
    check(ask(s -> s.buildings.picked().isEmpty()), "clicking it again lets it go");
    game.getInput().pressMouse(InputKeys.LEFT);
    film(6);
    label("wall color");
    check(label(wall).equals("wall color"), "picking a label gives it to the blocks");
    pick(Blocks.GLASS_PANE);
    label("window");
    pick(Blocks.SPRUCE_LOG);
    label("frame");
    pick(Blocks.COBBLESTONE);
    label("stone");
    pick(Blocks.SPRUCE_STAIRS);
    label("roof");
    key(InputKeys.ESCAPE);
    look("09-labeled");

    BlockPos foot = place().at();
    floor(foot);
    floor(foot.offset(0, 4, 0));
    pick(foot.offset(0, 4, 8), foot.offset(0, 7, 8));
    click("Taller");
    film(6);
    pick(foot.offset(3, 1, 8), foot.offset(6, 1, 8));
    click("Wider");
    film(6);
    look("10-repeats");
    key(InputKeys.ESCAPE);
    film(6);
    look("11-about");
    check(house(b -> b.shape().floorsItCanHave(9).size() == 1), "it can have any floors from two");
    turn(120, -20);
    look("12-turned");
    turn(-120, 20);

    click("Palettes");
    click("Add palette");
    film(10);
    look("13-palettes");
    row("frame", "dark oak log", "Dark Oak Log");
    row("stone", "stone bricks", "Stone Bricks");
    row("roof", "deepslate tiles", "Deepslate Tiles");
    add("roof", 100, "cobbled deepslate", "Cobbled Deepslate");
    click("Cobbled Deepslate");
    film(6);
    fill("Label patch size", "1");
    enter();
    look("14-blocks");
    check(
        ask(s -> s.draft().patch(s.draft().palettes().getFirst(), "roof").equals(Optional.of(1))),
        "a label can have its own patch size");
    click("Wall colors");
    add("red", 0, "red terracotta", "Red Terracotta");
    look("15-walls");
    click("Add to orange at 0");
    film(10);
    look("16-picker");
    key(InputKeys.ESCAPE);

    click("Preview");
    game.waitTicks(40);
    look("17-preview");
    fill("Floors", "7");
    enter();
    fill("Plot width", "30");
    enter();
    game.waitTicks(40);
    look("18-taller-and-wider");
    var made = game.computeOnClient(mc -> EditorScreen.shown().preview());
    check(made.place().size().getX() == 29, "it grew by whole parts: " + made.place().size());
    fill("Age", "100");
    enter();
    game.waitTicks(20);
    look("19-old");
    click("Night");
    game.waitTicks(20);
    look("19-old-at-night");
    check(ask(s -> s.preview.atNight()), "a building can be seen the way a city lights it");
    check(ask(s -> !s.draft().atNight()), "looking at night leaves the pack alone");

    click("Settings");
    game.waitTicks(20);
    look("23-codecity");
    click("Badge darkness");
    film(6);
    for (int i = 0; i < 10; i++) click("-");
    look("28-badge");
    for (int i = 0; i < 10; i++) click("Undo");
    film(6);
    click("Aurora intensity");
    film(6);
    look("24-aurora");
    click("+");
    film(6);
    check(EditorMod.city().unsaved(), "a changed setting shows as not saved");
    click("Undo");
    film(6);
    check(!EditorMod.city().unsaved(), "and undo takes it back");
    click("Street width tiers");
    film(6);
    look("25-streets");
    click("Max height");
    game.waitTicks(20);
    var trees = ask(s -> EditorScreen.shown().preview());
    check(trees != null && trees.use() == Building.Use.EMPTY, "tree settings show trees");
    click("-");
    click("-");
    game.waitTicks(20);
    look("29-trees");
    int now = ask(s -> EditorScreen.shown().preview().plot().size().getY());
    check(now < trees.plot().size().getY(), "and they follow a change");
    click("Undo");
    click("Undo");
    click("January leaves");
    game.waitTicks(20);
    look("30-year");
    click("Packs");
    film(6);
    click("Add pack");
    film(10);
    click("New pack  \u25BC");
    film(6);
    look("26-packs");
    click("New pack");
    click("Delete");
    click("Delete");
    film(20);
    click("About");
    film(20);
    look("27-about-the-pack");

    click("Labels");
    click("stone");
    film(6);
    fill("Label name", "field stone");
    enter();
    look("20-renamed");
    check(house(b -> b.uses("field stone")), "renaming a label renames it on the blocks too");
    click("Delete");
    film(6);
    look("21-takes-over");
    key(InputKeys.ESCAPE);

    check(unsaved(), "changes show as not saved");
    check(files().equals(before), "nothing is written before saving");
    click("Save");
    film(30);
    look("22-saved");
    check(!unsaved(), "saving clears the mark");
    check(
        files().keySet().contains("structure/trial/" + HOUSE + ".nbt"),
        "the building is in the project: " + files().keySet());
  }

  private void leave() {
    var server = game.computeOnClient(mc -> mc.getSingleplayerServer());
    game.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
    game.waitTicks(5);
    game.clickScreenButton("menu.returnToMenu");
    // The test tool leaves the world a tick late, after the title screen was already set.
    game.waitFor(mc -> server.isShutdown() && mc.level == null, 20 * 60);
    game.waitTicks(20);
    game.setScreen(TitleScreen::new);
  }

  /** Builds the rest of a house in the world, as a player would with a lot more clicking. */
  private void house() {
    BlockPos foot = place().at();
    onServer(
        server -> {
          var world = server.overworld();
          java.util.function.BiConsumer<BlockPos, net.minecraft.world.level.block.state.BlockState>
              put = (p, b) -> world.setBlockAndUpdate(foot.offset(p), b);
          for (int y = 0; y < 8; y++)
            for (int x = 0; x < 9; x++)
              for (int z = 0; z < 9; z++) {
                boolean end = x == 0 || x == 8;
                boolean side = z == 0 || z == 8;
                if (!end && !side) continue;
                Block b = Blocks.SMOOTH_SANDSTONE;
                if (end && side || y % 4 == 0) b = Blocks.SPRUCE_LOG;
                if (y == 0) b = Blocks.COBBLESTONE;
                if (!end && y % 4 == 2 && (x == 3 || x == 6)) b = Blocks.GLASS_PANE;
                put.accept(new BlockPos(x, y, z), b.defaultBlockState());
              }
          var stair = Blocks.SPRUCE_STAIRS.defaultBlockState();
          for (int x = 0; x < 9; x++)
            for (int z = 0; z < 5; z++) {
              put.accept(new BlockPos(x, 8 + z, z), stair.setValue(StairBlock.FACING, Direction.SOUTH));
              put.accept(new BlockPos(x, 8 + z, 8 - z), stair);
              if ((x == 0 || x == 8) && z > 0)
                for (int in = z; in < 9 - z; in++)
                  put.accept(new BlockPos(x, 7 + z, in), Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            }
        });
  }

  private void onServer(java.util.function.Consumer<net.minecraft.server.MinecraftServer> task) {
    game.runOnClient(
        mc -> {
          var server = mc.getSingleplayerServer();
          server.execute(() -> task.accept(server));
        });
    game.waitTicks(20);
  }

  private void key(int key) {
    game.getInput().pressKey(key);
    film(6);
  }

  private void enter() {
    key(InputKeys.ENTER);
    film(10);
  }

  /** Picks one block of a kind the way a person would, by clicking where it can be seen. */
  private BlockPos pick(Block kind) {
    BlockPos foot = place().at();
    if (ask(s -> !s.buildings.picked().isEmpty())) key(InputKeys.ESCAPE);
    for (var e : seen().entrySet()) {
      if (!house(b -> kind.equals(kindAt(b, e.getKey().subtract(foot))))) continue;
      point(e.getValue());
      game.getInput().pressMouse(InputKeys.LEFT);
      film(10);
      return e.getKey();
    }
    throw new AssertionError("No " + kind + " in sight");
  }

  private static Block kindAt(Building b, BlockPos p) {
    var s = b.blocks().get(p);
    return s == null ? null : s.getBlock();
  }

  /** Picks everything between two blocks by dragging. */
  private void pick(BlockPos from, BlockPos to) {
    ask(
        s -> {
          s.buildings.picked().clear();
          return 0;
        });
    point(at(from));
    game.getInput().holdMouse(InputKeys.LEFT);
    point(at(to));
    game.getInput().releaseMouse(InputKeys.LEFT);
    film(6);
  }

  private void floor(BlockPos at) {
    ask(
        s -> {
          s.buildings.picked().clear();
          return 0;
        });
    point(at(at.offset(0, 0, 8)));
    game.getInput().pressMouse(InputKeys.LEFT);
    film(6);
    click("A floor starts here");
    film(6);
  }

  private void label(String label) {
    click("Pick every one like this");
    film(6);
    click(label);
    film(10);
  }

  private void row(String label, String search, String block) {
    click("Add a row");
    film(6);
    click(label);
    film(6);
    add(label, 0, search, block);
  }

  private void add(String row, int age, String search, String block) {
    click("Add to " + row + " at " + age);
    film(6);
    fill("Search blocks", search);
    click(block);
    film(6);
  }

  private PackState pack() {
    return ask(EditorScreen::state);
  }

  /** Puts the first block down with the real mouse button. */
  private void byHand() {
    BlockPos foot = place().at();
    onServer(
        server ->
            server.getPlayerList().getPlayers().getFirst().getInventory()
                .setItem(0, new ItemStack(Items.COBBLESTONE)));
    game.runOnClient(
        mc -> mc.player.snapTo(foot.getX() + 2.5, foot.getY(), foot.getZ() + 11.5, 180, 40));
    game.getInput().lookAt(foot.offset(2, -1, 8));
    film(10);
    game.getInput().pressKey(o -> o.keyUse);
    film(16);
    check(
        house(b -> b.blocks().values().stream().anyMatch(s -> s.is(Blocks.COBBLESTONE))),
        "a block placed by hand is part of the building");
  }

  private <T> T ask(Function<EditorScreen, T> what) {
    return game.computeOnClient(mc -> what.apply((EditorScreen) mc.gui.screen()));
  }

  private Workshop.Name name() {
    return new Workshop.Name("new_pack", HOUSE);
  }

  private <T> T house(Function<Building, T> what) {
    Workshop.Name n = name();
    return game.computeOnClient(mc -> what.apply(EditorScreen.shown().building(n)));
  }

  private Workshop.Place place() {
    Workshop.Name n = name();
    return game.computeOnClient(mc -> EditorScreen.shown().places().get(n));
  }

  private boolean unsaved() {
    return ask(s -> EditorScreen.shown().unsavedPacks().contains(s.packId()));
  }

  private String label(BlockPos p) {
    BlockPos foot = place().at();
    return house(b -> b.label(p.subtract(foot)));
  }

  /** A place on the screen well inside each block that can be seen. */
  private Map<BlockPos, double[]> seen() {
    return ask(
        s -> {
          Map<BlockPos, double[]> out = new java.util.HashMap<>();
          var view = s.buildings.view();
          for (double y = EditorScreen.TOP + 40; y < s.bottom() - 40; y += 3)
            for (double x = s.middle() + 4; x < s.width - EditorScreen.SIDE; x += 3) {
              BlockPos p = view.under(x, y);
              if (p == null || out.containsKey(p)) continue;
              if (p.equals(view.under(x + 4, y + 4)) && p.equals(view.under(x + 4, y))
                  && p.equals(view.under(x, y + 4))) out.put(p, new double[] {x + 2, y + 2});
            }
          return out;
        });
  }

  private double[] at(BlockPos p) {
    double[] at = seen().get(p);
    if (at == null) throw new AssertionError(p + " can't be seen");
    return at;
  }

  /** Does what a button does, without a mouse. A box to type in still needs one. */
  private boolean press(String says) {
    boolean pressed =
        ask(
            s -> {
              var button =
                  s.spots().reversed().stream()
                      .filter(p -> p.says().equals(says) && p.h() >= 9 && p.then() != null)
                      .findFirst();
              button.ifPresent(
                  b -> {
                    s.leave();
                    b.then().run();
                  });
              return button.isPresent();
            });
    if (pressed) game.waitTicks(FRAME_TICKS);
    return pressed;
  }

  /** Clicks whatever says these words, scrolling its list to it first if it has to. */
  private void click(String says) {
    for (int i = 0; ; i++) {
      double[] at =
          ask(
              s ->
                  s.spots().reversed().stream()
                      .filter(p -> p.says().equals(says) && p.h() >= 9)
                      .findFirst()
                      .map(p -> new double[] {p.x() + Math.min(30, p.w() / 2.0), p.y() + p.h() / 2.0})
                      .orElse(null));
      if (at != null) {
        if (!FILMING && press(says)) return;
        point(at);
        film(6);
        game.getInput().pressMouse(InputKeys.LEFT);
        game.waitTicks(4);
        return;
      }
      if (i == MOST_SCROLLS) {
        look("stuck");
        throw new AssertionError("Nothing says " + says);
      }
      ask(s -> s.mouseScrolled(s.width - 40, s.height / 2.0, 0, -1)
          | s.mouseScrolled(EditorScreen.RAIL + 40, s.height / 2.0, 0, -1)
          | s.mouseScrolled(s.width / 2.0, s.height / 2.0, 0, -1));
      game.waitTicks(1);
    }
  }

  private void fill(String field, String words) {
    click(field);
    ask(
        s -> {
          s.type(field, "");
          return 0;
        });
    game.getInput().typeChars(words);
    film(8);
  }

  /** Keeps one picture big enough to judge. */
  private void look(String name) {
    game.waitTicks(3);
    game.takeScreenshot(
        TestScreenshotOptions.of(name)
            .disableCounterPrefix()
            .withDestinationDir(Path.of(System.getProperty("codecity.film"), "screens")));
  }

  private void point(double[] gui) {
    if (!FILMING) {
      mouseX = gui[0];
      mouseY = gui[1];
      move();
      game.waitTicks(1);
      return;
    }
    double fromX = mouseX;
    double fromY = mouseY;
    for (int i = 1; i <= 6; i++) {
      mouseX = fromX + (gui[0] - fromX) * i / 6;
      mouseY = fromY + (gui[1] - fromY) * i / 6;
      move();
      film(FRAME_TICKS);
    }
  }

  private void move() {
    double[] scale =
        game.computeOnClient(
            mc -> {
              var w = mc.getWindow();
              return new double[] {
                (double) w.getScreenWidth() / w.getGuiScaledWidth(),
                (double) w.getScreenHeight() / w.getGuiScaledHeight()
              };
            });
    game.getInput().setCursorPos(mouseX * scale[0], mouseY * scale[1]);
  }

  private void turn(double dx, double dy) {
    int[] size = game.computeOnClient(mc -> new int[] {mc.gui.screen().width, mc.gui.screen().height});
    point(new double[] {size[0] / 2.0 - dx / 2, size[1] / 2.0 - dy / 2});
    game.getInput().holdMouse(InputKeys.RIGHT);
    for (int i = 0; i < 20; i++) {
      mouseX += dx / 20;
      mouseY += dy / 20;
      move();
      film(FRAME_TICKS);
    }
    game.getInput().releaseMouse(InputKeys.RIGHT);
  }

  private void film(int ticks) {
    if (!FILMING) {
      game.waitTicks(Math.min(ticks, LOOK_TICKS));
      return;
    }
    Path to = Path.of(System.getProperty("codecity.film"));
    for (int i = 0; i < ticks; i += FRAME_TICKS) {
      game.waitTicks(FRAME_TICKS);
      game.takeScreenshot(
          TestScreenshotOptions.of(String.format("%04d", frame++))
              .disableCounterPrefix()
              .withDestinationDir(to));
    }
  }

  private static void check(boolean ok, String what) {
    System.out.println("EDITOR " + (ok ? "ok: " : "WRONG: ") + what);
    if (!ok) throw new AssertionError(what);
  }

  private static Map<String, Integer> files() throws IOException {
    Map<String, Integer> out = new TreeMap<>();
    Path packs = EditorMod.project();
    try (Stream<Path> all = Files.walk(packs)) {
      for (Path f : all.filter(Files::isRegularFile).toList())
        out.put(packs.relativize(f).toString(), Arrays.hashCode(Files.readAllBytes(f)));
    }
    return out;
  }

  private static final class InputKeys {
    static final int ESCAPE = com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE;
    static final int ENTER = com.mojang.blaze3d.platform.InputConstants.KEY_RETURN;
    static final int LEFT = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
    static final int RIGHT = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
    static final int R = com.mojang.blaze3d.platform.InputConstants.KEY_R;
  }
}
