package io.codecity.editor;

import io.codecity.core.amount.Amount;
import io.codecity.core.city.FileIcons;
import io.codecity.core.facts.Eras;
import io.codecity.core.facts.FileFacts;
import io.codecity.core.facts.FolderFacts;
import io.codecity.core.facts.Kind;
import io.codecity.core.facts.RepoPath;
import io.codecity.core.facts.Work;
import io.codecity.core.pack.Badge;
import io.codecity.core.pack.PackDraft;
import io.codecity.core.pack.Timeline;
import io.codecity.core.render.BlockRect;
import io.codecity.core.render.Grounds;
import io.codecity.core.settings.LayoutSettings;
import io.codecity.core.settings.PictureSettings;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.TreeLook;
import io.codecity.mod.CityForest;
import io.codecity.mod.CityIcons;
import io.codecity.mod.FileCard;
import io.codecity.mod.PictureRenderer;
import io.codecity.mod.pack.Building.Use;
import io.codecity.mod.pack.BuildingPack;
import io.codecity.mod.pack.BuildingPack.Wanted;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.IntConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a file would get from this pack, built for real, for any file worth trying. */
final class PreviewTab extends EditorScreen.Tab {
  /** What was asked for, so it's only built again when that changes. */
  private record Asked(
      PackState pack, Use use, Wanted file, BuildingPack.Ground ground, String building,
      String palette, double part, Optional<Workshop.OnWalls> picture, PictureSettings as) {}

  /** @param year one of each month, or else one of each age */
  private record AskedTrees(TreeLook look, Month month) {}

  /** The day a made-up file was scanned. */
  private static final long TODAY = LocalDate.now(ZoneOffset.UTC).toEpochDay();
  private static final int LONGEST = 64;
  /** Long enough to see what repeats along a street. */
  private static final int USUAL = 32;

  private static final int BOARD = 12;

  private static int plot;
  private static int floors;
  private static Use use = Use.BUILDING;
  private static int wide;
  private static int deep = USUAL;
  /** How high a gate is, in percent of the way from its lowest to its highest. */
  private static int tall = 50;
  private static String color = PackDraft.FILE_COLORS.getFirst();
  private static int age;
  /** How far it is to the next style, in percent. */
  private static int part;
  private static long file;
  /** What it is made of, which decides what hangs on its walls. */
  private static Kind hangs = Kind.TEXT;
  private static final List<Kind> KINDS =
      List.of(Kind.TEXT, Kind.IMAGE, Kind.FONT, Kind.DATA);
  /** Whether it glows as it does for someone looking at it. */
  private static boolean looked;
  /** Which light was asked for in which pack, until another one is opened. */
  private static Lit lit;

  /** A made-up file or folder that is as worn and as far as what's shown. */
  private Work work() {
    Eras styles = eras().eras();
    return Work.sample(
        styles, Math.min(badge().at(), styles.from().size() - 1), part / 100.0, age / 100.0,
        SettingsLoader.worldPalette().aging(), TODAY);
  }

  private FileFacts facts() {
    String icon = FileIcons.example(color, SettingsLoader.worldPalette(), file);
    Work work = work();
    return new FileFacts(
        path(icon), hangs, icon, color, 4096L, 120, null, null, work.edited(), work);
  }

  /** The repo the pictures to try are from, and where they are in it. It has no font. */
  private static final String REPO = "thalida/codecity";

  private static final String FOLDER = "app/src";
  private static final String IMAGE = ".github/readme/gem.png";
  private static final String BYTES = ".github/readme/demo.mp4";
  private static final String FONT_REPO = "bramstein/fontfaceobserver";
  private static final String FONT = "test/assets/sourcesanspro-regular.woff";

  private record Lit(String pack, boolean night) {}

  private final WorldView world;
  private String building = "";
  private String palette = "";
  private Asked asked;
  private AskedTrees trees;

  PreviewTab(EditorScreen ui) {
    super("Preview", ui);
    world = new WorldView(ui);
  }

  private static Workshop.Preview made() {
    return EditorScreen.shown().preview();
  }

  /** A city is seen at night first, but a pack may be easier to compare with real builds by day. */
  boolean atNight() {
    boolean asked = lit != null && lit.pack.equals(ui.packId());
    return asked ? lit.night : ui.draft().atNight();
  }

  /** Of a file type that has this color, and another one for another file. */
  List<CityIcons.Icon> icon() {
    if (made() == null || made().use() != Use.BUILDING) return List.of();
    Vec3 top = made().top();
    Vec3 door = made().door();
    AABB on = Look.around(made().plot());
    return List.of(
        new CityIcons.Icon(
            (float) top.x, (float) top.y, (float) top.z,
            (float) door.x, (float) door.y, (float) door.z,
            new BlockRect((int) on.minX, (int) on.minZ, (int) on.maxX, (int) on.maxZ), facts(),
            badge(), true));
  }

  /** Every pack open here that cities use, as in a city that has them all. */
  private static Timeline eras() {
    TreeMap<Integer, PackDraft> by = used();
    if (by.isEmpty()) return Timeline.NONE;
    List<Badge> all = new ArrayList<>();
    for (PackDraft d : by.values()) all.add(d.badge(all.size()));
    return new Timeline(all, Eras.spaced(all.size(), SettingsLoader.lastEra()));
  }

  /** One pack of every era. */
  private static TreeMap<Integer, PackDraft> used() {
    TreeMap<Integer, PackDraft> by = new TreeMap<>();
    for (PackState s : EditorScreen.shown().packs().values())
      s.draft().era().ifPresent(n -> by.putIfAbsent(n, s.draft()));
    return by;
  }

  private Badge badge() {
    return ui.draft().badge(ui.draft().era().map(n -> used().headMap(n).size()).orElse(0));
  }

  private static String path(String name) {
    return switch (hangs) {
      case IMAGE -> IMAGE;
      case FONT -> FONT;
      case DATA -> BYTES;
      default -> "src/app/" + name + ".example";
    };
  }

  PictureRenderer.More pictures() {
    return new PictureRenderer.More(hangs == Kind.FONT ? FONT_REPO : REPO, icon());
  }

  /** Over the street's own entrance, or out on the narrowest street in front of a plot. */
  List<CityIcons.Street> street() {
    if (made() == null) return List.of();
    AABB plot = Look.around(made().plot());
    if (isRoad(made().use())) {
      Vec3 top = made().top();
      boolean main = made().use() == Use.MAIN;
      return List.of(
          new CityIcons.Street(
              (float) top.x, (float) top.y, (float) top.z, wide, (float) made().out(),
              main ? REPO : "app", 0,
              Grounds.of(road(plot.minX, plot.minZ, plot.maxX, plot.maxZ)), (float) plot.minY + 1,
              folder(main), ui.draft().air(), badge()));
    }
    if (made().use() != Use.BUILDING) return List.of();
    float width = Look.blocks(SettingsLoader.worldLayout().tiers().getFirst().width());
    return List.of(
        new CityIcons.Street(
            (float) plot.getCenter().x, (float) plot.minY + 1, (float) plot.maxZ + width / 2,
            width, 0, "src", 0,
            Grounds.of(road(plot.minX, plot.maxZ, plot.maxX, plot.maxZ + width)),
            (float) plot.minY + 1, folder(false), ui.draft().air(), badge()));
  }

  private static boolean isRoad(Use use) {
    return use == Use.STREET || use == Use.MAIN;
  }

  List<Record> lookedAt() {
    if (!looked || made() == null) return List.of();
    return List.copyOf(made().use() == Use.BUILDING ? icon() : street());
  }

  /** Over the main street's gate, as in a city. */
  List<CityIcons.Gem> gem() {
    if (made() == null || made().use() != Use.MAIN) return List.of();
    Vec3 top = made().top();
    return List.of(
        new CityIcons.Gem(
            (float) top.x, (float) top.y, (float) top.z, wide, "codecity",
            road(top.x, top.z, top.x, top.z)));
  }

  private static BlockRect road(double minX, double minZ, double maxX, double maxZ) {
    return new BlockRect((int) minX, (int) minZ, (int) maxX, (int) maxZ);
  }

  /** @param main whether it is the repo itself */
  private FolderFacts folder(boolean main) {
    return new FolderFacts(
        main ? RepoPath.TOP : FOLDER, main ? REPO : RepoPath.name(FOLDER), main ? 0 : 2, 24, 3, 24,
        work());
  }

  @Override
  WorldView world() {
    if (made() == null) return null;
    if (made().use() != Use.BUILDING) {
      world.show(Look.around(made().plot()));
      return world;
    }
    double tall = SettingsLoader.iconSize();
    double icon = tall == 0 ? 0 : SettingsLoader.iconHeight() + tall;
    world.show(Look.around(made().plot()).expandTowards(0, icon, 0));
    return world;
  }

  @Override
  String hint() {
    return "This is what a file like this gets. Right-drag turns, scroll zooms.";
  }

  @Override
  void outline(ClientLevel level) {
    if (made() != null) Look.box(made().plot());
  }

  /** A billboard as long as a street, or as narrow as an alley, would be a strange first look. */
  static void use(Use now) {
    if (now == Use.BILLBOARD && use != now) wide = deep = BOARD;
    if (now == Use.EMPTY && use != now) wide = deep = USUAL;
    if (now == Use.PLAZA && use != now) {
      wide = Look.blocks(SettingsLoader.worldPlaza().width());
      deep = Look.blocks(SettingsLoader.worldPlaza().depth());
    }
    use = now;
  }

  /** As worn and with a gate as high as a street with this card has in a city. */
  private BuildingPack.Ground ground() {
    return new BuildingPack.Ground(
        wide, deep, age / 100.0, file, use == Use.STREET ? new Amount(tall / 100.0) : null);
  }

  /** Builds what's asked for, inside the sizes CodeCity gives files now. */
  void ask() {
    LayoutSettings sizes = SettingsLoader.worldLayout();
    plot = Math.clamp(plot, Look.blocks(sizes.minWidth()), Look.blocks(sizes.maxWidth()));
    floors = Math.clamp(floors, sizes.minFloors(), sizes.maxFloors());
    PackState s = ui.state();
    if (!s.buildings().containsKey(building)) building = "";
    if (!ui.draft().palettes().contains(palette)) palette = "";
    if (wide == 0) wide = Look.blocks(sizes.tiers().getFirst().width());
    wide = Math.clamp(wide, 1, LONGEST);
    deep = Math.clamp(deep, 1, LONGEST);
    if (!building.isEmpty() && s.buildings().get(building).use() != use) building = "";
    PictureSettings as = SettingsLoader.pictures();
    Asked now =
        new Asked(
            s, use, new Wanted(plot, floors, color, age / 100.0, file),
            ground(), building, palette, part / 100.0,
            Optional.of(new Workshop.OnWalls(path(""), facts().hung()))
                .filter(p -> as.shows(hangs)),
            as);
    if (now.equals(asked)) return;
    asked = now;
    trees = null;
    String id = ui.packId();
    ui.onServer(
        w -> {
          if (now.use == Use.BUILDING)
            w.preview(id, now.file, now.building, now.palette, now.part, now.picture);
          else w.preview(id, now.use, now.ground, now.building, now.palette, now.part);
        });
  }

  /**
   * Trees in place of a building, until one is asked for again.
   *
   * @param month whose trees to show at every age, or null for a tree of each
   */
  void askTrees(Month month) {
    AskedTrees now = new AskedTrees(SettingsLoader.trees(), month);
    if (now.equals(trees)) return;
    trees = now;
    asked = null;
    ui.onServer(w -> w.previewTrees(now.look, now.month));
  }

  /** The trees shown, for their allays, or null. */
  CityForest forest() {
    return showsTrees() && made() != null ? made().trees() : null;
  }

  boolean showsTrees() {
    return trees != null;
  }

  @Override
  void draw() {
    ask();
    LayoutSettings sizes = SettingsLoader.worldLayout();
    int smallest = Look.blocks(sizes.minWidth());
    int largest = Look.blocks(sizes.maxWidth());
    int x = EditorScreen.RAIL;
    int top = EditorScreen.TOP;
    int w = EditorScreen.LIST;
    ui.box(x, top, w, ui.height - top, Look.PANEL);
    if (made() == null) {
      ui.box(ui.middle(), top, ui.width - ui.middle() - EditorScreen.SIDE, ui.height, Look.MIDDLE);
      ui.lines(
          "Nothing in this pack fits this size.", ui.middle() + 16, top + 16, 260, Look.TEXT);
    }
    int half = (w - 16) / 2;
    int y = top + 6;
    for (Use u : Use.values()) {
      int i = u.ordinal();
      ui.button(
          u.title(), x + 6 + i % 2 * (half + 4), y + i / 2 * 22, half,
          u == use ? Ui.Style.ON : Ui.Style.PLAIN, () -> use(u));
    }
    y += (Use.values().length + 1) / 2 * 22 + 6;
    if (use == Use.BUILDING) {
      y = number("Floors", floors, sizes.minFloors(), sizes.maxFloors(), n -> floors = n, x + 6, y);
      y = number("Plot width", plot, smallest, largest, n -> plot = n, x + 6, y);
    } else {
      y = number("Width", wide, 1, LONGEST, n -> wide = n, x + 6, y);
      y = number(use == Use.BILLBOARD ? "Height" : "Length", deep, 1, LONGEST, n -> deep = n, x + 6, y);
    }
    if (use == Use.STREET) y = number("Gate height", tall, 0, 100, n -> tall = n, x + 6, y);
    y = number("Age", age, 0, 100, n -> age = n, x + 6, y);
    y = number("Next style", part, 0, 100, n -> part = n, x + 6, y);
    if (use == Use.BUILDING) {
      y = colors(x, y + 4, w);
      y = pictures(x + 6, y + 4, w - 12);
    }
    ui.button("Another one like this", x + 6, y + 8, w - 12, Ui.Style.GO, () -> file++);
    y = ui.heading("Light", x + 7, y + 38);
    ui.dayOrNight(x + 6, y, w - 12, atNight(), night -> lit = new Lit(ui.packId(), night));
    ui.button(
        "As when looked at", x + 6, y + 26, w - 12, looked ? Ui.Style.ON : Ui.Style.PLAIN,
        () -> looked = !looked);
    choices();
    card();
  }

  /** The one someone sees when they look at this building. */
  private void card() {
    if (SettingsLoader.fileCardDistance(false) == 0) return;
    int room = ui.width - ui.middle() - EditorScreen.SIDE;
    for (CityIcons.Icon i : icon())
      FileCard.draw(
          ui.g, i, eras(), TODAY, new FileCard.Front(90), ui.middle() + 6,
          EditorScreen.TOP + 6, room - 12);
    if (made() != null && isRoad(made().use()))
      for (CityIcons.Street i : street())
        FileCard.draw(
            ui.g, i, eras(), TODAY, ui.middle() + 6, EditorScreen.TOP + 6, room - 12);
  }

  /** What kind of file it is, for what hangs on its walls. */
  private int pictures(int x, int top, int w) {
    int y = ui.heading("On its walls", x + 1, top);
    int gap = 4;
    int step = (w + gap) / KINDS.size();
    for (Kind p : KINDS) {
      String says =
          switch (p) {
            case IMAGE -> "Picture";
            case FONT -> "Font";
            case DATA -> "Bytes";
            default -> "Nothing";
          };
      ui.button(
          says, x + KINDS.indexOf(p) * step, y, step - gap,
          p == hangs ? Ui.Style.ON : Ui.Style.PLAIN,
          () -> hangs = p);
    }
    return y + 22;
  }

  /** Only a building has its file's color. */
  private int colors(int x, int top, int w) {
    int y = ui.heading("Color", x + 7, top);
    int at = x + 6;
    for (String c : PackDraft.FILE_COLORS) {
      if (at + 20 > x + w) {
        at = x + 6;
        y += 24;
      }
      ui.box(at, y, 20, 20, c.equals(color) ? Look.YELLOW : Look.ROW);
      Pictures.block(ui.g, Pictures.block(c + "_concrete"), at + 2, y + 2);
      ui.tip(c.replace('_', ' '), at, y, 20, 20);
      ui.spot(at, y, 20, 20, c, () -> color = c);
      at += 24;
    }
    return y + 24;
  }

  private int number(String says, int now, int least, int most, IntConsumer to, int x, int y) {
    int w = EditorScreen.LIST - 12;
    ui.text(says, x + 1, y + 5, Look.QUIET);
    ui.button(
        "-", x + w - 78, y, 18, now > least ? Ui.Style.PLAIN : Ui.Style.OFF,
        () -> to.accept(now - 1));
    ui.field(
        says, x + w - 58, y, 38, "" + now, "", null,
        s -> to.accept(Math.clamp(Ui.number(s), least, most)));
    ui.button(
        "+", x + w - 18, y, 18, now < most ? Ui.Style.PLAIN : Ui.Style.OFF,
        () -> to.accept(now + 1));
    return y + 22;
  }

  /** Which building and palette it got, and a way to try others. */
  private void choices() {
    int x = ui.width - EditorScreen.SIDE + EditorScreen.PAD;
    int w = EditorScreen.SIDE - 2 * EditorScreen.PAD;
    int y = ui.heading(use.title(), x, ui.panel("What it gets"));
    var made = Optional.ofNullable(made());
    List<EditorScreen.Option> buildings = new ArrayList<>();
    buildings.add(new EditorScreen.Option("Let CodeCity pick", 0, () -> building = ""));
    ui.state()
        .buildings()
        .forEach(
            (name, b) -> {
              if (b.use() == use)
                buildings.add(
                    new EditorScreen.Option(Workshop.title(name), 0, () -> building = name));
            });
    String got = made.map(m -> Workshop.title(m.building())).orElse("None fits");
    ui.button(got, x, y, w, Ui.Style.PLAIN, () -> ui.choose(use.title(), buildings));
    if (building.isEmpty()) ui.text("Picked by CodeCity", x, y + 22, Look.HINT);
    y = ui.heading("Palette", x, y + 40);
    List<EditorScreen.Option> palettes = new ArrayList<>();
    palettes.add(new EditorScreen.Option("Let CodeCity pick", 0, () -> palette = ""));
    for (String p : ui.draft().palettes())
      palettes.add(new EditorScreen.Option(p, 0, () -> palette = p));
    String paint = made.map(Workshop.Preview::palette).filter(p -> !p.isEmpty()).orElse("None");
    ui.button(paint, x, y, w, Ui.Style.PLAIN, () -> ui.choose("Palette", palettes));
    if (palette.isEmpty()) ui.text("Picked by CodeCity", x, y + 22, Look.HINT);
    y += 44;
    if (made.isEmpty()) return;
    var size = made.get().place().size();
    ui.text("Built size", x, y, Look.QUIET);
    ui.text(
        size.getX() + " wide, " + size.getY() + " high, " + size.getZ() + " deep", x, y + 12, w,
        Look.TEXT);
  }
}
