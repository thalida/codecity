package io.codecity.mod;

import io.codecity.core.city.City;
import io.codecity.core.city.SignLines;
import io.codecity.core.city.SignPost;
import io.codecity.core.settings.SettingsLoader;
import io.codecity.core.settings.SignPostSettings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The sign posts of one city, by the chunk each block is in. */
final class SignPosts {
  /** A hanging sign's lines fit about this many letters. */
  private static final int LETTERS = 9;
  private static final int LINES = 4;

  private final Map<Long, Map<BlockPos, BlockState>> blocks = new HashMap<>();
  private final Map<Long, List<CompoundTag>> texts = new HashMap<>();

  SignPosts(City city) {
    SignPostSettings look = SettingsLoader.signPosts();
    if (look.height() == 0) return;
    BlockState post = CityDrawing.state(look.post());
    BlockState sign = CityDrawing.state(look.sign());
    BlockState light = CityDrawing.state(look.light());
    for (SignPost p : SignPost.of(city)) {
      BlockPos foot = new BlockPos(p.x(), 1, p.z());
      for (int y = 0; y < look.height(); y++) put(foot.above(y), post);
      if (!light.isAir()) put(foot.above(look.height()), light);
      BlockPos top = foot.above(look.height() - 1);
      hang(top, p.side(), sign);
      hang(top, p.main(), sign);
    }
  }

  private void hang(BlockPos top, SignPost.Arm arm, BlockState sign) {
    BlockPos at = top.offset(arm.dx(), 0, arm.dz());
    // The writing is on the sides that look across the street it names.
    Direction faces = arm.dx() != 0 ? Direction.SOUTH : Direction.EAST;
    BlockState turned = sign.trySetValue(BlockStateProperties.HORIZONTAL_FACING, faces);
    put(at, turned);
    if (!(turned.getBlock() instanceof SignBlock)) return;
    texts.computeIfAbsent(chunk(at), k -> new ArrayList<>()).add(written(at, arm.name()));
  }

  private void put(BlockPos at, BlockState state) {
    blocks.computeIfAbsent(chunk(at), k -> new HashMap<>()).put(at, state);
  }

  private static long chunk(BlockPos at) {
    return ChunkPos.pack(at.getX() >> 4, at.getZ() >> 4);
  }

  /** The same on both sides, glowing so it can be read at night, and waxed so nobody edits it. */
  private static CompoundTag written(BlockPos at, String name) {
    ListTag lines = new ListTag();
    for (String line : SignLines.of(name, LETTERS, LINES)) lines.add(StringTag.valueOf(line));
    CompoundTag text = new CompoundTag();
    text.put("messages", lines);
    text.putString("color", "white");
    text.putBoolean("has_glowing_text", true);
    CompoundTag tag = new CompoundTag();
    tag.putString("id", "minecraft:hanging_sign");
    tag.putInt("x", at.getX());
    tag.putInt("y", at.getY());
    tag.putInt("z", at.getZ());
    tag.put("front_text", text);
    tag.put("back_text", text.copy());
    tag.putBoolean("is_waxed", true);
    return tag;
  }

  void draw(int chunkX, int chunkZ, BiConsumer<BlockPos, BlockState> out) {
    blocks.getOrDefault(ChunkPos.pack(chunkX, chunkZ), Map.of()).forEach(out);
  }

  /** What the signs in a chunk say, the way the game saves it. */
  List<CompoundTag> texts(int chunkX, int chunkZ) {
    return texts.getOrDefault(ChunkPos.pack(chunkX, chunkZ), List.of());
  }
}
