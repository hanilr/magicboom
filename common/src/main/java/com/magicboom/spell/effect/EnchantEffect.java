package com.magicboom.spell.effect;

import com.magicboom.item.ModDataComponents;
import com.magicboom.item.TemporaryEnchantment;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.List;
import java.util.Optional;

/**
 * {@code magicboom:enchant} ({@code enchant}, Capio): lends the item in the caster's main hand one
 * random level 1 enchantment for {@code duration_ticks} ({@code docs/balance.md} section 6). The
 * enchantment comes from {@code #minecraft:in_enchanting_table}, fits the item, and does not clash
 * with what the item already has. An empty hand, an item that already holds a lent enchantment, or
 * one that nothing fits is a miss that costs nothing.
 *
 * <p>The lent enchantment is marked with the {@code magicboom:temporary_enchantment} component and
 * taken back when its time is up (checked on the holder's tick), when the item is dropped, and
 * when the player joins. Anvils, grindstones, and enchanting tables refuse a marked item
 * ({@code mixin/AnvilMenuMixin}, {@code GrindstoneMenuMixin}, {@code EnchantmentMenuMixin}).
 */
public final class EnchantEffect implements SpellEffect {
    // How often a player's inventory is checked for lent enchantments whose time is up, in ticks.
    private static final int CHECK_INTERVAL = 20;

    public static void init() {
        TickEvent.PLAYER_POST.register(EnchantEffect::checkInventory);
        PlayerEvent.DROP_ITEM.register(EnchantEffect::onDrop);
        // A death drop is not a toss on every loader.
        dev.architectury.event.events.common.EntityEvent.LIVING_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) {
                stripAll(player, Long.MAX_VALUE);
            }
            return dev.architectury.event.EventResult.pass();
        });
        PlayerEvent.PLAYER_JOIN.register(player -> stripAll(player, Long.MAX_VALUE));
    }

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ItemStack held = caster.getMainHandItem();
        if (held.isEmpty() || held.has(ModDataComponents.TEMPORARY_ENCHANTMENT.get())) {
            return false;
        }
        Optional<HolderSet.Named<Enchantment>> pool = context.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getTag(EnchantmentTags.IN_ENCHANTING_TABLE);
        if (pool.isEmpty()) {
            return false;
        }
        var present = EnchantmentHelper.getEnchantmentsForCrafting(held).keySet();
        List<Holder<Enchantment>> fitting = pool.get().stream()
                .filter(enchantment -> enchantment.value().canEnchant(held))
                .filter(enchantment -> !present.contains(enchantment))
                .filter(enchantment -> EnchantmentHelper.isEnchantmentCompatible(present, enchantment))
                .toList();
        if (fitting.isEmpty()) {
            return false;
        }
        Holder<Enchantment> chosen = fitting.get(caster.getRandom().nextInt(fitting.size()));
        held.enchant(chosen, 1);
        long now = context.level().getServer().overworld().getGameTime();
        held.set(ModDataComponents.TEMPORARY_ENCHANTMENT.get(), new TemporaryEnchantment(chosen, now + context.spell().durationTicks()));
        return true;
    }

    /**
     * Takes the lent enchantment back from the stack. Returns whether it held one.
     */
    public static boolean strip(ItemStack stack) {
        TemporaryEnchantment lent = stack.get(ModDataComponents.TEMPORARY_ENCHANTMENT.get());
        if (lent == null) {
            return false;
        }
        EnchantmentHelper.updateEnchantments(stack, enchantments ->
                enchantments.removeIf(enchantment -> enchantment.unwrapKey().equals(lent.enchantment().unwrapKey())));
        stack.remove(ModDataComponents.TEMPORARY_ENCHANTMENT.get());
        return true;
    }

    /**
     * Whether the stack carries a lent enchantment, for the menus that must refuse it.
     */
    public static boolean isLent(ItemStack stack) {
        return stack.has(ModDataComponents.TEMPORARY_ENCHANTMENT.get());
    }

    private static void checkInventory(Player player) {
        if (player.level().isClientSide() || player.tickCount % CHECK_INTERVAL != 0) {
            return;
        }
        stripAll(player, player.level().getServer().overworld().getGameTime());
    }

    /**
     * Strips every lent enchantment whose time is up by the given game time, in the player's
     * inventory and on their cursor.
     */
    public static void stripAll(Player player, long now) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            stripIfExpired(inventory.getItem(slot), now);
        }
        stripIfExpired(player.containerMenu.getCarried(), now);
    }

    private static void stripIfExpired(ItemStack stack, long now) {
        TemporaryEnchantment lent = stack.get(ModDataComponents.TEMPORARY_ENCHANTMENT.get());
        if (lent != null && lent.expiresAt() <= now) {
            strip(stack);
        }
    }

    private static EventResult onDrop(Player player, ItemEntity item) {
        ItemStack stack = item.getItem();
        if (strip(stack)) {
            item.setItem(stack);
        }
        return EventResult.pass();
    }
}
