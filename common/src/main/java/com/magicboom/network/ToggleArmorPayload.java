package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: switch the ability of the forbidden armor piece in this slot (0 hood to 3 boots); -1 only asks for the costs. */
public record ToggleArmorPayload(int slot) implements CustomPacketPayload {
    public static final Type<ToggleArmorPayload> TYPE = new Type<>(MagicBoom.id("toggle_armor"));

    public static final StreamCodec<ByteBuf, ToggleArmorPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(ToggleArmorPayload::new, ToggleArmorPayload::slot);

    @Override
    public Type<ToggleArmorPayload> type() {
        return TYPE;
    }
}
