package com.magicboom.item;

import com.magicboom.MagicBoom;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The mod's own four accessory slots. They live in the player's save file, next to the inventory, so
 * an item moved between the two cannot be lost or doubled by a crash.
 */
public final class Accessories {
    public static final int SIZE = 4;
    /** What the slots take: talismans and school artifacts. */
    public static final TagKey<Item> TAG = TagKey.create(Registries.ITEM, MagicBoom.id("accessories"));
    private static final String KEY = "magicboom:accessories";

    /** Implemented by the player through a mixin. */
    public interface Holder {
        SimpleContainer magicboom$accessories();
    }

    private Accessories() {
    }

    public static SimpleContainer of(Player player) {
        return ((Holder) player).magicboom$accessories();
    }

    public static boolean worn(Player player, Item item) {
        return of(player).hasAnyMatching(stack -> stack.is(item));
    }

    public static void save(Player player, CompoundTag tag) {
        tag.put(KEY, of(player).createTag(player.registryAccess()));
    }

    public static void load(Player player, CompoundTag tag) {
        // fromTag clears first, and fills from the front: which of the four slots an item sits in is not kept.
        of(player).fromTag(tag.getList(KEY, net.minecraft.nbt.Tag.TAG_COMPOUND), player.registryAccess());
    }

    /** On death: everything falls like the inventory does. */
    public static void drop(Player player) {
        SimpleContainer slots = of(player);
        for (int slot = 0; slot < SIZE; slot++) {
            ItemStack stack = slots.removeItemNoUpdate(slot);
            if (!stack.isEmpty() && !net.minecraft.world.item.enchantment.EnchantmentHelper
                    .has(stack, net.minecraft.world.item.enchantment.EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                player.drop(stack, true, false);
            }
        }
    }

    public static void copy(Player from, Player to) {
        for (int slot = 0; slot < SIZE; slot++) {
            of(to).setItem(slot, of(from).getItem(slot).copy());
        }
    }
}
