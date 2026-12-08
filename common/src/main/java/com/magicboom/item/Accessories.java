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

        net.minecraft.nbt.ListTag magicboom$pocket();

        void magicboom$pocket(net.minecraft.nbt.ListTag items);
    }

    private Accessories() {
    }

    public static SimpleContainer of(Player player) {
        return ((Holder) player).magicboom$accessories();
    }

    public static boolean worn(Player player, Item item) {
        return of(player).hasAnyMatching(stack -> stack.is(item));
    }

    private static final String SLOT = "Slot";
    private static final String POCKET = "magicboom:pocket";

    public static void save(Player player, CompoundTag tag) {
        net.minecraft.nbt.ListTag items = new net.minecraft.nbt.ListTag();
        for (int slot = 0; slot < SIZE; slot++) {
            ItemStack stack = of(player).getItem(slot);
            if (!stack.isEmpty()) {
                CompoundTag entry = (CompoundTag) stack.save(player.registryAccess(), new CompoundTag());
                entry.putByte(SLOT, (byte) slot);
                items.add(entry);
            }
        }
        tag.put(KEY, items);
        // The Sinus pocket's items live here too (spell/effect/PocketEffect).
        tag.put(POCKET, ((Holder) player).magicboom$pocket().copy());
    }

    public static void load(Player player, CompoundTag tag) {
        SimpleContainer slots = of(player);
        slots.clearContent();
        net.minecraft.nbt.ListTag items = tag.getList(KEY, net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = items.getCompound(i);
            // Saves from before the slot was written fill from the front.
            int slot = entry.contains(SLOT) ? entry.getByte(SLOT) & 0xFF : i;
            if (slot < SIZE) {
                slots.setItem(slot, ItemStack.parseOptional(player.registryAccess(), entry));
            }
        }
        ((Holder) player).magicboom$pocket(tag.getList(POCKET, net.minecraft.nbt.Tag.TAG_COMPOUND).copy());
    }

    // What each client was last told, so only changes are sent.
    private static final java.util.Map<net.minecraft.server.level.ServerPlayer, java.util.List<ItemStack>> SENT =
            new java.util.WeakHashMap<>();

    public static void init() {
        dev.architectury.event.events.common.TickEvent.PLAYER_POST.register(player -> {
            if (player instanceof net.minecraft.server.level.ServerPlayer server && server.tickCount % 10 == 0) {
                java.util.List<ItemStack> now = java.util.stream.IntStream.range(0, SIZE)
                        .mapToObj(slot -> of(server).getItem(slot).copy()).toList();
                java.util.List<ItemStack> before = SENT.get(server);
                if (before == null || !ItemStack.listMatches(before, now)) {
                    SENT.put(server, now);
                    com.magicboom.network.MagicBoomNetwork.sendToPlayer(server,
                            new com.magicboom.network.AccessoriesSyncPayload(now));
                }
            }
        });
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

    /** The pocket is not part of the inventory: it follows the player through any death. */
    public static void copyPocket(Player from, Player to) {
        ((Holder) to).magicboom$pocket(((Holder) from).magicboom$pocket().copy());
    }

    public static void copy(Player from, Player to) {
        for (int slot = 0; slot < SIZE; slot++) {
            of(to).setItem(slot, of(from).getItem(slot).copy());
        }
    }
}
