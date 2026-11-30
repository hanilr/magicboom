package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: the player's mana for the HUD. The server owns the real value.
 */
public record ManaSyncPayload(double current, double max) implements CustomPacketPayload {
    public static final Type<ManaSyncPayload> TYPE = new Type<>(MagicBoom.id("mana_sync"));

    public static final StreamCodec<ByteBuf, ManaSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, ManaSyncPayload::current,
            ByteBufCodecs.DOUBLE, ManaSyncPayload::max,
            ManaSyncPayload::new);

    @Override
    public Type<ManaSyncPayload> type() {
        return TYPE;
    }
}
