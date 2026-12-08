package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client, once a second: how much mana the wearer lost over the last second. */
public record ArmorDrainPayload(float net) implements CustomPacketPayload {
    public static final Type<ArmorDrainPayload> TYPE = new Type<>(MagicBoom.id("armor_drain"));

    public static final StreamCodec<ByteBuf, ArmorDrainPayload> STREAM_CODEC = 
            ByteBufCodecs.FLOAT.map(ArmorDrainPayload::new, ArmorDrainPayload::net);

    @Override
    public Type<ArmorDrainPayload> type() {
        return TYPE;
    }
}
