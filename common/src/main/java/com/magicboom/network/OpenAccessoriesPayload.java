package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: open the accessory slots. */
public record OpenAccessoriesPayload() implements CustomPacketPayload {
    public static final Type<OpenAccessoriesPayload> TYPE = new Type<>(MagicBoom.id("open_accessories"));

    public static final StreamCodec<ByteBuf, OpenAccessoriesPayload> STREAM_CODEC = StreamCodec.unit(new OpenAccessoriesPayload());

    @Override
    public Type<OpenAccessoriesPayload> type() {
        return TYPE;
    }
}
