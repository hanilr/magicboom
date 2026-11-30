package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Server to client: the spells the player has learned, so the book screen can mark the ones that
 * can also be cast verbally or with a wand ({@code docs/books.md} section 3).
 */
public record LearnedSpellsSyncPayload(List<ResourceLocation> spells) implements CustomPacketPayload {
    public static final Type<LearnedSpellsSyncPayload> TYPE = new Type<>(MagicBoom.id("learned_spells_sync"));

    public static final StreamCodec<ByteBuf, LearnedSpellsSyncPayload> STREAM_CODEC =
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()).map(LearnedSpellsSyncPayload::new, LearnedSpellsSyncPayload::spells);

    @Override
    public Type<LearnedSpellsSyncPayload> type() {
        return TYPE;
    }
}
