package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Server to client: opens the dark pact's list of spells. A pick runs {@code /pact <spell>}. */
public record PactPayload(List<Entry> spells) implements CustomPacketPayload {
    public static final Type<PactPayload> TYPE = new Type<>(MagicBoom.id("pact"));

    public record Entry(String spell, String name, int points) {
        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Entry::spell, ByteBufCodecs.STRING_UTF8, Entry::name,
                ByteBufCodecs.VAR_INT, Entry::points, Entry::new);
    }

    public static final StreamCodec<ByteBuf, PactPayload> STREAM_CODEC =
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()).map(PactPayload::new, PactPayload::spells);

    @Override
    public Type<PactPayload> type() {
        return TYPE;
    }
}
