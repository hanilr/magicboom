package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: the text the player typed into the cast box. This is only the player's
 * intent; the server decides everything else.
 */
public record CastSpellPayload(String text) implements CustomPacketPayload {
    /**
     * Longest text the box accepts and the server reads. The longest planned incantation has
     * eleven letters, so this leaves plenty of room.
     */
    public static final int MAX_LENGTH = 32;

    public static final Type<CastSpellPayload> TYPE = new Type<>(MagicBoom.id("cast_spell"));

    // A longer string fails to decode, which disconnects a modified client instead of casting.
    public static final StreamCodec<ByteBuf, CastSpellPayload> STREAM_CODEC =
            ByteBufCodecs.stringUtf8(MAX_LENGTH).map(CastSpellPayload::new, CastSpellPayload::text);

    @Override
    public Type<CastSpellPayload> type() {
        return TYPE;
    }
}
