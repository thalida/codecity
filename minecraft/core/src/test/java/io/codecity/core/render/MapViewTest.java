package io.codecity.core.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.BuildingColors;
import io.codecity.core.city.City;
import io.codecity.core.city.CityBuilding;
import io.codecity.core.city.CityFactoryTest;
import java.util.List;
import org.junit.jupiter.api.Test;

class MapViewTest {
  private static final int VOID = -1;
  private static final double SIZE = 128;

  private static CityMap map(City city) {
    return CityMap.of(city, b -> new CityMap.Door(b.door(), 0, 0));
  }

  private static CityMap.Street street(String name, int minX, int minZ, int maxX, int maxZ) {
    BlockRect r = new BlockRect(minX, minZ, maxX, maxZ);
    return new CityMap.Street(r, maxX - minX > maxZ - minZ, name);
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
      if (b.lot()) continue;
      int x = (int) view.x((b.base().minX() + b.base().maxX()) / 2.0);
      int y = (int) view.y((b.base().minZ() + b.base().maxZ()) / 2.0);
      assertEquals(BuildingColors.ofIcon(b.color()), dots[y * 512 + x], b.path());
    }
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
  void zoomingOutGoesFromOneViewToTheOther() {
    MapView near = new MapView(100, 200, 300, SIZE);
    MapView all = new MapView(-900, 50, 4000, SIZE);
    assertEquals(near, near.towards(all, 0));
    assertEquals(all, near.towards(all, 1));
    double last = near.blocks();
    for (double by = 0.1; by < 1; by += 0.1) {
      MapView now = near.towards(all, by);
      assertTrue(now.blocks() > last && now.blocks() < all.blocks());
      assertTrue(now.x() < near.x() && now.x() > all.x());
      last = now.blocks();
    }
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
      List<MapView.Name> names = view.names(city.streets(), 5, 0, MapViewTest::width);
      assertFalse(names.isEmpty());
      for (MapView.Name a : names) {
        MapView.Box box = box(a);
        assertTrue(box.left() >= 0 && box.right() <= SIZE, a.toString());
        assertTrue(box.top() >= 0 && box.bottom() <= SIZE, a.toString());
        for (MapView.Name b : names) {
          MapView.Box other = box(b);
          boolean apart =
              box.right() <= other.left() || other.right() <= box.left()
                  || box.bottom() <= other.top() || other.bottom() <= box.top();
          assertTrue(a == b || apart, a + " touches " + b);
        }
      }
    }
  }

  private static MapView.Box box(MapView.Name n) {
    double wide = (n.turned() ? n.high() : width(n.text()) * n.high()) / 2;
    double tall = (n.turned() ? width(n.text()) * n.high() : n.high()) / 2;
    return new MapView.Box(n.x() - wide, n.y() - tall, n.x() + wide, n.y() + tall);
  }

  @Test
  void theWiderStreetKeepsItsNameWhereTwoCross() {
    MapView view = new MapView(0, 0, 128, SIZE);
    CityMap.Street side = street("side", -2, -10, 3, 10);
    CityMap.Street main = street("main", -60, -7, 60, 8);
    List<MapView.Name> names = view.names(List.of(side, main), 5, 0, MapViewTest::width);
    assertEquals(List.of("main"), names.stream().map(MapView.Name::text).toList());
  }

  @Test
  void aNameTooLongForItsStreetIsLeftOut() {
    MapView view = new MapView(0, 0, 128, SIZE);
    CityMap.Street lane = street("components", 0, 0, 20, 5);
    assertTrue(view.names(List.of(lane), 5, 0, MapViewTest::width).isEmpty());
  }

  @Test
  void aNameStaysInsideItsStreetOrIsLeftOut() {
    CityMap.Street lane = street("a", -60, -4, 60, 4);
    double road = 8 / 128.0 * SIZE;
    MapView view = new MapView(0, 0, 128, SIZE);
    MapView.Name name = view.names(List.of(lane), 2 * road, 0, MapViewTest::width).getFirst();
    assertTrue(name.high() < road && name.high() > road / 2);
    assertTrue(view.names(List.of(lane), 2 * road, road, MapViewTest::width).isEmpty());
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
}
