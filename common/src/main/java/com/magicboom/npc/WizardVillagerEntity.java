package com.magicboom.npc;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * A wizard who lives in one of the Regnum ground's villages (owner decision, 2026-12-06). He
 * stands where the village put him ({@link StillNpc}) and says one of a few lines when spoken to.
 */
public final class WizardVillagerEntity extends StillNpc {
    /** How many lines there are ({@code dialogue.magicboom.wizard_villager.1} and on). */
    public static final int LINES = 6;

    public WizardVillagerEntity(EntityType<? extends WizardVillagerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void talk(ServerPlayer player) {
        int line = 1 + random.nextInt(LINES);
        player.displayClientMessage(Component.translatable("dialogue.magicboom.wizard_villager." + line), false);
    }
}
