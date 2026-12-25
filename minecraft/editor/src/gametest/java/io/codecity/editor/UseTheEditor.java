package io.codecity.editor;

import io.codecity.core.pack.PackDraft;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Uses the editor the way a person does, with real keys and clicks, and films it into build/film.
 * It works on a copy of the packs.
 */
public final class UseTheEditor implements FabricClientGameTest {
  private static final String TILE = "timber_wall/timber_floor_shuttered_5_wide";
  private static final Workshop.Name NAME = new Workshop.Name("medieval", TILE);
  private static final String FILE = "structure/medieval/" + TILE + ".nbt";
  private static final int FRAME_TICKS = 2;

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
      use();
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

  private void use() throws IOException {
    Map<String, Integer> before = files();
    game.getInput().resizeWindow(1708, 960);
    game.runOnClient(mc -> mc.options.guiScale().set(2));
    game.waitTicks(5);
    game.clickScreenButton(EditorClient.BUTTON);
    game.waitFor(mc -> mc.gui.screen() instanceof EditorScreen, 20 * 120);
    game.waitTicks(60);
    look("1-open");

    fill("Search tiles", "shuttered 5");
    click("Timber floor shuttered 5 wide");
    look("2-tile");
    check(ask(s -> s.tiles.name().tile().equals(TILE)), "clicking a tile in the list opens it");
    // The camera takes a moment to come to rest.
    game.waitTicks(20);
    BlockPos beam = spot(l -> l.equals("wood") || l.equals("beams"));
    point(at(beam));
    game.getInput().pressMouse(InputKeys.LEFT);
    film(20);
    look("3-block");
    check(ask(s -> s.tiles.picked().contains(beam)), "clicking a block picks it");
    game.getInput().pressMouse(InputKeys.LEFT);
    film(10);
    check(ask(s -> s.tiles.picked().isEmpty()), "clicking it again lets it go");
    game.getInput().pressMouse(InputKeys.LEFT);
    film(10);
    click("rough stone");
    film(20);
    check(label(beam).equals("rough stone"), "picking a label gives it to the block");
    check(unsaved(), "the change shows as not saved");
    check(files().equals(before), "nothing is written before saving");
    game.getInput().pressKey(InputKeys.ESCAPE);
    click("Above");
    film(10);
    look("4-above");
    game.getInput().pressKey(InputKeys.ESCAPE);
    turn(120, -20);
    look("5-turned");
    turn(-160, 40);

    click("Labels");
    film(10);
    look("6-labels");
    fill("New label", "carved stone");
    click("Add label");
    film(10);
    check(pack().draft().labels().contains("carved stone"), "a new label is in the list");
    click("rough stone");
    film(10);
    fill("Label name", "field stone");
    game.getInput().pressKey(InputKeys.ENTER);
    film(10);
    look("7-renamed");
    check(label(beam).equals("field stone"), "renaming a label renames it on the blocks too");
    click("Delete");
    film(10);
    look("8-takes-over");
    game.getInput().pressKey(InputKeys.ESCAPE);

    click("Palettes");
    film(10);
    look("9-palettes");
    click("Wall colors");
    film(10);
    look("10-walls");
    click("Blocks");
    film(6);
    String row =
        ask(s -> s.draft().rows(s.draft().palettes().getFirst(), PackDraft.Rows.LABELS).getFirst());
    int had = blocks(row);
    click("Add to " + row + " at 0");
    film(10);
    look("11-picker");
    fill("Search blocks", "mud bricks");
    film(10);
    look("12-search");
    click("Mud Bricks");
    film(10);
    look("13-added");
    check(blocks(row) == had + 1, "the picked block is in the palette");

    click("Layouts");
    film(10);
    look("14-layouts");
    click("Jettied ground");
    film(6);
    int[] mid = ask(s -> new int[] {s.state().layouts().size()});
    click("Square 6 6");
    film(6);
    look("15-square");
    click("New layout");
    film(10);
    look("16-new-layout");
    check(pack().layouts().size() == mid[0] + 1, "a new layout is in the pack");

    click(pack().draft().name());
    film(10);
    look("17-pack");
    click("New pack");
    film(10);
    look("18-new-pack");
    check(ask(s -> s.draft().name()).equals("New pack"), "a new pack opens");
    click("Tiles");
    film(10);
    look("19-empty-tiles");
    click("+");
    film(10);
    look("20-first-tile");
    check(ask(s -> s.state().tiles().size()) == 1, "a first tile can be made from nothing");
    click("New pack");
    click("Medieval");
    click("Tiles");
    film(10);
    ask(
        s -> {
          s.tiles.show(TILE);
          return 0;
        });
    film(10);

    game.getInput().pressKey(InputKeys.ESCAPE);
    game.runOnClient(
        mc -> {
          var server = mc.getSingleplayerServer();
          server.execute(
              () ->
                  server.getPlayerList().getPlayers().getFirst().getInventory()
                      .setItem(0, new ItemStack(Items.BRICKS)));
        });
    game.waitTicks(10);
    BlockPos brick = byHand().subtract(place().at());
    look("21-by-hand");

    game.getInput().pressKey(InputKeys.R);
    film(20);
    click("Save pack");
    film(30);
    look("22-saved");
    check(!unsaved(), "saving clears the mark");
    boolean kept =
        game.computeOnClient(
            mc ->
                Tile.read(
                        EditorMod.project().resolve(FILE),
                        mc.level.registryAccess()
                            .lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK))
                    .blocks()
                    .get(brick)
                    .is(Blocks.BRICKS));
    check(kept, "the brick placed by hand is in the file");
    check(
        files().keySet().stream().noneMatch(f -> f.contains("new_pack")),
        "saving one pack leaves the others alone");
    game.runOnClient(mc -> mc.gui.setScreen(new PauseScreen(true)));
    game.waitTicks(5);
    game.clickScreenButton("menu.returnToMenu");
    game.waitFor(
        mc -> mc.getSingleplayerServer() == null && mc.gui.screen() instanceof TitleScreen,
        20 * 60);
  }

  private PackState pack() {
    return ask(EditorScreen::state);
  }

  private int blocks(String row) {
    return ask(
        s ->
            s.draft()
                .blocks(s.draft().palettes().getFirst(), PackDraft.Rows.LABELS, row, 0)
                .size());
  }

  /** Breaks a block of the tile and puts a brick there, with the real mouse buttons. */
  private BlockPos byHand() {
    BlockPos foot = place().at();
    BlockPos low =
        tile().marks().keySet().stream()
            .map(p -> p.offset(foot))
            .max(java.util.Comparator.<BlockPos>comparingInt(p -> p.getZ()).thenComparingInt(p -> -Math.abs(p.getY() - foot.getY() - 1)))
            .orElseThrow();
    game.runOnClient(
        mc -> mc.player.snapTo(low.getX() + .5, low.getY() - 1, low.getZ() + 3.5, 180, 0));
    game.getInput().lookAt(low);
    film(16);
    BlockPos hit = pointedAt();
    game.getInput().pressKey(o -> o.keyAttack);
    film(12);
    check(game.computeOnClient(mc -> mc.level.getBlockState(hit).isAir()), "the block breaks");
    game.getInput().pressKey(o -> o.keyUse);
    film(16);
    for (BlockPos p : BlockPos.betweenClosed(hit.offset(-1, -1, -3), hit.offset(1, 1, 1)))
      if (game.computeOnClient(mc -> mc.level.getBlockState(p).is(Blocks.BRICKS)))
        return p.immutable();
    throw new AssertionError("The brick wasn't placed");
  }

  private BlockPos pointedAt() {
    return game.computeOnClient(
        mc -> ((net.minecraft.world.phys.BlockHitResult) mc.hitResult).getBlockPos().immutable());
  }

  private <T> T ask(Function<EditorScreen, T> what) {
    return game.computeOnClient(mc -> what.apply((EditorScreen) mc.gui.screen()));
  }

  private Tile tile() {
    return game.computeOnClient(mc -> EditorScreen.shown().tile(NAME));
  }

  private Workshop.Place place() {
    return game.computeOnClient(mc -> EditorScreen.shown().places().get(NAME));
  }

  private boolean unsaved() {
    return game.computeOnClient(mc -> EditorScreen.shown().unsavedPacks().contains(NAME.pack()));
  }

  private String label(BlockPos p) {
    return tile().marks().get(p.subtract(place().at())).getStringOr(Tile.LABEL, "");
  }

  private BlockPos spot(Predicate<String> wanted) {
    BlockPos foot = place().at();
    for (var e : tile().marks().entrySet()) {
      BlockPos p = e.getKey().offset(foot);
      if (wanted.test(e.getValue().getStringOr(Tile.LABEL, "")) && at(p) != null) return p;
    }
    throw new AssertionError("No such block in sight");
  }

  /** A place on the screen well inside the block, or null if it can't be seen. */
  private double[] at(BlockPos p) {
    return ask(
        s -> {
          for (double y = EditorScreen.TOP + 40; y < s.bottom() - 40; y += 4)
            for (double x = s.middle() + 4; x < s.width - EditorScreen.SIDE; x += 4)
              if (p.equals(s.tiles.view().under(x, y))
                  && p.equals(s.tiles.view().under(x + 12, y))
                  && p.equals(s.tiles.view().under(x, y + 12)))
                return new double[] {x + 6, y + 6};
          return null;
        });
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
        point(at);
        film(6);
        game.getInput().pressMouse(InputKeys.LEFT);
        game.waitTicks(4);
        return;
      }
      if (i == 200) {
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
