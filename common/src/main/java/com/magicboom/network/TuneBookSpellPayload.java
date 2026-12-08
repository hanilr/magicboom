package com.magicboom.network;

import com.magicboom.MagicBoom;
import com.magicboom.book.Tuning;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

/** Client to server: the player's settings for one spell of the book in the given hand. */
public record TuneBookSpellPayload(InteractionHand hand, ResourceLocation spell, Tuning tuning) implements CustomPacketPayload {
    public static final Type<TuneBookSpellPayload> TYPE = new Type<>(MagicBoom.id("tune_book_spell"));

    public static final StreamCodec<ByteBuf, TuneBookSpellPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL.map(off -> off ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND,
                    hand -> hand == InteractionHand.OFF_HAND), TuneBookSpellPayload::hand,
            ResourceLocation.STREAM_CODEC, TuneBookSpellPayload::spell,
            Tuning.STREAM_CODEC, TuneBookSpellPayload::tuning,
            TuneBookSpellPayload::new);

    @Override
    public Type<TuneBookSpellPayload> type() {
        return TYPE;
    }
}
