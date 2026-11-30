package com.magicboom.learning;

import com.magicboom.book.BookSync;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.progression.WizardXp;
import com.magicboom.spell.Spell;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

/**
 * The one way a player learns spells, whatever the source ({@code docs/design.md} section 5). It
 * stores the spell, tells the client, and gives the learn XP when the source grants it. A wand-only
 * variant is never learned on its own: it comes with its parent spell.
 */
public final class Learning {
    private Learning() {
    }

    /**
     * Teaches one spell. Returns whether it was new.
     */
    public static boolean learn(ServerPlayer player, Spell spell, LearningSource source) {
        boolean learned = store(player, spell, source);
        if (learned) {
            BookSync.learnedChanged(player);
        }
        return learned;
    }

    /**
     * Teaches several spells with one client update. Returns how many were new.
     */
    public static int learnAll(ServerPlayer player, Collection<Spell> spells, LearningSource source) {
        int learned = 0;
        for (Spell spell : spells) {
            if (store(player, spell, source)) {
                learned++;
            }
        }
        BookSync.learnedChanged(player);
        return learned;
    }

    private static boolean store(ServerPlayer player, Spell spell, LearningSource source) {
        if (spell.variantOf().isPresent()) {
            return false;
        }
        boolean learned = PlayerDataStore.learn(player.serverLevel(), player.getUUID(), spell.id());
        if (learned && source.grantsXp()) {
            WizardXp.grant(player, ServerConfigLoader.get().xpLearn());
        }
        return learned;
    }
}
