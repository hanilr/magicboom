package com.magicboom.progression;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;

/** The day count that daily rules run on. */
public final class GameDay {
    private GameDay() {
    }

    /** The overworld's day; with the daylight cycle off, days still pass by the world's own clock. */
    public static long of(MinecraftServer server) {
        boolean sun = server.overworld().getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
        return (sun ? server.overworld().getDayTime() : server.overworld().getGameTime()) / 24000L;
    }
}
