package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: set one of a forbidden piece's settings (slot 0 hood to 3 boots; climb is the robe's second). */
public record TuneArmorPayload(int slot, boolean climb, int percent) implements CustomPacketPayload {
    public static final Type<TuneArmorPayload> TYPE = new Type<>(MagicBoom.id("tune_armor"));

    public static final StreamCodec<ByteBuf, TuneArmorPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TuneArmorPayload::slot, ByteBufCodecs.BOOL, TuneArmorPayload::climb,
            ByteBufCodecs.VAR_INT, TuneArmorPayload::percent, TuneArmorPayload::new);

    @Override
    public Type<TuneArmorPayload> type() {
        return TYPE;
    }
}
