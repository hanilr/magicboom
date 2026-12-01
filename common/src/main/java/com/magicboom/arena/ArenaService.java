package com.magicboom.arena;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The server side of the school arenas ({@code docs/combat.md}, {@code docs/world.md} section 11):
 * placing the arena island and its bridge, and the rift pads' throws.
 */
public final class ArenaService {
    /** Ticks a player waits before a rift pad throws them again (2 s). */
    public static final int RIFT_WAIT = 40;
    private static final int RIFT_TRIES = 16;
    // When each player may be thrown by a rift again (game time). Server thread only.
    private static final Map<UUID, Long> RIFT_READY = new HashMap<>();

    private ArenaService() {
    }

    /**
     * Places an arena's island and its bridge to the school. Called once per world by the hub's
     * versioned placement ({@link com.magicboom.world.RegnumHub}).
     */
    public static void place(ServerLevel regnum, ArenaSite site) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        StructureTemplate bridge = regnum.getStructureManager().getOrCreate(site.bridgeTemplate());
        bridge.placeInWorld(regnum, site.bridgeOrigin(), site.bridgeOrigin(), settings, regnum.getRandom(), Block.UPDATE_CLIENTS);
        StructureTemplate arena = regnum.getStructureManager().getOrCreate(site.template());
        arena.placeInWorld(regnum, site.origin(), site.origin(), settings, regnum.getRandom(), Block.UPDATE_CLIENTS);
    }

    /**
     * Turns the arena's rift spots into rift pads, from the boss's second phase on.
     */
    public static void openRifts(ServerLevel level, ArenaSite site) {
        for (BlockPos spot : site.riftSpots()) {
            level.setBlock(spot, com.magicboom.block.ModBlocks.ARENA_RIFT.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /**
     * A rift pad throws the player to a random free spot on the arena floor, at most once every
     * {@link #RIFT_WAIT} ticks per player. Returns whether it moved them.
     */
    public static boolean rift(ServerPlayer player, ArenaSite site) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        Long ready = RIFT_READY.get(player.getUUID());
        if (ready != null && now < ready) {
            return false;
        }
        RandomSource random = player.getRandom();
        for (int attempt = 0; attempt < RIFT_TRIES; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 2.0 + random.nextDouble() * (ArenaSite.FLOOR_RADIUS - 3);
            BlockPos feet = site.center().offset((int) Math.round(Math.cos(angle) * distance), 1,
                    (int) Math.round(Math.sin(angle) * distance));
            if (feet.closerThan(player.blockPosition(), 2.0) || !level.getBlockState(feet.below()).isSolid()
                    || !level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    || !level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty()) {
                continue;
            }
            level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
            player.teleportTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
            level.playSound(null, feet, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
            RIFT_READY.put(player.getUUID(), now + RIFT_WAIT);
            return true;
        }
        return false;
    }
}
