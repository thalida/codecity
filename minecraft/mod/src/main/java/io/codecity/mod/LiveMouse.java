package io.codecity.mod;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.sdl.SDL_MouseMotionEvent;
import org.lwjgl.system.MemoryStack;

/**
 * Where the mouse is this very moment. The game only asks once, before it waits for the screen and
 * works out the whole world, so what follows the mouse would always be a picture behind it.
 */
@Environment(EnvType.CLIENT)
final class LiveMouse {
  /** How many moves since then are looked through, more than any mouse makes in one picture. */
  private static final int MOST = 128;

  private static boolean hidden;

  private LiveMouse() {}

  /** In the same measure as a screen's own. */
  record Spot(double x, double y) {}

  /** Only looks at what has happened since. The game still gets to hear of all of it. */
  static Spot now(Minecraft mc) {
    var window = mc.getWindow();
    Spot known =
        new Spot(mc.mouseHandler.getScaledXPos(window), mc.mouseHandler.getScaledYPos(window));
    SDLEvents.SDL_PumpEvents();
    try (MemoryStack stack = MemoryStack.stackPush()) {
      SDL_Event.Buffer since = SDL_Event.malloc(MOST, stack);
      int many =
          SDLEvents.SDL_PeepEvents(
              since, SDLEvents.SDL_PEEKEVENT, SDLEvents.SDL_EVENT_MOUSE_MOTION,
              SDLEvents.SDL_EVENT_MOUSE_MOTION);
      int ours = SDLVideo.SDL_GetWindowID(window.handle());
      for (int i = many - 1; i >= 0; i--) {
        SDL_MouseMotionEvent last = since.get(i).motion();
        if (last.windowID() == ours)
          return new Spot(
              MouseHandler.getScaledXPos(window, last.x()),
              MouseHandler.getScaledYPos(window, last.y()));
      }
    }
    return known;
  }

  /** Hides the computer's own cursor while another is drawn in its place. */
  static void hide(boolean hide) {
    if (hide == hidden) return;
    hidden = hide;
    if (hide) SDLMouse.SDL_HideCursor();
    else SDLMouse.SDL_ShowCursor();
  }
}
