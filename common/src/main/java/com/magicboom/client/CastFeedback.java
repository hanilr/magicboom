package com.magicboom.client;

import com.magicboom.network.SpellFeedbackPayload;
import com.magicboom.spell.cast.CastResult;
import net.minecraft.Util;

/**
 * Shows the server's answer to a cast.
 */
public final class CastFeedback {
    private CastFeedback() {
    }

    public static void show(SpellFeedbackPayload payload) {
        if (payload.result() == CastResult.SUCCESS) {
            ClientManaState.markSpent(Util.getMillis());
        }
    }
}
