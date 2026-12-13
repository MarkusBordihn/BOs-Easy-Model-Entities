/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.easymodelentities.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.markusbordihn.easymodelentities.data.profile.ModelType;
import de.markusbordihn.easymodelentities.item.EasyModelEntitiesItems;
import de.markusbordihn.easymodelentities.registry.EasyModelServices;
import de.markusbordihn.easymodelentities.spawn.EasyModelSpawnSupport;
import java.util.Collection;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class EasyModelGiveCommand {

  private static final String PLAYERS_ARGUMENT = "players";
  private static final String COUNT_ARGUMENT = "count";
  private static final int MAX_COUNT = 64;

  private EasyModelGiveCommand() {}

  static ArgumentBuilder<CommandSourceStack, ?> register() {
    return Commands.literal("give")
        .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
        .then(
            Commands.argument(PLAYERS_ARGUMENT, EntityArgument.players())
                .then(
                    EasyModelEntitiesCommand.profileIdArgument()
                        .executes(context -> give(context, 1))
                        .then(
                            Commands.argument(
                                    COUNT_ARGUMENT, IntegerArgumentType.integer(1, MAX_COUNT))
                                .executes(
                                    context ->
                                        give(
                                            context,
                                            IntegerArgumentType.getInteger(
                                                context, COUNT_ARGUMENT))))));
  }

  private static Optional<Item> spawnItem(Identifier profileId) {
    return EasyModelServices.profileService()
        .getProfile(profileId)
        .map(
            profile ->
                profile.modelType() == ModelType.BLOCK_ENTITY
                    ? EasyModelEntitiesItems.blockSpawnItem()
                    : EasyModelEntitiesItems.entitySpawnItem());
  }

  private static int give(CommandContext<CommandSourceStack> context, int count)
      throws CommandSyntaxException {
    CommandSourceStack source = context.getSource();
    Identifier profileId = EasyModelEntitiesCommand.parseProfileId(context);
    Optional<String> rejectionMessage = EasyModelSpawnSupport.spawnItemRejection(profileId);
    if (rejectionMessage.isPresent()) {
      source.sendFailure(Component.literal(rejectionMessage.get()));
      return 0;
    }

    Optional<Item> item = spawnItem(profileId);
    if (item.isEmpty()) {
      source.sendFailure(
          Component.literal("Easy Model Entities spawn items are not registered."));
      return 0;
    }

    Collection<ServerPlayer> players = EntityArgument.getPlayers(context, PLAYERS_ARGUMENT);
    for (ServerPlayer player : players) {
      giveToPlayer(player, EasyModelEntitiesItems.forProfile(item.get(), profileId), count);
    }

    String itemName = EasyModelEntitiesItems.displayName(profileId);
    String recipients =
        players.size() == 1
            ? players.iterator().next().getName().getString()
            : players.size() + " players";
    source.sendSuccess(
        () -> Component.literal("Gave " + count + " " + itemName + " to " + recipients + "."),
        true);
    return players.size();
  }

  private static void giveToPlayer(ServerPlayer player, ItemStack template, int count) {
    int remaining = count;
    while (remaining > 0) {
      int stackSize = Math.min(remaining, template.getMaxStackSize());
      remaining -= stackSize;
      ItemStack stack = template.copyWithCount(stackSize);
      player.getInventory().add(stack);
      if (!stack.isEmpty()) {
        player.drop(stack, false, Prediction.SERVER_ONLY);
      }
    }
    player.containerMenu.broadcastChanges();
  }
}
