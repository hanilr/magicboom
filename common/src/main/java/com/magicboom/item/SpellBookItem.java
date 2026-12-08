package com.magicboom.item;

import com.magicboom.book.BookEntry;
import com.magicboom.book.SpellBook;
import com.magicboom.book.SpellBookRegistry;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellCaster;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.wand.WandItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * A spell book ({@code docs/design.md} section 3). The item only knows which book it is; what is
 * written in it comes from the book JSON, and the spell it casts is stored on the stack.
 */
public class SpellBookItem extends Item {
    /**
     * Opens the selection screen for the book in a hand. The client sets this at start-up; common
     * code cannot name client classes, and on a dedicated server it stays a no-op.
     */
    public static BiConsumer<InteractionHand, ItemStack> screenOpener = (hand, stack) -> {
    };

    private final ResourceLocation bookId;

    public SpellBookItem(Properties properties, ResourceLocation bookId) {
        super(properties);
        this.bookId = bookId;
    }

    public ResourceLocation bookId() {
        return bookId;
    }

    public Optional<SpellBook> book() {
        return SpellBookRegistry.INSTANCE.get(bookId);
    }

    /**
     * Right-click casts the selected spell on the server. Sneak + right-click opens the selection
     * screen on the client instead and never casts. A book in the offhand while the main hand holds
     * a wand is passive: it only lends the wand its bonus ({@code docs/design.md} section 3).
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isPassive(player, hand)) {
            return InteractionResultHolder.pass(stack);
        }
        if (player.isShiftKeyDown()) {
            if (level.isClientSide()) {
                screenOpener.accept(hand, stack);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (player instanceof ServerPlayer serverPlayer) {
            SpellCaster.castBook(serverPlayer, hand);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * Whether the book in this hand is only lending its bonus to a wand in the main hand.
     */
    public static boolean isPassive(Player player, InteractionHand hand) {
        return hand == InteractionHand.OFF_HAND && player.getMainHandItem().getItem() instanceof WandItem;
    }

    /**
     * The entry the book casts: the selected spell while it is still visible in the book, otherwise
     * the first visible entry. Empty only when the book shows no spell at all.
     */
    public static Optional<BookEntry> selectedEntry(ItemStack stack, SpellBook book, SpellRegistry registry) {
        List<BookEntry> visible = book.visibleEntries(registry);
        ResourceLocation selected = stack.get(ModDataComponents.SELECTED_SPELL.get());
        if (selected != null) {
            Optional<BookEntry> entry = visible.stream().filter(candidate -> candidate.spell().equals(selected)).findFirst();
            if (entry.isPresent()) {
                return entry;
            }
        }
        return visible.stream().findFirst();
    }

    /**
     * Selects a spell in the book the player holds in the given hand. Refused, with nothing
     * changed, when that hand no longer holds a spell book or the spell is not visible in it; the
     * client only sends its intent.
     */
    public static boolean select(ServerPlayer player, InteractionHand hand, ResourceLocation spell) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof SpellBookItem item)) {
            return false;
        }
        Optional<SpellBook> book = item.book();
        boolean visible = book.isPresent() && book.get().visibleEntries(SpellRegistry.INSTANCE).stream()
                .anyMatch(entry -> entry.spell().equals(spell));
        if (!visible) {
            return false;
        }
        stack.set(ModDataComponents.SELECTED_SPELL.get(), spell);
        showSelectedCooldown(player, stack);
        return true;
    }

    /** The settings saved on the stack for a spell, held inside the limits of that entry. */
    public static com.magicboom.book.Tuning tuning(ItemStack stack, SpellBook book, BookEntry entry, com.magicboom.spell.Spell spell) {
        if (book.tier() < com.magicboom.book.Tuning.MIN_TIER) {
            return com.magicboom.book.Tuning.FULL;
        }
        return stack.getOrDefault(ModDataComponents.BOOK_TUNING.get(), java.util.Map.<ResourceLocation, com.magicboom.book.Tuning>of())
                .getOrDefault(entry.spell(), com.magicboom.book.Tuning.FULL)
                .limit(com.magicboom.book.Tuning.knobs(spell), book.power(entry.castLevel()));
    }

    /** Saves the player's settings; refused for a low tier book or a spell the book does not show. */
    public static boolean tune(ServerPlayer player, InteractionHand hand, ResourceLocation spell, com.magicboom.book.Tuning wanted) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof SpellBookItem item)) {
            return false;
        }
        Optional<SpellBook> book = item.book().filter(found -> found.tier() >= com.magicboom.book.Tuning.MIN_TIER);
        Optional<BookEntry> entry = book.flatMap(found -> found.visibleEntries(SpellRegistry.INSTANCE).stream()
                .filter(candidate -> candidate.spell().equals(spell)).findFirst());
        if (entry.isEmpty()) {
            return false;
        }
        java.util.Map<ResourceLocation, com.magicboom.book.Tuning> saved = new java.util.HashMap<>(
                stack.getOrDefault(ModDataComponents.BOOK_TUNING.get(), java.util.Map.<ResourceLocation, com.magicboom.book.Tuning>of()));
        saved.put(spell, wanted.limit(com.magicboom.book.Tuning.knobs(SpellRegistry.INSTANCE.get(spell).orElseThrow()),
                book.get().power(entry.get().castLevel())));
        stack.set(ModDataComponents.BOOK_TUNING.get(), saved);
        return true;
    }

    /**
     * Makes the vanilla cooldown overlay on the book show the selected spell's cooldown
     * ({@code docs/systems.md} section 3). Vanilla also refuses to use an item while it is on
     * cooldown, so the overlay is cleared as soon as a ready spell is selected; otherwise one spell's
     * cooldown would lock every spell in the book.
     */
    public static void showSelectedCooldown(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof SpellBookItem item)) {
            return;
        }
        long now = player.server.overworld().getGameTime();
        long remaining = item.book()
                .flatMap(book -> selectedEntry(stack, book, SpellRegistry.INSTANCE))
                .map(entry -> PlayerDataStore.get(player.serverLevel(), player.getUUID()).cooldownEnd(SpellRegistry.INSTANCE.get(entry.spell()).map(Spell::baseId).orElse(entry.spell())) - now)
                .orElse(0L);
        if (remaining > 0) {
            player.getCooldowns().addCooldown(item, (int) Math.min(Integer.MAX_VALUE, remaining));
        } else {
            player.getCooldowns().removeCooldown(item);
        }
    }

    // Enchantable like a tool (owner decision, 2026-12-06): the table offers Potency and Swiftness.
    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public boolean isEnchantable(net.minecraft.world.item.ItemStack stack) {
        return stack.getCount() == 1;
    }
}
