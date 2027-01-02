package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityFactoryTest;
import io.codecity.core.settings.AgeFade;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MapViewTest {
  private static final int VOID = -1;
  private static final double SIZE = 128;

  private static CityMap map(City city) {
    return CityMap.of(city, city.bounds(), b -> 0, t -> 0, s -> 0, List.of(),
        Relief.of(city.bounds(), (x, z) -> (a, b) -> 0));
  }

  private static CityMap.Street street(String name, int minX, int minZ, int maxX, int maxZ) {
    BlockRect r = new BlockRect(minX, minZ, maxX, maxZ);
    return new CityMap.Street(false, r, maxX - minX > maxZ - minZ, name, 0, 0);
  }

  private static double width(String name) {
    return name.length() * 0.6;
  }

  @Test
  void theWholeCityIsOnItsPicture() {
    City city = CityFactoryTest.city("weighted-200");
    int[] dots = map(city).picture(512, VOID);
    MapView view = MapView.whole(map(city), 512);
    for (CityBuilding b : city.buildings()) {
      if (city.file(b).isEmpty()) continue;
      int x = (int) view.x((b.base().minX() + b.base().maxX()) / 2.0);
      int y = (int) view.y((b.base().minZ() + b.base().maxZ()) / 2.0);
      int color = BuildingColors.ofIcon(city.file(b).color());
      assertEquals(
          AgeFade.of(color, city.file(b).work().wear()), dots[y * 512 + x], b.path());
    }
  }

  @Test
  void theStartIsWhereTheMainStreetLeavesThePlaza() {
    City city = CityFactoryTest.city("weighted-200");
    CityMap.Spot at = map(city).start();
    BlockRect main =
        city.streets().stream()
            .filter(s -> city.folder(s).isRepo()).findFirst().orElseThrow().base();
    assertEquals(main.maxZ(), at.z());
    assertTrue(at.x() > main.minX() && at.x() < main.maxX());
  }

  @Test
  void northIsUpAndEastIsRight() {
    MapView view = new MapView(100, 200, 500, SIZE);
    assertEquals(64, view.x(100));
    assertEquals(64, view.y(200));
    assertTrue(view.x(110) > 64);
    assertTrue(view.y(190) < 64);
    assertEquals(SIZE, view.x(350));
  }

  @Test
  void zoomingKeepsWhatIsUnderTheMouseAndSlidingKeepsTheCityInSight() {
    MapView all = new MapView(100, 200, 4000, SIZE);
    MapView near = all.closer(4, 30, 90, 150, all);
    assertEquals(1000, near.blocks());
    assertEquals(30, near.x((30 / SIZE - 0.5) * 4000 + 100), 1e-6);
    assertEquals(90, near.y((90 / SIZE - 0.5) * 4000 + 200), 1e-6);
    assertEquals(150, all.closer(1000, 30, 90, 150, all).blocks());
    assertEquals(all, near.closer(0.001, 5, 5, 150, all));
    assertEquals(near.x() - 500, near.slid(SIZE / 2, 0, all).x(), 1e-6);
    assertEquals(-1900, near.slid(100 * SIZE, 0, all).x());
    // Also while all of the city is shown, or dragging would seem broken.
    assertEquals(all.x() - 2000 / 2.0, all.slid(SIZE / 4, 0, all).x(), 1e-6);
    assertEquals(near.x(), near.blockX(SIZE / 2), 1e-6);
    assertEquals(near.blocks(), all.slid(0, 0, near).blocks());
    assertEquals(40, near.y(near.blockZ(40)), 1e-6);
  }

  @Test
  void whatIsOffTheMapIsCutAtItsEdge() {
    MapView view = new MapView(0, 0, 128, SIZE);
    assertEquals(
        new MapView.Box(0, 54, 74, 64), view.of(new BlockRect(-900, -10, 10, 0)).orElseThrow());
    assertTrue(view.of(new BlockRect(64, 0, 80, 10)).isEmpty());
  }

  @Test
  void namesFitTheirStreetsAndNeverTouch() {
    CityMap city = map(CityFactoryTest.city("weighted-2000"));
    for (MapView view :
        List.of(MapView.whole(city, SIZE), new MapView(100, 0, 500, SIZE))) {
      List<MapView.Name> names = view.names(city.streets(), 5, 0, 0, MapViewTest::width);
      assertFalse(names.isEmpty());
      for (MapView.Name a : names)
        for (MapView.Name b : names)
          assertTrue(a == b || apart(a.on(), b.on()), a + " touches " + b);
    }
  }

  private static boolean apart(MapView.Box a, MapView.Box b) {
    return a.right() <= b.left() || b.right() <= a.left()
        || a.bottom() <= b.top() || b.bottom() <= a.top();
  }

  @Test
  void marksStayWhereTheyAreAsTheMapMoves() {
    CityMap city = map(CityFactoryTest.city("weighted-2000"));
    MapView view = new MapView(0, 0, 500, SIZE);
    MapView moved = new MapView(64, -128, 500, SIZE);
    List<MapView.Name> names = view.names(city.streets(), 5, 0, 0, MapViewTest::width);
    List<MapView.Name> after = moved.names(city.streets(), 5, 0, 0, MapViewTest::width);
    assertEquals(names.size(), after.size());
    for (int i = 0; i < names.size(); i++) {
      assertEquals(names.get(i).text(), after.get(i).text());
      assertEquals(names.get(i).x(), after.get(i).x(), 1e-6);
      assertEquals(names.get(i).z(), after.get(i).z(), 1e-6);
    }
    List<CityMap.House> houses = MapView.biggestFirst(city);
    assertEquals(
        view.icons(houses, 8, 8, 4, names, h -> 0), moved.icons(houses, 8, 8, 4, after, h -> 0));
  }

  @Test
  void aLongStreetHasItsNameOnEveryPartOfTheMap() {
    MapView view = new MapView(0, 0, 100, SIZE);
    CityMap.Street road = street("main", 0, 0, 1000, 10);
    List<MapView.Name> names = view.names(List.of(road), 5, 0, 0, MapViewTest::width);
    assertEquals(10, names.size());
    for (int i = 0; i < 10; i++) assertEquals(50 + 100 * i, names.get(i).x(), 1e-6);
  }

  @Test
  void whatIsHalfOffTheMapIsAlmostGone() {
    MapView view = new MapView(0, 0, 100, SIZE);
    assertEquals(1, view.within(64, 64, 5));
    assertEquals(0.4, view.within(2, 64, 5), 1e-9);
    assertEquals(0, view.within(64, SIZE + 3, 5));
  }

  @Test
  void theWiderStreetKeepsItsNameWhereTwoCross() {
    MapView view = new MapView(0, 0, 128, SIZE);
    CityMap.Street side = street("side", -2, -10, 3, 10);
    CityMap.Street main = street("main", -60, -7, 60, 8);
    List<MapView.Name> names = view.names(List.of(side, main), 5, 0, 0, MapViewTest::width);
    assertEquals(List.of("main"), names.stream().map(MapView.Name::text).toList());
  }

  @Test
  void aNameTooLongForItsStreetGetsSmallerOrIsLeftOut() {
    MapView view = new MapView(0, 0, 128, SIZE);
    CityMap.Street lane = street("components", 0, 0, 20, 5);
    MapView.Name name = view.names(List.of(lane), 5, 5, 0, MapViewTest::width).getFirst();
    assertTrue(name.high() < 5 && width(name.text()) * name.high() <= SIZE * 20 / 128 + 1e-6);
    assertTrue(view.names(List.of(lane), 5, 5, 5, MapViewTest::width).isEmpty());
  }

  @Test
  void aNameIsReadableEvenOnANarrowStreet() {
    MapView view = new MapView(0, 0, 1000, SIZE);
    CityMap.Street lane = street("a", -400, -2, 400, 3);
    assertEquals(4, view.names(List.of(lane), 6, 4, 4, MapViewTest::width).getFirst().high());
  }

  @Test
  void iconsNeverTouchEachOtherOrAName() {
    CityMap city = map(CityFactoryTest.city("weighted-2000"));
    MapView view = MapView.whole(city, SIZE);
    List<MapView.Name> names = view.names(city.streets(), 9, 9, 3, MapViewTest::width);
    List<MapView.Icon> icons =
        view.icons(MapView.biggestFirst(city), 8, 8, 4, names, h -> h.height() / 100.0);
    assertFalse(icons.isEmpty());
    List<MapView.Box> all = new ArrayList<>(names.stream().map(MapView.Name::on).toList());
    for (MapView.Icon i : icons) {
      double x = view.x(i.house().x());
      double y = view.y(i.house().z()) - i.house().height() / 100.0;
      MapView.Box box = new MapView.Box(x - i.half(), y - i.half(), x + i.half(), y + i.half());
      for (MapView.Box o : all) assertTrue(apart(box, o), box + " touches " + o);
      all.add(box);
    }
  }

  @Test
  void onTheGroundIconsStayOnTheirRoofs() {
    CityMap city = map(CityFactoryTest.city("weighted-2000"));
    MapView view = new MapView(100, 0, 300, SIZE);
    for (MapView.Icon i :
        view.icons(MapView.biggestFirst(city), 5, 0, 4, List.of(), h -> 0)) {
      double wide = view.x(i.house().at().maxX()) - view.x(i.house().at().minX());
      assertTrue(2 * i.half() < wide);
    }
  }

  @Test
  void aNameStaysInsideItsStreetOrIsLeftOut() {
    CityMap.Street lane = street("a", -60, -4, 60, 4);
    double road = 8 / 128.0 * SIZE;
    MapView view = new MapView(0, 0, 128, SIZE);
    MapView.Name name = view.names(List.of(lane), 2 * road, 0, 0, MapViewTest::width).getFirst();
    assertTrue(name.high() < road && name.high() > road / 2);
    assertTrue(view.names(List.of(lane), 2 * road, 0, road, MapViewTest::width).isEmpty());
  }

  @Test
  void flyingUpShowsMoreAndNeverLosesYou() {
    MapView near = new MapView(900, -700, 300, SIZE);
    MapView all = new MapView(0, 0, 2000, SIZE);
    assertEquals(near, near.out(300, all));
    assertEquals(all, near.out(9000, all));
    for (double across = 300; across <= 2000; across += 100) {
      MapView now = near.out(across, all);
      assertEquals(across, now.blocks(), 1e-6);
      assertTrue(now.x(900) >= 0 && now.x(900) <= SIZE);
      assertTrue(now.y(-700) >= 0 && now.y(-700) <= SIZE);
    }
  }

  @Test
  void aMapIsNearFromFarOutToClose() {
    assertEquals(0, new MapView(0, 0, 1600, SIZE).near(1600, 100));
    assertEquals(0.5, new MapView(0, 0, 400, SIZE).near(1600, 100), 1e-9);
    assertEquals(1, new MapView(0, 0, 100, SIZE).near(1600, 100));
    // All of a small city may be as close as a map gets.
    assertEquals(0, new MapView(0, 0, 80, SIZE).near(80, 100));
  }
}
