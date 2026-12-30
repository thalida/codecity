package io.codecity.mod.pack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Finds the particles, sounds, items and blocks a pack names among the game's own. */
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
  public static Holder<SoundEvent> sound(String name) {
    Identifier id = id(name);
    return BuiltInRegistries.SOUND_EVENT
        .get(id)
        .orElseThrow(() -> new IllegalArgumentException("Minecraft has no sound called " + name));
  }

  /** @throws IllegalArgumentException when the game has no item with this name */
  public static Item item(String name) {
    return BuiltInRegistries.ITEM
        .getOptional(id(name))
        .orElseThrow(() -> new IllegalArgumentException("Minecraft has no item called " + name));
  }

  /**
   * Whether a block is one of these.
   *
   * @throws IllegalArgumentException when the game has no block with one of the names
   */
  public static Predicate<BlockState> blocks(String names) {
    Predicate<BlockState> any = s -> false;
    for (String each : names.split(",")) {
      String name = each.strip();
      if (name.startsWith("#")) {
        TagKey<Block> tag = TagKey.create(Registries.BLOCK, id(name.substring(1)));
        any = any.or(s -> s.is(tag));
        continue;
      }
      Block block =
          BuiltInRegistries.BLOCK
              .getOptional(id(name))
              .orElseThrow(
                  () -> new IllegalArgumentException("Minecraft has no block called " + name));
      any = any.or(s -> s.is(block));
    }
    return any;
  }

  private static Identifier id(String name) {
    Identifier id = Identifier.tryParse(name);
    if (id == null) throw new IllegalArgumentException(name + " can't be a name");
    return id;
  }
}
