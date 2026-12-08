package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: the server's mana per second of each ability at 100%, and its regeneration. */
public record ArmorCostsPayload(float sight, float flight, float leap, float swift, float regen) implements CustomPacketPayload {
    public static final Type<ArmorCostsPayload> TYPE = new Type<>(MagicBoom.id("armor_costs"));

    public static final StreamCodec<ByteBuf, ArmorCostsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ArmorCostsPayload::sight, ByteBufCodecs.FLOAT, ArmorCostsPayload::flight,
            ByteBufCodecs.FLOAT, ArmorCostsPayload::leap, ByteBufCodecs.FLOAT, ArmorCostsPayload::swift,
            ByteBufCodecs.FLOAT, ArmorCostsPayload::regen, ArmorCostsPayload::new);

    @Override
    public Type<ArmorCostsPayload> type() {
        return TYPE;
    }
}
