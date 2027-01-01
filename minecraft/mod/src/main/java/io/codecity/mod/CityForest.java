package io.codecity.mod;

import io.codecity.core.scan.Author;
import io.codecity.core.scan.Commit;
import io.codecity.core.tree.CityTree;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Tells a player's game which commits the trees of their city are, and who worked on the repo. */
public record CityForest(ResourceKey<Level> world, List<Standing> trees, List<Author> authors)
    implements CustomPacketPayload {
  /**
   * A tree where it stands.
   *
   * @param foot how high the ground under its trunk is
   */
  public record Standing(CityTree tree, int foot) implements Stop {
    static final StreamCodec<ByteBuf, Standing> CODEC =
        StreamCodec.composite(
            TREE, Standing::tree, ByteBufCodecs.VAR_INT, Standing::foot, Standing::new);
  }

  private static final StreamCodec<ByteBuf, Commit> COMMIT =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, Commit::sha,
          ByteBufCodecs.STRING_UTF8, Commit::date,
          ByteBufCodecs.VAR_INT, Commit::files,
          ByteBufCodecs.STRING_UTF8, Commit::folder,
          ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8),
          c -> new ArrayList<>(c.authors()),
          ByteBufCodecs.STRING_UTF8, Commit::subject,
          Commit::new);

  private static final StreamCodec<ByteBuf, CityTree> TREE =
      StreamCodec.composite(
          ByteBufCodecs.VAR_INT, CityTree::x,
          ByteBufCodecs.VAR_INT, CityTree::z,
          ByteBufCodecs.DOUBLE, CityTree::height,
          ByteBufCodecs.DOUBLE, CityTree::width,
          ByteBufCodecs.DOUBLE, CityTree::grown,
          ByteBufCodecs.DOUBLE, CityTree::when,
          ByteBufCodecs.VAR_INT, CityTree::habit,
          COMMIT, CityTree::commit,
          CityTree::new);

  private static final StreamCodec<ByteBuf, Author> AUTHOR =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, Author::name,
          ByteBufCodecs.VAR_INT, Author::commits,
          ByteBufCodecs.VAR_INT, Author::hue,
          Author::new);

  static final Type<CityForest> TYPE = new Type<>(CodeCityMod.id("forest"));
  static final StreamCodec<ByteBuf, CityForest> CODEC =
      StreamCodec.composite(
          ResourceKey.streamCodec(Registries.DIMENSION), CityForest::world,
          ByteBufCodecs.collection(ArrayList::new, Standing.CODEC), CityForest::trees,
          ByteBufCodecs.collection(ArrayList::new, AUTHOR), CityForest::authors,
          CityForest::new);

  static CityForest of(ResourceKey<Level> world, CityDrawing drawing) {
    return new CityForest(
        world,
        drawing.city().trees().stream()
            .map(t -> new Standing(t, drawing.ground().foot(t)))
            .toList(),
        drawing.city().authors());
  }

  @Override
  public Type<CityForest> type() {
    return TYPE;
  }
}
