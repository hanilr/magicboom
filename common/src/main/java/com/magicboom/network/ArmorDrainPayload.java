package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client, once a second: the mana the armor just took and the mana regeneration, per second. */
public record ArmorDrainPayload(float paid, float regen) implements CustomPacketPayload {
    public static final Type<ArmorDrainPayload> TYPE = new Type<>(MagicBoom.id("armor_drain"));

    public static final StreamCodec<ByteBuf, ArmorDrainPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ArmorDrainPayload::paid, ByteBufCodecs.FLOAT, ArmorDrainPayload::regen, ArmorDrainPayload::new);

    @Override
    public Type<ArmorDrainPayload> type() {
        return TYPE;
    }
}
