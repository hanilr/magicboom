package com.magicboom.spell;

import com.magicboom.MagicBoom;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * The two enchantments of wands and spell books (owner decision, 2026-12-06): Potency adds
 * {@value #POTENCY_PER_LEVEL} of spell power a level, Swiftness takes {@value #SWIFTNESS_PER_LEVEL}
 * off the cooldown a level. Both are data ({@code data/magicboom/enchantment}); this reads their levels.
 */
public final class CastEnchants {
    public static final ResourceKey<Enchantment> POTENCY = ResourceKey.create(Registries.ENCHANTMENT, MagicBoom.id("potency"));
    public static final ResourceKey<Enchantment> SWIFTNESS = ResourceKey.create(Registries.ENCHANTMENT, MagicBoom.id("swiftness"));
    public static final double POTENCY_PER_LEVEL = 0.10;
    public static final double SWIFTNESS_PER_LEVEL = 0.08;

    private CastEnchants() {
    }

    public static double power(ServerPlayer player, ItemStack stack) {
        return 1.0 + POTENCY_PER_LEVEL * level(player, stack, POTENCY);
    }

    public static double cooldown(ServerPlayer player, ItemStack stack) {
        return Math.max(0.2, 1.0 - SWIFTNESS_PER_LEVEL * level(player, stack, SWIFTNESS));
    }

    private static int level(ServerPlayer player, ItemStack stack, ResourceKey<Enchantment> key) {
        if (stack.isEmpty()) {
            return 0;
        }
        return player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key)
                .map(holder -> EnchantmentHelper.getItemEnchantmentLevel((Holder<Enchantment>) holder, stack)).orElse(0);
    }
}
