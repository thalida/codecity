package io.codecity.core.style;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.codecity.core.city.City;
import io.codecity.core.layout.Facing;
import io.codecity.core.render.BlockRect;
import io.codecity.core.style.SampleStreet.Sample;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SampleStreetTest {
  private static final List<Sample> SAMPLES = SampleStreet.samples();

  @Test
  void fortyBuildings() {
    assertEquals(40, SAMPLES.size());
    for (int i = 0; i < 40; i++) {
      Sample s = SAMPLES.get(i);
      assertEquals(i + 1, s.number());
      assertEquals(Style.values()[i / 10], s.look().style());
      if (i > 0) {
        int before = SAMPLES.get(i - 1).building().base().minX();
        assertTrue(s.building().base().minX() >= before, s.label());
      }
    }
  }

  @Test
  void labelsReadPlainly() {
    assertEquals("1: Victorian, small, pristine", SAMPLES.get(0).label());
    assertEquals("7: Victorian, medium, lived-in", SAMPLES.get(6).label());
    assertEquals("16: Art deco, tall, abandoned", SAMPLES.get(15).label());
    assertEquals("30: Mid-century, tiny, worn", SAMPLES.get(29).label());
    assertEquals("31: Contemporary, small, pristine", SAMPLES.get(30).label());
  }

  @Test
  void nothingOverlaps() {
    City city = SampleStreet.city();
    BlockRect street = city.streets().getFirst().base();
    for (Sample a : SAMPLES) {
      BlockRect spaced = a.building().base().grow(1);
      assertFalse(spaced.overlaps(street), a.label());
      assertFalse(spaced.overlaps(city.plaza()), a.label());
      assertTrue(city.bounds().contains(spaced.minX(), spaced.minZ()), a.label());
      for (Sample b : SAMPLES) {
        if (a != b) assertFalse(spaced.overlaps(b.building().base().grow(1)), a.label());
      }
    }
  }

  @Test
  void nearFindsTheRightOne() {
    for (Sample s : SAMPLES) {
      BlockRect base = s.building().base();
      double x = (base.minX() + base.maxX()) / 2.0;
      double z = s.building().door() == Facing.SOUTH ? base.maxZ() + 1.5 : base.minZ() - 1.5;
      assertEquals(Optional.of(s), SampleStreet.near(x, z));
    }
    assertEquals(Optional.empty(), SampleStreet.near(-28, 0));
  }

  /** Real cities draw the same buildings as plain boxes, so the street must not use those. */
  @Test
  void drawsTheFinishedBuildings() {
    Sample s = SAMPLES.get(12);
    BuildingModel model = BuildingAssembler.build(s.building(), s.look());
    BlockRect area = model.area();
    Map<List<Integer>, String> drawn = new HashMap<>();
    for (int cx = area.minX() >> 4; cx <= area.maxX() >> 4; cx++) {
      for (int cz = area.minZ() >> 4; cz <= area.maxZ() >> 4; cz++) {
        SampleStreet.renderer().renderChunk(cx, cz, (x, y, z, b) -> drawn.put(List.of(x, y, z), b));
      }
    }
    for (int y = 1; y <= s.building().height(); y++) {
      for (int z = area.minZ(); z < area.maxZ(); z++) {
        for (int x = area.minX(); x < area.maxX(); x++) {
          assertEquals(model.get(x, y, z), drawn.get(List.of(x, y, z)));
        }
      }
    }
    assertTrue(drawn.containsKey(List.of(area.minX(), 0, area.minZ())));
  }
}
