package io.codecity.mod;

import net.minecraft.world.level.saveddata.maps.MapId;

/** What Minecraft is about to draw a map from doesn't say which map it is, so this adds it. */
public interface KnowsItsMap {
  MapId codecity$map();

  void codecity$setMap(MapId id);
}
