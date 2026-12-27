package io.codecity.mod.mixin;

import io.codecity.mod.KnowsItsMap;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.world.level.saveddata.maps.MapId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(MapRenderState.class)
abstract class MapRenderStateMixin implements KnowsItsMap {
  @Unique private MapId codecity$map;

  @Override
  public MapId codecity$map() {
    return codecity$map;
  }

  @Override
  public void codecity$setMap(MapId id) {
    codecity$map = id;
  }
}
