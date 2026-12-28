package io.codecity.mod;

import io.codecity.mod.FriendsSent.Friend;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/** Where the others in a city are, gliding between the times the server says so. */
@Environment(EnvType.CLIENT)
final class Friends {
  private static final double GLIDES_IN = CityTravel.TELLS_EVERY * 50.0;

  private record Seen(Friend now, float fromX, float fromZ, long since) {
    Friend here() {
      double part = Math.clamp((Util.getMillis() - since) / GLIDES_IN, 0, 1);
      return new Friend(
          now.id(), now.name(), (float) Mth.lerp(part, fromX, now.x()),
          (float) Mth.lerp(part, fromZ, now.z()));
    }
  }

  private static Map<UUID, Seen> seen = Map.of();

  private Friends() {}

  static void start() {
    ClientPlayNetworking.registerGlobalReceiver(
        FriendsSent.TYPE, (sent, context) -> heard(sent.friends()));
    ClientPlayConnectionEvents.DISCONNECT.register((connection, mc) -> seen = Map.of());
  }

  static void heard(List<Friend> friends) {
    Map<UUID, Seen> next = new HashMap<>();
    for (Friend f : friends) {
      Seen was = seen.get(f.id());
      Friend from = was == null ? f : was.here();
      next.put(f.id(), new Seen(f, from.x(), from.z(), Util.getMillis()));
    }
    seen = next;
  }

  static List<Friend> here() {
    return seen.values().stream().map(Seen::here).toList();
  }
}
