package com.magicboom.network;

import com.magicboom.MagicBoom;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: set a rune into a spell at a rune table. */
public record ApplyRunePayload(BlockPos table, ResourceLocation spell, int rune) implements CustomPacketPayload {
    public static final Type<ApplyRunePayload> TYPE = new Type<>(MagicBoom.id("apply_rune"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ApplyRunePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ApplyRunePayload::table,
            ResourceLocation.STREAM_CODEC, ApplyRunePayload::spell,
            ByteBufCodecs.VAR_INT, ApplyRunePayload::rune,
            ApplyRunePayload::new);

    @Override
    public Type<ApplyRunePayload> type() {
        return TYPE;
    }
}
