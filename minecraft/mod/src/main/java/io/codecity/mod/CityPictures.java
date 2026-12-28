package io.codecity.mod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.codecity.core.render.BlockRect;
import io.codecity.mod.pack.Hung;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.SectionPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Which file's picture hangs where. Every chunk carries its own, so the game saves them with its
 * blocks and sends them to each player who gets the chunk.
 */
public final class CityPictures {
  /** One picture, and the path of its file. */
  public record Of(String path, Hung place) {
    static final Codec<Of> CODEC =
        RecordCodecBuilder.create(
            i ->
                i.group(
                        Codec.STRING.fieldOf("path").forGetter(Of::path),
                        Hung.CODEC.fieldOf("place").forGetter(Of::place))
                    .apply(i, Of::new));
  }

  private static final AttachmentType<List<Of>> TYPE =
      AttachmentRegistry.create(
          CodeCityMod.id("pictures"),
          b ->
              b.persistent(Of.CODEC.listOf())
                  .syncWith(
                      StreamCodec.composite(
                              ByteBufCodecs.STRING_UTF8, Of::path,
                              Hung.STREAM_CODEC, Of::place,
                              Of::new)
                          .apply(ByteBufCodecs.list()),
                      AttachmentSyncPredicate.all()));

  private CityPictures() {}

  /** The game only knows what a chunk carries once this has been said. */
  static void register() {}

  static void put(ChunkAccess chunk, List<Of> pictures) {
    if (!pictures.isEmpty()) chunk.setAttached(TYPE, List.copyOf(pictures));
  }

  /** Hangs these on what stands there now, in place of any others in those chunks. */
  public static void show(ServerLevel world, BlockRect on, List<Of> pictures) {
    for (int x = chunk(on.minX()); x <= chunk(on.maxX() - 1); x++)
      for (int z = chunk(on.minZ()); z <= chunk(on.maxZ() - 1); z++) {
        int cx = x;
        int cz = z;
        var here =
            pictures.stream()
                .filter(p -> chunk(p.place.at().getX()) == cx && chunk(p.place.at().getZ()) == cz)
                .toList();
        world.getChunk(x, z).setAttached(TYPE, here.isEmpty() ? null : here);
      }
  }

  /** What hangs on a file's building, as far as the player's game has it. */
  static List<Hung> of(Level level, BlockRect base, String path) {
    List<Hung> out = new ArrayList<>();
    for (int x = chunk(base.minX()); x <= chunk(base.maxX() - 1); x++)
      for (int z = chunk(base.minZ()); z <= chunk(base.maxZ() - 1); z++) {
        if (!level.getChunkSource().hasChunk(x, z)) continue;
        for (Of p : level.getChunk(x, z).getAttachedOrElse(TYPE, List.of()))
          if (p.path.equals(path)) out.add(p.place);
      }
    return out;
  }

  private static int chunk(int block) {
    return SectionPos.blockToSectionCoord(block);
  }
}
