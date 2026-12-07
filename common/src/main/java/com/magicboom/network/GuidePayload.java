package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Server to client: opens the guide book with the numbers of every loaded spell, so the pages never
 * drift from the data the server really uses.
 */
public record GuidePayload(List<Entry> spells) implements CustomPacketPayload {
    public static final Type<GuidePayload> TYPE = new Type<>(MagicBoom.id("guide"));

    /** One spell page. An empty incantation means the spell cannot be spoken; an empty school, none. */
    public record Entry(ResourceLocation spell, String incantation, String school, int manaCost, int cooldownTicks,
                        boolean forbidden) {
        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC = StreamCodec.of((buffer, entry) -> {
            ResourceLocation.STREAM_CODEC.encode(buffer, entry.spell());
            ByteBufCodecs.STRING_UTF8.encode(buffer, entry.incantation());
            ByteBufCodecs.STRING_UTF8.encode(buffer, entry.school());
            ByteBufCodecs.VAR_INT.encode(buffer, entry.manaCost());
            ByteBufCodecs.VAR_INT.encode(buffer, entry.cooldownTicks());
            ByteBufCodecs.BOOL.encode(buffer, entry.forbidden());
        }, buffer -> new Entry(ResourceLocation.STREAM_CODEC.decode(buffer), ByteBufCodecs.STRING_UTF8.decode(buffer),
                ByteBufCodecs.STRING_UTF8.decode(buffer), ByteBufCodecs.VAR_INT.decode(buffer),
                ByteBufCodecs.VAR_INT.decode(buffer), ByteBufCodecs.BOOL.decode(buffer)));
    }

    public static final StreamCodec<ByteBuf, GuidePayload> STREAM_CODEC =
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()).map(GuidePayload::new, GuidePayload::spells);

    @Override
    public Type<GuidePayload> type() {
        return TYPE;
    }
}
