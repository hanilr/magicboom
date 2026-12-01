package com.magicboom.npc;

import com.magicboom.spell.SpellSchool;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.function.BiConsumer;

/**
 * A school master in the master's chamber of his tower ({@code docs/world.md} section 5.1): he
 * gives the school's quests and teaches its spells ({@code quest/MasterService}). He stands still
 * like the Keeper ({@link StillNpc}). Each school's master is its own entity type of this class.
 */
public class SchoolMasterEntity extends StillNpc {
    /**
     * Opens the dialogue for a player. Installed by {@code MasterService}.
     */
    public static BiConsumer<ServerPlayer, SchoolMasterEntity> interactHandler = (player, master) -> {
    };

    private final SpellSchool school;

    public SchoolMasterEntity(EntityType<? extends SchoolMasterEntity> type, Level level, SpellSchool school) {
        super(type, level);
        this.school = school;
    }

    public SpellSchool school() {
        return school;
    }

    @Override
    protected void talk(ServerPlayer player) {
        interactHandler.accept(player, this);
    }
}
