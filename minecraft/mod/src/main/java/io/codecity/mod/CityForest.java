package io.codecity.mod;

import io.codecity.core.facts.CommitFacts;
import io.codecity.core.facts.Facts;
import io.codecity.core.facts.Person;
import io.codecity.core.settings.Scale;
import io.codecity.core.tree.CityTree;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Tells a player's game which commits the trees of their city are, and who worked on the repo.
 *
 * @param people those with the most commits first
 * @param changed from the fewest files a commit changed to the most
 * @param commits from the fewest commits someone made to the most
 */
public record CityForest(
    ResourceKey<Level> world, List<Standing> trees, List<Person> people, Scale changed,
    Scale commits)
    implements CustomPacketPayload {
  /**
   * A tree where it stands.
   *
   * @param foot how high the ground under its trunk is
   */
  public record Standing(CityTree tree, int foot, CommitFacts commit) {
    static final StreamCodec<ByteBuf, Standing> CODEC =
        StreamCodec.composite(
            TREE, Standing::tree, ByteBufCodecs.VAR_INT, Standing::foot,
            COMMIT, Standing::commit, Standing::new);
  }

  private static final StreamCodec<ByteBuf, CommitFacts> COMMIT =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, CommitFacts::number,
          ByteBufCodecs.STRING_UTF8, CommitFacts::subject,
          ByteBufCodecs.VAR_LONG, CommitFacts::second,
          CityIcons.known(ByteBufCodecs.VAR_INT), CommitFacts::files,
          ByteBufCodecs.STRING_UTF8, CommitFacts::folder,
          ByteBufCodecs.BOOL, CommitFacts::gone,
          ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8),
          c -> new ArrayList<>(c.people()),
          CommitFacts::new);

  private static final StreamCodec<ByteBuf, CityTree> TREE =
      StreamCodec.composite(
          ByteBufCodecs.VAR_INT, CityTree::x,
          ByteBufCodecs.VAR_INT, CityTree::z,
          ByteBufCodecs.DOUBLE, CityTree::height,
          ByteBufCodecs.DOUBLE, CityTree::width,
          ByteBufCodecs.DOUBLE, CityTree::grown,
          ByteBufCodecs.DOUBLE, CityTree::when,
          ByteBufCodecs.STRING_UTF8, CityTree::commit,
          CityTree::new);

  private static final StreamCodec<ByteBuf, Person> PERSON =
      StreamCodec.composite(
          ByteBufCodecs.STRING_UTF8, Person::name,
          CityIcons.known(ByteBufCodecs.VAR_INT), Person::commits,
          ByteBufCodecs.VAR_INT, Person::hue,
          Person::new);

  private static final StreamCodec<ByteBuf, Scale> SCALE =
      StreamCodec.composite(
          ByteBufCodecs.DOUBLE, Scale::low,
          ByteBufCodecs.DOUBLE, Scale::usual,
          ByteBufCodecs.DOUBLE, Scale::high,
          Scale::new);

  static final Type<CityForest> TYPE = new Type<>(CodeCityMod.id("forest"));
  static final StreamCodec<ByteBuf, CityForest> CODEC =
      StreamCodec.composite(
          ResourceKey.streamCodec(Registries.DIMENSION), CityForest::world,
          ByteBufCodecs.collection(ArrayList::new, Standing.CODEC), CityForest::trees,
          ByteBufCodecs.collection(ArrayList::new, PERSON), CityForest::people,
          SCALE, CityForest::changed,
          SCALE, CityForest::commits,
          CityForest::new);

  static CityForest of(ResourceKey<Level> world, CityDrawing drawing) {
    return of(world, drawing.city().trees(), drawing.ground()::foot, drawing.city().facts());
  }

  public static CityForest of(
      ResourceKey<Level> world, List<CityTree> trees, ToIntFunction<CityTree> foot, Facts facts) {
    return new CityForest(
        world,
        trees.stream()
            .map(t -> new Standing(t, foot.applyAsInt(t), facts.commits().get(t.commit())))
            .toList(),
        facts.people(), facts.ends().changed(), facts.ends().commits());
  }

  @Override
  public Type<CityForest> type() {
    return TYPE;
  }
}
