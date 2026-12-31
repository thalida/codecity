package io.codecity.mod;

import io.codecity.core.client.LoadException;
import io.codecity.core.client.RepoAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.Input;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.CustomAll;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.dialog.input.TextInput;
import net.minecraft.server.level.ServerPlayer;

/** Asks for a repo in one of Minecraft's own dialogs, and takes whoever answers to its city. */
public final class AddRepo {
  private static final Identifier ANSWER = CodeCityMod.id("add_repo");
  private static final String REPO = "repo";
  private static final int WIDE = 260;
  private static final int BUTTON = 120;
  private static final int LONGEST = 512;

  private AddRepo() {}

  static void ask(ServerPlayer player) {
    ask(player, "", null);
  }

  /** @param problem with what they typed before, or null */
  private static void ask(ServerPlayer player, String typed, String problem) {
    List<DialogBody> says = new ArrayList<>();
    says.add(
        new PlainMessage(
            Component.literal("Which repo? Type it as owner/repo, or paste its web address."),
            WIDE));
    if (problem != null)
      says.add(
          new PlainMessage(Component.literal(problem).withStyle(ChatFormatting.RED), WIDE));
    TextInput box =
        new TextInput(WIDE, Component.literal("Repo"), false, typed, LONGEST, Optional.empty());
    CommonDialogData about =
        new CommonDialogData(
            Component.literal("Add a repo"), Optional.empty(), true, false, DialogAction.CLOSE,
            says, List.of(new Input(REPO, box)));
    player.openDialog(
        Holder.direct(
            new MultiActionDialog(
                about,
                List.of(
                    new ActionButton(
                        new CommonButtonData(Component.literal("Go there"), BUTTON),
                        Optional.of(new CustomAll(ANSWER, Optional.empty())))),
                Optional.of(
                    new ActionButton(
                        new CommonButtonData(Component.literal("Cancel"), BUTTON),
                        Optional.empty())),
                2)));
  }

  /** What someone's game answers a dialog with, ours or not. */
  public static void answered(ServerPlayer player, Identifier id, Optional<Tag> with) {
    if (!id.equals(ANSWER) || !CityWorlds.isLobby(player.level())) return;
    String typed =
        with.filter(CompoundTag.class::isInstance)
            .map(t -> ((CompoundTag) t).getStringOr(REPO, ""))
            .orElse("");
    try {
      CityTravel.visit(player, RepoAddress.parse(typed, null));
    } catch (LoadException e) {
      ask(player, typed.length() > LONGEST ? "" : typed, e.getMessage());
    }
  }
}
