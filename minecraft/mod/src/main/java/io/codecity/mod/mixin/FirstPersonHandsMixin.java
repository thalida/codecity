package io.codecity.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import io.codecity.mod.MapDrawer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws a city's map right away, where the game has a blank page until it gets its picture. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonHandsMixin {
  /** An unfolded map is held up in front, wherever someone looks. */
  @ModifyReturnValue(method = "calculateMapTilt", at = @At("RETURN"))
  private float codecity$heldUp(float lowered) {
    return MapDrawer.lowered(lowered);
  }

  @Inject(method = "submitMap", at = @At("TAIL"))
  private void codecity$drawAtOnce(
      PoseStack pose, SubmitNodeCollector out, int light, boolean mainHand,
      FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
    if (mainHand ? state.hasMainHandMapData : state.hasOffHandMapData) return;
    LocalPlayer player = Minecraft.getInstance().player;
    if (player == null) return;
    ItemStack map = mainHand ? player.getMainHandItem() : player.getOffhandItem();
    MapDrawer.draw(map.get(DataComponents.MAP_ID), pose, out, false);
  }
}
