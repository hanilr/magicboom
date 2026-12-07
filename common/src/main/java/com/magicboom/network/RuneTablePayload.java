package com.magicboom.network;

import com.magicboom.MagicBoom;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Server to client: the rune table's spells; {@code rune} is a rune's ordinal, or -1 for none. */
public record RuneTablePayload(BlockPos table, List<Entry> spells) implements CustomPacketPayload {
    public static final Type<RuneTablePayload> TYPE = new Type<>(MagicBoom.id("rune_table"));

    public record Entry(ResourceLocation spell, String name, int rune) {
    }

    private static final StreamCodec<RegistryFriendlyByteBuf, Entry> ENTRY = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, Entry::spell,
            ByteBufCodecs.STRING_UTF8, Entry::name,
            ByteBufCodecs.VAR_INT, Entry::rune,
            Entry::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, RuneTablePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, RuneTablePayload::table,
            ENTRY.apply(ByteBufCodecs.list()), RuneTablePayload::spells,
            RuneTablePayload::new);

    @Override
    public Type<RuneTablePayload> type() {
        return TYPE;
    }
}
