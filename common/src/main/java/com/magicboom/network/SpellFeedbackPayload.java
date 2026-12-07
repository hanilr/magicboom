package com.magicboom.network;

import com.magicboom.MagicBoom;
import com.magicboom.spell.cast.CastResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: the outcome of a cast. Sent for every attempt, including failures.
 *
 * @param spellName       the incantation, or the typed text when it matched nothing
 * @param cooldownSeconds seconds left on the cooldown; only set for {@link CastResult#ON_COOLDOWN}
 */
public record SpellFeedbackPayload(CastResult result, String spellName, int cooldownSeconds)
        implements CustomPacketPayload {
    public static final Type<SpellFeedbackPayload> TYPE = new Type<>(MagicBoom.id("spell_feedback"));

    // Longer than typed text: a lang key such as item.magicboom.netherite_spell_book must fit.
    public static final int MAX_NAME_LENGTH = 64;

    private static final StreamCodec<ByteBuf, CastResult> RESULT_CODEC =
            ByteBufCodecs.VAR_INT.map(index -> CastResult.values()[index], CastResult::ordinal);

    public static final StreamCodec<ByteBuf, SpellFeedbackPayload> STREAM_CODEC = StreamCodec.composite(
            RESULT_CODEC, SpellFeedbackPayload::result,
            ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH), SpellFeedbackPayload::spellName,
            ByteBufCodecs.VAR_INT, SpellFeedbackPayload::cooldownSeconds,
            SpellFeedbackPayload::new);

    @Override
    public Type<SpellFeedbackPayload> type() {
        return TYPE;
    }
}
