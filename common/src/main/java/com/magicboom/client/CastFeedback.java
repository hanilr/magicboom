package com.magicboom.client;

import com.magicboom.network.SpellFeedbackPayload;
import com.magicboom.spell.SpellSounds;
import com.magicboom.spell.cast.CastResult;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

/**
 * Shows the server's answer to a cast. A success only shows the mana bar; the spell's own sound and
 * particles are the rest of the feedback. Every failure shows a message above the hotbar.
 */
public final class CastFeedback {
    private CastFeedback() {
    }

    private static Object name(String sent) {
        boolean key = sent.startsWith("spell.magicboom.") || sent.startsWith("item.magicboom.");
        return key ? Component.translatable(sent) : sent;
    }

    public static void show(SpellFeedbackPayload payload) {
        if (payload.result() == CastResult.SUCCESS) {
            ClientManaState.markSpent(Util.getMillis());
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setOverlayMessage(Component.translatable(payload.result().translationKey(),
                name(payload.spellName()), payload.cooldownSeconds()), false);
        // A mistype already plays the hurt sound through the damage it deals.
        if (payload.result() != CastResult.MISTYPE) {
            SpellSounds.resolve(SpellSounds.FAIL)
                    .map(BuiltInRegistries.SOUND_EVENT::get)
                    .ifPresent(sound -> minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F)));
        }
    }
}
