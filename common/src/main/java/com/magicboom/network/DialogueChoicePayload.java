package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: the player picked an option on an NPC's dialogue screen ({@code docs/tech.md}
 * section 4). The server checks that it offered that option to this player, at that NPC, and that
 * the player still stands near it.
 */
public record DialogueChoicePayload(int npcEntityId, String option) implements CustomPacketPayload {
    public static final Type<DialogueChoicePayload> TYPE = new Type<>(MagicBoom.id("dialogue_choice"));

    public static final StreamCodec<ByteBuf, DialogueChoicePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DialogueChoicePayload::npcEntityId,
            ByteBufCodecs.stringUtf8(64), DialogueChoicePayload::option,
            DialogueChoicePayload::new);

    @Override
    public Type<DialogueChoicePayload> type() {
        return TYPE;
    }
}
