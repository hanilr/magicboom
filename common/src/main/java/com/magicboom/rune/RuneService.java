package com.magicboom.rune;

import com.magicboom.block.ModBlocks;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.item.ModItems;
import com.magicboom.network.MagicBoomNetwork;
import com.magicboom.network.RuneTablePayload;
import com.magicboom.spell.SpellRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;

/** What the rune table does on the server. */
public final class RuneService {
    private static final double REACH = 8.0;

    private RuneService() {
    }

    /** Sends the player their learned spells and the runes in them, which opens the table screen. */
    public static void open(ServerPlayer player, BlockPos table) {
        List<RuneTablePayload.Entry> entries = PlayerDataStore.get(player.serverLevel(), player.getUUID()).learnedSpells().stream()
                .flatMap(id -> SpellRegistry.INSTANCE.get(id).stream())
                .filter(spell -> spell.baseId().equals(spell.id()))
                .sorted(Comparator.comparing(spell -> spell.id().getPath()))
                .map(spell -> {
                    Rune rune = RuneStore.get(player, spell.id());
                    return new RuneTablePayload.Entry(spell.id(), spell.displayName().orElse(spell.id().getPath()),
                            rune == null ? -1 : rune.ordinal());
                })
                .toList();
        MagicBoomNetwork.sendToPlayer(player, new RuneTablePayload(table, entries));
    }

    /**
     * Sets a rune from the player's inventory into a learned spell. The rune that was there comes
     * back. Everything the client sent is checked again here.
     */
    public static boolean apply(ServerPlayer player, BlockPos table, ResourceLocation spell, int index) {
        if (index < 0 || index >= Rune.values().length
                || !player.serverLevel().getBlockState(table).is(ModBlocks.RUNE_TABLE.get())
                || player.distanceToSqr(table.getCenter()) > REACH * REACH
                || !PlayerDataStore.get(player.serverLevel(), player.getUUID()).learnedSpells().contains(spell)) {
            return false;
        }
        Rune rune = Rune.values()[index];
        Rune old = RuneStore.get(player, spell);
        Item item = ModItems.RUNES.get(index).get();
        int slot = player.getInventory().findSlotMatchingItem(new ItemStack(item));
        if (old == rune || slot < 0) {
            return false;
        }
        player.getInventory().removeItem(slot, 1);
        if (old != null) {
            player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.RUNES.get(old.ordinal()).get()));
        }
        RuneStore.set(player, spell, rune);
        open(player, table);
        return true;
    }
}
