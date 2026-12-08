package com.magicboom.network;

import com.magicboom.MagicBoom;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Server to client: what the player wears in the accessory slots, so the client's screens count it. */
public record AccessoriesSyncPayload(List<ItemStack> items) implements CustomPacketPayload {
    public static final Type<AccessoriesSyncPayload> TYPE = new Type<>(MagicBoom.id("accessories_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AccessoriesSyncPayload> STREAM_CODEC =
            ItemStack.OPTIONAL_LIST_STREAM_CODEC.map(AccessoriesSyncPayload::new, AccessoriesSyncPayload::items);

    @Override
    public Type<AccessoriesSyncPayload> type() {
        return TYPE;
    }
}
