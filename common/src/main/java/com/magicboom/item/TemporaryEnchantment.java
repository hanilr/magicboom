package com.magicboom.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * The enchantment Capio ({@code enchant}) lent an item, and the overworld game time at which it is
 * taken back ({@code docs/balance.md} section 6). Synced to clients, so a creative inventory that
 * sends the stack back keeps the mark.
 */
public record TemporaryEnchantment(Holder<Enchantment> enchantment, long expiresAt) {
    public static final Codec<TemporaryEnchantment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Enchantment.CODEC.fieldOf("enchantment").forGetter(TemporaryEnchantment::enchantment),
            Codec.LONG.fieldOf("expires_at").forGetter(TemporaryEnchantment::expiresAt)
    ).apply(instance, TemporaryEnchantment::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TemporaryEnchantment> STREAM_CODEC = StreamCodec.composite(
            Enchantment.STREAM_CODEC, TemporaryEnchantment::enchantment,
            ByteBufCodecs.VAR_LONG, TemporaryEnchantment::expiresAt,
            TemporaryEnchantment::new);
}
