package com.magicboom.spell;

import com.magicboom.spell.cast.CastResult;
import net.minecraft.server.level.ServerPlayer;

/**
 * The single entry point for every cast, whatever the casting path ({@code docs/tech.md}
 * section 3.2).
 */
public final class SpellCaster {
    private SpellCaster() {
    }

    /**
     * Casts the spell whose incantation the player typed.
     */
    public static CastResult castVerbal(ServerPlayer player, String typed) {
        // Placeholder until the cast pipeline lands; nothing is cast yet.
        return CastResult.MISTYPE;
    }
}
