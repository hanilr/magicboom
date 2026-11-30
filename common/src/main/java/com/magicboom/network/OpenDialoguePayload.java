package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * Server to client: show an NPC's dialogue screen ({@code docs/tech.md} section 4). The stage names
 * the lines to show ({@code dialogue.magicboom.<npc>.<stage>}); each option is a button
 * ({@code dialogue.magicboom.option.<option>}) whose choice goes back in a
 * {@link DialogueChoicePayload}.
 *
 * @param npcEntityId the speaking NPC's entity id
 * @param npc         the NPC kind, the middle part of the language keys (for now only {@code keeper})
 * @param stage       the dialogue stage
 * @param options     the option names, in button order; at most {@link #MAX_OPTIONS}
 */
public record OpenDialoguePayload(int npcEntityId, String npc, String stage, List<String> options) implements CustomPacketPayload {
    public static final Type<OpenDialoguePayload> TYPE = new Type<>(MagicBoom.id("open_dialogue"));
    public static final int MAX_OPTIONS = 8;
    private static final int MAX_NAME = 64;

    public static final StreamCodec<ByteBuf, OpenDialoguePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenDialoguePayload::npcEntityId,
            ByteBufCodecs.stringUtf8(MAX_NAME), OpenDialoguePayload::npc,
            ByteBufCodecs.stringUtf8(MAX_NAME), OpenDialoguePayload::stage,
            ByteBufCodecs.stringUtf8(MAX_NAME).apply(ByteBufCodecs.list(MAX_OPTIONS)), OpenDialoguePayload::options,
            OpenDialoguePayload::new);

    public OpenDialoguePayload {
        options = List.copyOf(options);
    }

    @Override
    public Type<OpenDialoguePayload> type() {
        return TYPE;
    }
}
