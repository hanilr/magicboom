package com.magicboom.progression;

import com.magicboom.block.DarkAltarBlock;
import com.magicboom.block.ModBlocks;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.quest.MasterService;
import com.magicboom.quest.QuestStage;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The dark pact ({@code docs/world.md} section 6): a player who has mastered Umbra learns one
 * forbidden spell at a charged dark altar on its platform, for 2 hearts, 8 amethyst shards, an echo
 * shard and the altar's charge. The player picks the spell on a screen, which runs
 * {@code /pact <spell>}.
 */
public final class ForbiddenRitual {
    public static final float HEALTH_COST = com.magicboom.config.Balance.f("ForbiddenRitual.HEALTH_COST", 4.0F);
    public static final int SHARDS = com.magicboom.config.Balance.i("ForbiddenRitual.SHARDS", 8);
    public static final double REACH = com.magicboom.config.Balance.d("ForbiddenRitual.REACH", 8.0);

    public enum Result {
        OK, NOT_MASTER, NOT_TAUGHT, NO_ALTAR, BAD_PLATFORM, NOT_CHARGED, NO_ITEMS, TOO_WEAK, UNKNOWN_SPELL, ALREADY_KNOWN
    }

    // The altar each player last opened. Server thread only.
    private static final Map<UUID, BlockPos> OPENED = new HashMap<>();

    private ForbiddenRitual() {
    }

    /** Whether the altar stands on a 3x3 polished blackstone platform with soul torches on its corners. */
    public static boolean platformValid(Level level, BlockPos altar) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.getBlockState(altar.offset(dx, -1, dz)).is(Blocks.POLISHED_BLACKSTONE)) {
                    return false;
                }
            }
        }
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                if (!level.getBlockState(altar.offset(dx, 0, dz)).is(Blocks.SOUL_TORCH)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static boolean mastered(ServerPlayer player) {
        return MasterService.progress(player, SpellSchool.UMBRA).stage() == QuestStage.MASTERED;
    }

    /** Whether the Keeper taught the player, or they already hold a forbidden spell. */
    public static boolean taught(ServerPlayer player) {
        var data = PlayerDataStore.get(player.serverLevel(), player.getUUID());
        return data.darkLesson() || data.learnedSpells().stream()
                .anyMatch(id -> SpellRegistry.INSTANCE.get(id).map(Spell::forbidden).orElse(false));
    }

    /** The forbidden spells the player has not learned yet, easiest first. */
    public static List<Spell> available(ServerPlayer player) {
        var known = PlayerDataStore.get(player.serverLevel(), player.getUUID()).learnedSpells();
        return SpellRegistry.INSTANCE.all().stream()
                .filter(spell -> spell.forbidden() && !known.contains(spell.id()))
                .sorted(Comparator.comparingInt(Spell::forbiddenPoints).thenComparing(spell -> spell.id().toString()))
                .toList();
    }

    public static Result check(ServerPlayer player, BlockPos altar) {
        if (!mastered(player)) {
            return Result.NOT_MASTER;
        }
        // The altar answers only the Keeper's pupil; whoever already holds a forbidden spell was one before the lesson existed.
        if (!taught(player)) {
            return Result.NOT_TAUGHT;
        }
        var state = player.serverLevel().getBlockState(altar);
        if (!state.is(ModBlocks.DARK_ALTAR.get()) || player.distanceToSqr(altar.getCenter()) > REACH * REACH) {
            return Result.NO_ALTAR;
        }
        if (!platformValid(player.serverLevel(), altar)) {
            return Result.BAD_PLATFORM;
        }
        return state.getValue(DarkAltarBlock.CHARGED) ? Result.OK : Result.NOT_CHARGED;
    }

    /** A click on the altar: says what is missing, or lists the spells that can be inscribed. */
    public static void open(ServerPlayer player, BlockPos altar) {
        Result result = check(player, altar);
        if (result != Result.OK) {
            player.sendSystemMessage(Component.translatable("message.magicboom.pact." + result.name().toLowerCase()));
            return;
        }
        OPENED.put(player.getUUID(), altar.immutable());
        com.magicboom.network.MagicBoomNetwork.sendToPlayer(player, new com.magicboom.network.PactPayload(available(player).stream()
                .map(spell -> new com.magicboom.network.PactPayload.Entry(spell.id().getPath(),
                        spell.displayName().orElse(spell.id().getPath()), spell.forbiddenPoints()))
                .toList()));
    }

    /** Carries out the pact for the spell the player picked. */
    public static Result perform(ServerPlayer player, ResourceLocation spellId) {
        BlockPos altar = OPENED.get(player.getUUID());
        Result result = altar == null ? Result.NO_ALTAR : check(player, altar);
        if (result == Result.OK) {
            Spell spell = SpellRegistry.INSTANCE.get(spellId).filter(Spell::forbidden).orElse(null);
            if (spell == null) {
                result = Result.UNKNOWN_SPELL;
            } else if (PlayerDataStore.get(player.serverLevel(), player.getUUID()).learnedSpells().contains(spellId)) {
                result = Result.ALREADY_KNOWN;
            } else if (player.getHealth() <= HEALTH_COST) {
                result = Result.TOO_WEAK;
            } else if (player.getInventory().countItem(Items.AMETHYST_SHARD) < SHARDS
                    || player.getInventory().countItem(Items.ECHO_SHARD) < 1) {
                result = Result.NO_ITEMS;
            } else {
                consume(player, Items.AMETHYST_SHARD, SHARDS);
                consume(player, Items.ECHO_SHARD, 1);
                player.setHealth(player.getHealth() - HEALTH_COST);
                var level = player.serverLevel();
                level.setBlock(altar, level.getBlockState(altar).setValue(DarkAltarBlock.CHARGED, false), 3);
                PlayerDataStore.learn(level, player.getUUID(), spellId);
                ForbiddenPoints.add(player, 1);
                OPENED.remove(player.getUUID());
                player.sendSystemMessage(Component.translatable("message.magicboom.pact.done", spell.displayName().orElse(spell.id().getPath())));
                return Result.OK;
            }
        }
        player.sendSystemMessage(Component.translatable("message.magicboom.pact." + result.name().toLowerCase()));
        return result;
    }

    private static void consume(ServerPlayer player, net.minecraft.world.item.Item item, int count) {
        int left = count;
        for (var stack : player.getInventory().items) {
            if (left > 0 && stack.is(item)) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }
    }

    public static void forget(UUID player) {
        OPENED.remove(player);
    }
}
