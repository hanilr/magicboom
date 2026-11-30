package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;

/**
 * Client to server: the player picked a spell in the wand's radial menu. The hand says which
 * wand; the index is the slot, 0 to 2. The server checks both before changing anything.
 */
public record SelectWandSpellPayload(InteractionHand hand, int index) implements CustomPacketPayload {
    public static final Type<SelectWandSpellPayload> TYPE = new Type<>(MagicBoom.id("select_wand_spell"));

    private static final StreamCodec<ByteBuf, InteractionHand> HAND_CODEC =
            ByteBufCodecs.BOOL.map(main -> main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND,
                    hand -> hand == InteractionHand.MAIN_HAND);

    public static final StreamCodec<ByteBuf, SelectWandSpellPayload> STREAM_CODEC = StreamCodec.composite(
            HAND_CODEC, SelectWandSpellPayload::hand,
            ByteBufCodecs.VAR_INT, SelectWandSpellPayload::index,
            SelectWandSpellPayload::new);

    @Override
    public Type<SelectWandSpellPayload> type() {
        return TYPE;
    }
}
