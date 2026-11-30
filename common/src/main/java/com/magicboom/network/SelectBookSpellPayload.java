package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;

/**
 * Client to server: the player clicked a spell in the book selection screen. The hand says which
 * book; the server checks that hand again before changing anything.
 */
public record SelectBookSpellPayload(InteractionHand hand, ResourceLocation spell) implements CustomPacketPayload {
    public static final Type<SelectBookSpellPayload> TYPE = new Type<>(MagicBoom.id("select_book_spell"));

    private static final StreamCodec<ByteBuf, InteractionHand> HAND_CODEC =
            ByteBufCodecs.BOOL.map(main -> main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND,
                    hand -> hand == InteractionHand.MAIN_HAND);

    public static final StreamCodec<ByteBuf, SelectBookSpellPayload> STREAM_CODEC = StreamCodec.composite(
            HAND_CODEC, SelectBookSpellPayload::hand,
            ResourceLocation.STREAM_CODEC, SelectBookSpellPayload::spell,
            SelectBookSpellPayload::new);

    @Override
    public Type<SelectBookSpellPayload> type() {
        return TYPE;
    }
}
