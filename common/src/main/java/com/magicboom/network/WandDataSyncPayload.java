package com.magicboom.network;

import com.magicboom.MagicBoom;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Server to client: the spell each loaded wand part grants, keyed like {@code size_mini}, so the
 * tooltip and the radial menu can name a wand's spells. Sent on join and after every reload.
 */
public record WandDataSyncPayload(Map<String, Part> parts) implements CustomPacketPayload {
    /**
     * One part's spell, the spell whose learning unlocks it (the parent of a variant, else the
     * spell itself), and its incantation. The incantation is empty for a wand-only variant, which
     * is named through its lang key instead.
     */
    public record Part(ResourceLocation spell, ResourceLocation baseSpell, String incantation) {
        public static final StreamCodec<ByteBuf, Part> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Part::spell,
                ResourceLocation.STREAM_CODEC, Part::baseSpell,
                ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH), Part::incantation,
                Part::new);
    }

    public static final Type<WandDataSyncPayload> TYPE = new Type<>(MagicBoom.id("wand_data_sync"));

    // There are 15 parts; the cap only guards against a broken or hostile packet.
    private static final int MAX_PARTS = 256;
    private static final int MAX_KEY_LENGTH = 64;
    public static final int MAX_NAME_LENGTH = 64;

    public static final StreamCodec<ByteBuf, WandDataSyncPayload> STREAM_CODEC =
            ByteBufCodecs.<ByteBuf, String, Part, Map<String, Part>>map(
                            HashMap::new, ByteBufCodecs.stringUtf8(MAX_KEY_LENGTH), Part.STREAM_CODEC, MAX_PARTS)
                    .map(WandDataSyncPayload::new, WandDataSyncPayload::parts);

    public WandDataSyncPayload {
        parts = Map.copyOf(parts);
    }

    @Override
    public Type<WandDataSyncPayload> type() {
        return TYPE;
    }
}
