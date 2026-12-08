package com.magicboom.spell.effect;

import com.magicboom.data.PlayerDataStore;
import com.magicboom.item.Accessories;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * {@code magicboom:pocket} ({@code pocket}, Sinus): opens the caster's own nine-slot storage for
 * {@code duration_ticks} ({@code docs/balance.md} section 6). The items live in the player's data
 * and persist like an ender chest; every change in the screen is written straight back, so closing
 * early, dying, logging out, or the window running out never drops, deletes, or duplicates items.
 * When the time is up the screen is closed; the items stay for the next cast.
 */
public final class PocketEffect implements SpellEffect {
    public static final int SIZE = 9;
    private static final String SLOT = "Slot";

    // Open pockets: player id to the menu and the server tick at which it closes. Server thread only.
    private static final Map<UUID, Window> OPEN = new HashMap<>();

    private record Window(AbstractContainerMenu menu, int closesAt) {
    }

    public static void init() {
        TickEvent.SERVER_POST.register(PocketEffect::closeExpired);
        LifecycleEvent.SERVER_STOPPED.register(server -> OPEN.clear());
    }

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        SimpleContainer pocket = load(caster, level);
        pocket.addListener(changed -> save(caster, level, (SimpleContainer) changed));
        caster.openMenu(new SimpleMenuProvider(
                (id, inventory, player) -> new ChestMenu(MenuType.GENERIC_9x1, id, inventory, pocket, 1),
                Component.translatable("container.magicboom.pocket")));
        if (caster.containerMenu == caster.inventoryMenu) {
            return false;
        }
        OPEN.put(caster.getUUID(), new Window(caster.containerMenu, caster.server.getTickCount() + context.spell().durationTicks()));
        return true;
    }

    /**
     * The player's pocket as a container, read from their saved data.
     */
    public static SimpleContainer load(ServerPlayer player, ServerLevel level) {
        SimpleContainer pocket = new SimpleContainer(SIZE);
        HolderLookup.Provider registries = level.registryAccess();
        moveOldPocket(player, level);
        ListTag saved = ((Accessories.Holder) player).magicboom$pocket();
        for (int i = 0; i < saved.size(); i++) {
            CompoundTag entry = saved.getCompound(i);
            int slot = entry.getByte(SLOT) & 0xFF;
            if (slot < SIZE) {
                pocket.setItem(slot, ItemStack.parseOptional(registries, entry));
            }
        }
        return pocket;
    }

    private static void save(ServerPlayer player, ServerLevel level, SimpleContainer pocket) {
        HolderLookup.Provider registries = level.registryAccess();
        ListTag items = new ListTag();
        for (int slot = 0; slot < SIZE; slot++) {
            ItemStack stack = pocket.getItem(slot);
            if (!stack.isEmpty()) {
                CompoundTag entry = (CompoundTag) stack.save(registries, new CompoundTag());
                entry.putByte(SLOT, (byte) slot);
                items.add(entry);
            }
        }
        ((Accessories.Holder) player).magicboom$pocket(items);
    }

    /** Pockets from older worlds sat in the world's player data; they move into the player once. */
    private static void moveOldPocket(ServerPlayer player, ServerLevel level) {
        ListTag old = PlayerDataStore.get(level, player.getUUID()).pocket();
        if (!old.isEmpty() && ((Accessories.Holder) player).magicboom$pocket().isEmpty()) {
            ((Accessories.Holder) player).magicboom$pocket(old);
            PlayerDataStore.setPocket(level, player.getUUID(), new ListTag());
        }
    }

    private static void closeExpired(MinecraftServer server) {
        if (OPEN.isEmpty()) {
            return;
        }
        int now = server.getTickCount();
        OPEN.entrySet().removeIf(entry -> {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Window window = entry.getValue();
            if (player == null || player.containerMenu != window.menu()) {
                return true;
            }
            if (now >= window.closesAt()) {
                player.closeContainer();
                return true;
            }
            return false;
        });
    }
}
