package com.magicboom.arena;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ArenaDataTest {
    @Test
    void lastClearSurvivesSaveAndLoad() {
        ArenaData data = new ArenaData();
        data.setLastClear("arena_arcanum", 1234L);
        ArenaData restored = ArenaData.read(data.write(new CompoundTag()));
        assertEquals(1234L, restored.lastClear("arena_arcanum"));
        assertEquals(-1L, restored.lastClear("arena_ignis"));
    }

    @Test
    void aSavedArenaLoadsRestingOrIdleNeverRunning() {
        ArenaData data = new ArenaData();
        data.setLastClear("arena_arcanum", 500L);
        assertEquals(ArenaFight.Stage.RESTING, data.fightOnLoad("arena_arcanum").stage());
        assertEquals(500L, data.fightOnLoad("arena_arcanum").clearedAt());
        assertEquals(ArenaFight.Stage.IDLE, data.fightOnLoad("arena_ignis").stage());
    }
}
