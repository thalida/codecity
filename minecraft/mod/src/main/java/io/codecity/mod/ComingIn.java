package io.codecity.mod;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps a loading screen up on the way from the menus into a city. The game first puts you where you
 * last were, and without this you would see that place, and fall if you had been flying there.
 */
@Environment(EnvType.CLIENT)
public final class ComingIn {
  private static Vec3 held;

  private ComingIn() {}

  static void start() {
    ClientTickEvents.END_CLIENT_TICK.register(ComingIn::tick);
    ClientPlayConnectionEvents.DISCONNECT.register((connection, mc) -> done());
  }

  public static boolean isWaiting() {
    return Minecraft.getInstance().gui.screen() instanceof Waiting;
  }

  private static void tick(Minecraft mc) {
    StartInCity.Going going = StartInCity.going();
    if (going == null || mc.level == null || mc.player == null) return;
    if (mc.level.dimension() == going.to()) {
      done();
      if (isWaiting()) mc.gui.setScreen(null);
      return;
    }
    if (held == null) held = mc.player.position();
    mc.player.setPos(held);
    mc.player.setDeltaMovement(Vec3.ZERO);
    // The game's own loading screen has to finish first.
    if (mc.gui.screen() == null) mc.gui.setScreen(new Waiting(going));
  }

  private static void done() {
    StartInCity.done();
    held = null;
  }

  /** Over the game's own background for a wait, as the city is being built behind it. */
  static final class Waiting extends GenericMessageScreen {
    Waiting(StartInCity.Going going) {
      super(Component.translatable("codecity.cities.building", going.repo().displayName()));
    }

    /** Without the box the game puts its message in. */
    @Override
    protected void init() {
      addRenderableWidget(
          LoadingLook.cancel(width, height, minecraft::disconnectWithSavingScreen));
    }

    @Override
    protected void repositionElements() {
      rebuildWidgets();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
      super.extractRenderState(g);
      StartInCity.Going going = StartInCity.going();
      if (going != null) LoadingLook.draw(g, font, going.repo().displayName(), going.step());
    }

    @Override
    public boolean isPauseScreen() {
      return false;
    }
  }
}
