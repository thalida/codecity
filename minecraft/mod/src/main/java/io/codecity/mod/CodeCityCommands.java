package io.codecity.mod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import io.codecity.core.store.CityStore;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /codecity visit}, {@code sample}, {@code home} and {@code list}. */
final class CodeCityCommands {
  private CodeCityCommands() {}

  static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
    dispatcher.register(
        Commands.literal("codecity")
            .then(
                Commands.literal("visit")
                    .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                    // The whole line, since a plain word can't hold the slashes in an address.
                    .then(
                        Commands.argument("repo", StringArgument.greedyString())
                            .executes(
                                c ->
                                    visit(c.getSource(), StringArgument.getString(c, "repo")))))
            .then(
                Commands.literal("sample")
                    .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                    .executes(c -> sample(c.getSource())))
            .then(Commands.literal("home").executes(c -> home(c.getSource())))
            .then(Commands.literal("list").executes(c -> list(c.getSource()))));
  }

  private static int visit(CommandSourceStack source, String typed) throws CommandSyntaxException {
    ServerPlayer player = source.getPlayerOrException();
    String[] parts = typed.strip().split("\\s+", 2);
    try {
      CityTravel.visit(player, RepoAddress.parse(parts[0], parts.length > 1 ? parts[1] : null));
      return 1;
    } catch (LoadException e) {
      source.sendFailure(Component.literal(e.getMessage()));
      return 0;
    }
  }

  private static int sample(CommandSourceStack source) throws CommandSyntaxException {
    ServerPlayer player = source.getPlayerOrException();
    CityTravel.enter(player, CodeCityMod.services(source.getServer()).worlds().openSample());
    return 1;
  }

  private static int home(CommandSourceStack source) throws CommandSyntaxException {
    CityTravel.goHome(source.getPlayerOrException());
    return 1;
  }

  private static int list(CommandSourceStack source) {
    List<CityStore.Entry> cities = CodeCityMod.services(source.getServer()).cities().list();
    String names =
        cities.isEmpty()
            ? "No cities yet"
            : cities.stream().map(CityStore.Entry::name).collect(Collectors.joining(", "));
    source.sendSuccess(() -> Component.literal(names), false);
    return cities.size();
  }
}
