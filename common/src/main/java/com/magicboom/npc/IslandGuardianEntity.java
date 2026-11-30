package com.magicboom.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.function.BiConsumer;

/**
 * The Island Guardian on the Regnum hub (owner decision, 2026-11-30): he teaches {@code Pervenire}
 * so players can glide from the launch pads to the islands. He stands still like the Keeper
 * ({@link StillNpc}).
 */
public final class IslandGuardianEntity extends StillNpc {
    /**
     * Opens the dialogue for a player. Installed by {@code GuardianService}.
     */
    public static BiConsumer<ServerPlayer, IslandGuardianEntity> interactHandler = (player, guardian) -> {
    };

    public IslandGuardianEntity(EntityType<? extends IslandGuardianEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void talk(ServerPlayer player) {
        interactHandler.accept(player, this);
    }
}
