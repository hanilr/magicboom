package com.magicboom.arena;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * The server side of the school arenas ({@code docs/combat.md}, {@code docs/world.md} section 11):
 * placing the arena island and its bridge.
 */
public final class ArenaService {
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
}
