package io.codecity.mod.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.codecity.mod.KnowsItsMap;
import io.codecity.mod.MapDrawer;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hands the maps of cities over to be drawn sharply. */
@Mixin(MapRenderer.class)
abstract class MapRendererMixin {
  @Inject(method = "extractRenderState", at = @At("TAIL"))
  private void codecity$remember(
      MapId id, MapItemSavedData data, MapRenderState state, CallbackInfo ci) {
    ((KnowsItsMap) state).codecity$setMap(id);
  }

  @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
  private void codecity$draw(
      MapRenderState state, PoseStack pose, SubmitNodeCollector out, boolean inFrame, int light,
      CallbackInfo ci) {
    if (MapDrawer.draw(((KnowsItsMap) state).codecity$map(), pose, out, inFrame)) ci.cancel();
  }
}
