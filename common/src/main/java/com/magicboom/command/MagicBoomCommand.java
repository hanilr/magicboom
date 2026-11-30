package com.magicboom.command;

import com.magicboom.book.BookSync;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellRegistry;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * {@code /magicboom}: operator commands from {@code docs/tech.md} section 6 that have a system
 * behind them in v0.1. {@code level}, {@code forbidden}, and {@code quest} arrive with their
 * systems.
 */
public final class MagicBoomCommand {
    /**
     * Operators only, as for vanilla cheat commands.
     */
    private static final int PERMISSION_LEVEL = 2;

    private static final DynamicCommandExceptionType UNKNOWN_SPELL =
            new DynamicCommandExceptionType(id -> Component.translatable("commands.magicboom.unknown_spell", id));

    private static final SuggestionProvider<CommandSourceStack> SPELLS = (context, builder) ->
            SharedSuggestionProvider.suggestResource(SpellRegistry.INSTANCE.all().stream().map(Spell::id), builder);

    private MagicBoomCommand() {
    }

    public static void init() {
        CommandRegistrationEvent.EVENT.register((dispatcher, registry, selection) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("magicboom")
                .requires(source -> source.hasPermission(PERMISSION_LEVEL))
                .then(Commands.literal("learn").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.literal("all").executes(context -> learn(context, allSpells())))
                        .then(Commands.argument("spell", ResourceLocationArgument.id()).suggests(SPELLS)
                                .executes(context -> learn(context, List.of(spellArgument(context)))))))
                .then(Commands.literal("forget").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.literal("all").executes(context -> forget(context, null)))
                        .then(Commands.argument("spell", ResourceLocationArgument.id()).suggests(SPELLS)
                                .executes(context -> forget(context, spellArgument(context))))))
                .then(Commands.literal("mana").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.literal("set").then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                .executes(MagicBoomCommand::setMana)))))
                .then(Commands.literal("reset").then(Commands.argument("players", EntityArgument.players())
                        .executes(MagicBoomCommand::reset)))
                .then(Commands.literal("reload").executes(MagicBoomCommand::reload)));
    }

    private static List<ResourceLocation> allSpells() {
        return SpellRegistry.INSTANCE.all().stream().map(Spell::id).toList();
    }

    /**
     * Reads the spell argument and checks that a spell with that id is loaded.
     */
    private static ResourceLocation spellArgument(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, "spell");
        if (SpellRegistry.INSTANCE.get(id).isEmpty()) {
            throw UNKNOWN_SPELL.create(id.toString());
        }
        return id;
    }

    private static int learn(CommandContext<CommandSourceStack> context, List<ResourceLocation> spells)
            throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        int changed = 0;
        for (ServerPlayer player : players) {
            for (ResourceLocation spell : spells) {
                if (PlayerDataStore.learn(player.serverLevel(), player.getUUID(), spell)) {
                    changed++;
                }
            }
            BookSync.learnedChanged(player);
        }
        int count = changed;
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.learn.success",
                spells.size(), players.size(), count), true);
        return changed;
    }

    /**
     * Removes one spell, or every learned spell when {@code spell} is null.
     */
    private static int forget(CommandContext<CommandSourceStack> context, ResourceLocation spell)
            throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        int changed = 0;
        for (ServerPlayer player : players) {
            PlayerData data = PlayerDataStore.get(player.serverLevel(), player.getUUID());
            List<ResourceLocation> spells = spell == null ? new ArrayList<>(data.learnedSpells()) : List.of(spell);
            for (ResourceLocation id : spells) {
                if (PlayerDataStore.forget(player.serverLevel(), player.getUUID(), id)) {
                    changed++;
                }
            }
            BookSync.learnedChanged(player);
        }
        int count = changed;
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.forget.success",
                players.size(), count), true);
        return changed;
    }

    private static int setMana(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        double amount = DoubleArgumentType.getDouble(context, "amount");
        for (ServerPlayer player : players) {
            ManaService.set(player, amount);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.mana.success",
                players.size(), amount), true);
        return players.size();
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            PlayerDataStore.reset(player.serverLevel(), player.getUUID());
            // The live mana came from the old data; read the fresh entry instead.
            ManaService.reload(player);
            BookSync.learnedChanged(player);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.reset.success",
                players.size()), true);
        return players.size();
    }

    /**
     * Reloads the server config, then the datapacks (spell JSON included) the same way vanilla
     * {@code /reload} does, then applies the new maximum mana to everyone online.
     */
    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        ServerConfigLoader.load();
        server.reloadResources(server.getPackRepository().getSelectedIds()).whenComplete((ignored, error) ->
                server.execute(() -> {
                    for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                        ManaService.refreshMax(player);
                    }
                    if (error == null) {
                        source.sendSuccess(() -> Component.translatable("commands.magicboom.reload.success"), true);
                    } else {
                        source.sendFailure(Component.translatable("commands.magicboom.reload.failed"));
                    }
                }));
        return 1;
    }
}
