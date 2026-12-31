package io.codecity.mod.mixin;

import io.codecity.mod.AddRepo;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game passes a dialog's answer on without saying whose it is. */
@Mixin(ServerCommonPacketListenerImpl.class)
abstract class ServerCommonPacketListenerImplMixin {
  @Inject(method = "handleCustomClickAction", at = @At("TAIL"))
  private void codecity$answered(ServerboundCustomClickActionPacket sent, CallbackInfo info) {
    if ((Object) this instanceof ServerGamePacketListenerImpl game)
      AddRepo.answered(game.player, sent.id(), sent.payload());
  }
}
