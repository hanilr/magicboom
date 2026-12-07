package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.entity.LairBoss;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.ExplosionEvent;
import dev.architectury.event.events.common.InteractionEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.AABB;

/** A lair's treasure chest stays shut, and unbroken, while the lair's boss lives. */
public final class LairChests {
    private static final double GUARDED = 64.0;

    private LairChests() {
    }

    // shortcut: a hopper dug in under a chest still drains it; guard the container itself if that gets used.
    public static void init() {
        // TNT and creepers leave a locked chest standing; breaking one would spill the treasure.
        ExplosionEvent.DETONATE.register((level, explosion, entities) -> explosion.getToBlow().removeIf(pos -> locked(level, pos)));
        InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) ->
                refuse(player, pos) ? EventResult.interruptFalse() : EventResult.pass());
        BlockEvent.BREAK.register((level, pos, state, player, xp) ->
                refuse(player, pos) ? EventResult.interruptFalse() : EventResult.pass());
    }

    private static boolean refuse(Player player, BlockPos pos) {
        boolean locked = !player.isCreative() && locked(player.level(), pos);
        if (locked) {
            player.displayClientMessage(Component.translatable("message.magicboom.lair_chest_locked"), true);
        }
        return locked;
    }

    /** Server side: the client never learns a chest's loot table. */
    public static boolean locked(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) || chest.getLootTable() == null) {
            return false;
        }
        var table = chest.getLootTable().location();
        return (table.equals(MagicBoom.id("chests/boss_lair")) || table.equals(MagicBoom.id("chests/mega_lair")))
                && !level.getEntitiesOfClass(LairBoss.class, new AABB(pos).inflate(GUARDED), LivingEntity::isAlive).isEmpty();
    }
}
