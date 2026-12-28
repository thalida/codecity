package io.codecity.mod.pack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Finds the particles and music a pack names among the game's own. */
public final class AirNames {
  private AirNames() {}

  /** @throws IllegalArgumentException when the game has nothing like it */
  public static ParticleOptions particle(String says) {
    JsonElement json;
    try {
      if (says.startsWith("{")) json = JsonParser.parseString(says);
      else {
        json = new JsonObject();
        json.getAsJsonObject().addProperty("type", says);
      }
    } catch (JsonParseException e) {
      throw new IllegalArgumentException("that isn't written the way JSON is", e);
    }
    return ParticleTypes.CODEC
        .parse(JsonOps.INSTANCE, json)
        .getOrThrow(why -> new IllegalArgumentException("Minecraft has no particle like " + says));
  }

  /** @throws IllegalArgumentException when the game has no sound with this name */
  public static Holder<SoundEvent> music(String name) {
    Identifier id = Identifier.tryParse(name);
    if (id == null) throw new IllegalArgumentException(name + " can't be a name");
    return BuiltInRegistries.SOUND_EVENT
        .get(id)
        .orElseThrow(() -> new IllegalArgumentException("Minecraft has no music called " + name));
  }
}
