package com.magicboom.command;

import com.magicboom.book.BookSync;
import com.magicboom.learning.Learning;
import com.magicboom.learning.LearningSource;
import com.magicboom.progression.ForbiddenPoints;
import com.magicboom.progression.WizardXp;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.magicboom.npc.KeeperStage;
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
 * behind them. {@code level} and {@code xp} came with wizard levels and {@code forbidden} with
 * forbidden points; {@code quest} arrives with its system.
 */
public final class MagicBoomCommand {
    /**
     * Operators only, as for vanilla cheat commands.
     */
    private static final int PERMISSION_LEVEL = 2;

    private static final DynamicCommandExceptionType UNKNOWN_SPELL =
            new DynamicCommandExceptionType(id -> Component.translatable("commands.magicboom.unknown_spell", id));

    private static final DynamicCommandExceptionType VARIANT_SPELL =
            new DynamicCommandExceptionType(id -> Component.translatable("commands.magicboom.variant_spell", id));

    private static final SuggestionProvider<CommandSourceStack> SPELLS = (context, builder) ->
            SharedSuggestionProvider.suggestResource(SpellRegistry.INSTANCE.all().stream().map(Spell::id), builder);

    private static final SuggestionProvider<CommandSourceStack> KEEPER_STAGES = (context, builder) ->
            SharedSuggestionProvider.suggest(java.util.Arrays.stream(KeeperStage.values()).map(KeeperStage::serializedName), builder);

    private static final com.mojang.brigadier.exceptions.DynamicCommandExceptionType UNKNOWN_STAGE =
            new com.mojang.brigadier.exceptions.DynamicCommandExceptionType(
                    stage -> Component.translatable("commands.magicboom.keeper.unknown_stage", stage));

    private MagicBoomCommand() {
    }

    public static void init() {
        CommandRegistrationEvent.EVENT.register((dispatcher, registry, selection) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // Clicked from the dark altar's chat lines; open to everyone, and the ritual checks the rest.
        dispatcher.register(Commands.literal("pact").then(Commands.argument("spell", com.mojang.brigadier.arguments.StringArgumentType.word())
                .executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    var result = com.magicboom.progression.ForbiddenRitual.perform(player, com.magicboom.MagicBoom.id(
                            com.mojang.brigadier.arguments.StringArgumentType.getString(context, "spell")));
                    return result == com.magicboom.progression.ForbiddenRitual.Result.OK ? 1 : 0;
                })));
        dispatcher.register(Commands.literal("magicboom")
                .requires(source -> source.hasPermission(PERMISSION_LEVEL))
                // The wizard level is otherwise only seen while the mana bar shows.
                .then(Commands.literal("level").then(Commands.argument("players", EntityArgument.players()).executes(context -> {
                    for (var player : EntityArgument.getPlayers(context, "players")) {
                        int level = com.magicboom.data.PlayerDataStore.get(player.serverLevel(), player.getUUID()).wizardLevel();
                        context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.translatable(
                                "commands.magicboom.level", player.getDisplayName(), level), false);
                    }
                    return 1;
                })))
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
                .then(Commands.literal("level").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.literal("set").then(Commands.argument("level", IntegerArgumentType.integer(1))
                                .executes(MagicBoomCommand::setLevel)))))
                .then(Commands.literal("xp").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.literal("add").then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                .executes(MagicBoomCommand::addXp)))))
                .then(Commands.literal("forbidden").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.literal("set").then(Commands.argument("points", IntegerArgumentType.integer(0))
                                .executes(MagicBoomCommand::setForbidden)))))
                .then(Commands.literal("quest").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.literal("master").executes(MagicBoomCommand::masterSchools))))
                .then(Commands.literal("keeper").then(Commands.argument("players", EntityArgument.players())
                        .then(Commands.literal("stage").then(Commands.argument("stage", StringArgumentType.word()).suggests(KEEPER_STAGES)
                                .executes(MagicBoomCommand::setKeeperStage)))
                        .then(Commands.literal("reset").executes(MagicBoomCommand::resetKeeper))))
                .then(Commands.literal("reset").then(Commands.argument("players", EntityArgument.players())
                        .executes(MagicBoomCommand::reset)))
                .then(Commands.literal("locate")
                        .executes(context -> locate(context, null))
                        .then(Commands.argument("school", StringArgumentType.word())
                                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(com.magicboom.spell.SpellSchool.values())
                                                .filter(school -> com.magicboom.world.SchoolSite.of(school).isPresent())
                                                .map(com.magicboom.spell.SpellSchool::getSerializedName), b))
                                .executes(context -> locate(context, StringArgumentType.getString(context, "school")))))
                .then(Commands.literal("world")
                        .then(Commands.literal("tide").executes(context -> {
                            com.magicboom.world.GroundEvents.forceTide();
                            context.getSource().sendSuccess(() -> Component.literal("A dread tide starts for players on the Regnum ground."), true);
                            return 1;
                        }))
                        .then(Commands.literal("raid").executes(context -> {
                            com.magicboom.world.VillageRaids.forceRaid();
                            context.getSource().sendSuccess(() -> Component.literal("A dread raid starts in the village a player on the Regnum ground is standing in."), true);
                            return 1;
                        }))
                        .then(Commands.literal("patrol").executes(context -> {
                            com.magicboom.world.VillageRaids.forcePatrol();
                            context.getSource().sendSuccess(() -> Component.literal("A marauder patrol comes to the village a player on the Regnum ground is standing in."), true);
                            return 1;
                        }))
                        .then(Commands.literal("wanderer").executes(context -> {
                            com.magicboom.world.GroundEvents.forceWanderer();
                            context.getSource().sendSuccess(() -> Component.literal("A wandering wizard comes to a player on the Regnum ground."), true);
                            return 1;
                        })))
                .then(Commands.literal("reload").executes(MagicBoomCommand::reload)));
    }

    // Wand-only variants come with their parent spell and are never taught on their own.
    private static List<ResourceLocation> allSpells() {
        return SpellRegistry.INSTANCE.all().stream().filter(spell -> spell.variantOf().isEmpty()).map(Spell::id).toList();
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
        List<Spell> loaded = spells.stream().map(SpellRegistry.INSTANCE::get).flatMap(java.util.Optional::stream).toList();
        if (loaded.stream().anyMatch(spell -> spell.variantOf().isPresent())) {
            throw VARIANT_SPELL.create(spells.get(0).toString());
        }
        int changed = 0;
        for (ServerPlayer player : players) {
            changed += Learning.learnAll(player, loaded, LearningSource.COMMAND);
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

    private static int setLevel(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        int level = IntegerArgumentType.getInteger(context, "level");
        for (ServerPlayer player : players) {
            WizardXp.setLevel(player, level);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.level.success",
                players.size(), level), true);
        return players.size();
    }

    private static int addXp(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        int amount = IntegerArgumentType.getInteger(context, "amount");
        for (ServerPlayer player : players) {
            WizardXp.grant(player, amount);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.xp.success",
                amount, players.size()), true);
        return players.size();
    }

    /** Marks every school as mastered, to reach what comes after the schools. */
    private static int masterSchools(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            for (com.magicboom.spell.SpellSchool school : com.magicboom.spell.SpellSchool.values()) {
                com.magicboom.data.PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), school,
                        new com.magicboom.quest.QuestProgress(com.magicboom.quest.QuestStage.MASTERED, 0, 0));
            }
            com.magicboom.npc.KeeperService.callIfReady(player);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.quest.mastered", players.size()), true);
        return players.size();
    }

    private static int setForbidden(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        int points = IntegerArgumentType.getInteger(context, "points");
        for (ServerPlayer player : players) {
            ForbiddenPoints.set(player, points);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.forbidden.success",
                players.size(), points), true);
        return players.size();
    }

    /**
     * Sets how far the players are in the Keeper's dialogue. A stage from {@code accept} on (other
     * than {@code refuse}) also marks them as joined; earlier stages and {@code refuse} do not. For
     * tests and operators; learned spells and the shrine bonus are left alone.
     */
    private static int setKeeperStage(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        String name = StringArgumentType.getString(context, "stage");
        KeeperStage stage = KeeperStage.byName(name);
        if (!stage.serializedName().equals(name)) {
            throw UNKNOWN_STAGE.create(name);
        }
        boolean joined = stage.ordinal() >= KeeperStage.ACCEPT.ordinal();
        for (ServerPlayer player : players) {
            PlayerDataStore.setKeeper(player.serverLevel(), player.getUUID(), joined, stage);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.keeper.stage.success",
                players.size(), stage.serializedName()), true);
        return players.size();
    }

    /**
     * Starts the Keeper's dialogue over: not joined, first meeting, no refused shrines. The shrine
     * bonus stays claimed, so it cannot be gained twice.
     */
    private static int resetKeeper(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            PlayerDataStore.setKeeper(player.serverLevel(), player.getUUID(), false, KeeperStage.FIRST_MEETING);
            PlayerDataStore.clearRefusedShrines(player.serverLevel(), player.getUUID());
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.keeper.reset.success",
                players.size()), true);
        return players.size();
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            PlayerDataStore.reset(player.serverLevel(), player.getUUID());
            // The live mana came from the old data; read the fresh entry instead.
            ManaService.reload(player);
            BookSync.learnedChanged(player);
            WizardXp.sync(player);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.magicboom.reset.success",
                players.size()), true);
        return players.size();
    }

    /**
     * Reloads the server config, then the datapacks (spell JSON included) the same way vanilla
     * {@code /reload} does, then applies the new maximum mana to everyone online.
     */
    /** Tells where a school's tower stands in the Regnum (all of them without a name), with a click-to-teleport. */
    private static int locate(CommandContext<CommandSourceStack> context, String name) {
        int found = 0;
        for (com.magicboom.spell.SpellSchool school : com.magicboom.spell.SpellSchool.values()) {
            java.util.Optional<com.magicboom.world.SchoolSite> site = com.magicboom.world.SchoolSite.of(school);
            if (site.isEmpty() || name != null && !school.getSerializedName().equals(name)) {
                continue;
            }
            net.minecraft.core.BlockPos at = site.get().center();
            String where = at.getX() + " " + (at.getY() + 1) + " " + at.getZ();
            context.getSource().sendSuccess(() -> Component.literal(school.getSerializedName() + " school, in the Regnum: " + where)
                    .withStyle(style -> style.withClickEvent(new net.minecraft.network.chat.ClickEvent(
                            net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND, "/execute in magicboom:regnum run tp @s " + where))
                            .withColor(net.minecraft.ChatFormatting.AQUA)), false);
            found++;
        }
        if (found == 0) {
            context.getSource().sendFailure(Component.literal("No school named " + name));
        }
        return found;
    }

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
