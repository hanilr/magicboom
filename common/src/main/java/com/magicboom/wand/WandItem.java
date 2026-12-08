package com.magicboom.wand;

import com.magicboom.config.ServerConfig;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.item.ModDataComponents;
import com.magicboom.item.ModItems;
import com.magicboom.network.WandDataSyncPayload;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellCaster;
import com.magicboom.spell.SpellRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * One of the 112 wands ({@code docs/design.md} section 4). The item only knows its size, texture,
 * and color; what they mean comes from {@link WandParts}, and the stack's durability, failed casts,
 * and active spell live in the {@code magicboom:wand} component ({@link WandState}).
 */
public class WandItem extends Item {
    /**
     * Finds a part's spell on the client for the tooltip, by key like {@code size_mini}. The
     * client installs its synced copy at start-up; common code cannot name client classes, and on a
     * dedicated server it stays empty.
     */
    public static Function<String, Optional<WandDataSyncPayload.Part>> partLookup = key -> Optional.empty();

    /**
     * Opens the radial menu for the wand in a hand. The client sets this at start-up; on a
     * dedicated server it stays a no-op.
     */
    public static BiConsumer<InteractionHand, ItemStack> screenOpener = (hand, stack) -> {
    };

    // Width of the vanilla item bar in pixels.
    private static final int BAR_WIDTH = 13;

    private final WandSize size;
    private final WandTexture texture;
    private final WandColor color;

    public WandItem(Properties properties, WandSize size, WandTexture texture, WandColor color) {
        super(properties);
        this.size = size;
        this.texture = texture;
        this.color = color;
    }

    public WandSize size() {
        return size;
    }

    public WandTexture texture() {
        return texture;
    }

    public WandColor color() {
        return color;
    }

    /**
     * The name of this wand's part of a kind, such as {@code mini}: the key of its spell in
     * {@link WandParts}. {@link ForbiddenWandItem} has parts of its own.
     */
    public String partName(WandPart.Kind kind) {
        return switch (kind) {
            case SIZE -> size.getSerializedName();
            case TEXTURE -> texture.getSerializedName();
            case COLOR -> color.getSerializedName();
        };
    }

    /**
     * The registered wand with the given attributes.
     */
    public static Optional<WandItem> of(WandSize size, WandTexture texture, WandColor color) {
        return ModItems.WANDS.stream()
                .map(RegistrySupplier::get)
                .map(WandItem.class::cast)
                .filter(wand -> wand.size == size && wand.texture == texture && wand.color == color)
                .findFirst();
    }

    /**
     * The registry path of a wand, {@code wand_<size>_<texture>_<color>} ({@code docs/registry.md}).
     */
    public static String path(WandSize size, WandTexture texture, WandColor color) {
        return "wand_" + size.getSerializedName() + "_" + texture.getSerializedName() + "_" + color.getSerializedName();
    }

    /**
     * The stack's saved state, if it has one; a wand from the creative menu or a command starts
     * without one and counts as undamaged.
     */
    public static Optional<WandState> savedState(ItemStack stack) {
        return Optional.ofNullable(stack.get(ModDataComponents.WAND.get()));
    }

    /**
     * The stack's state, or a full wand with the configured durability when it has none yet.
     */
    public static WandState state(ItemStack stack, ServerConfig config) {
        return savedState(stack).orElseGet(() -> WandState.full(config.wandDurability()));
    }

    /**
     * Right-click casts the active spell on the server. Sneak + right-click never casts; it opens
     * the spell menu on the client.
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (level.isClientSide()) {
                screenOpener.accept(hand, stack);
            }
        } else if (player instanceof ServerPlayer serverPlayer) {
            SpellCaster.castWand(serverPlayer, hand);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * Makes a slot the active spell of the wand in the given hand. Refused, with nothing changed,
     * when that hand holds no wand or the slot does not exist; the client only sends its intent.
     */
    public static boolean select(ServerPlayer player, InteractionHand hand, int slot) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof WandItem) || slot < 0 || slot >= WandState.SLOTS) {
            return false;
        }
        stack.set(ModDataComponents.WAND.get(), state(stack, ServerConfigLoader.get()).withSelected(slot));
        showSelectedCooldown(player, stack);
        return true;
    }

    /**
     * Makes the vanilla cooldown overlay on the wand show the active spell's cooldown
     * ({@code docs/systems.md} section 3), and clears it when the active spell is ready, since
     * vanilla refuses to use an item on cooldown.
     */
    public static void showSelectedCooldown(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof WandItem wand)) {
            return;
        }
        int slot = state(stack, ServerConfigLoader.get()).selected();
        Optional<ResourceLocation> spell = WandParts.INSTANCE.spells(wand).get(slot)
                .map(id -> SpellRegistry.INSTANCE.get(id).map(Spell::baseId).orElse(id));
        long now = player.server.overworld().getGameTime();
        long remaining = spell
                .map(id -> PlayerDataStore.get(player.serverLevel(), player.getUUID()).cooldownEnd(id) - now)
                .orElse(0L);
        if (remaining > 0) {
            player.getCooldowns().addCooldown(wand, (int) Math.min(Integer.MAX_VALUE, remaining));
        } else {
            player.getCooldowns().removeCooldown(wand);
        }
    }

    /**
     * The name is built from the three attribute names, so 112 wands need only 15 lang entries.
     */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.magicboom.wand",
                Component.translatable("wand.magicboom.size." + size.getSerializedName()),
                Component.translatable("wand.magicboom.texture." + texture.getSerializedName()),
                Component.translatable("wand.magicboom.color." + color.getSerializedName()));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return savedState(stack).filter(state -> state.durability() < state.maxDurability()).isPresent();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return savedState(stack)
                .filter(state -> state.maxDurability() > 0)
                .map(state -> Math.round((float) BAR_WIDTH * state.durability() / state.maxDurability()))
                .orElse(BAR_WIDTH);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float share = savedState(stack)
                .filter(state -> state.maxDurability() > 0)
                .map(state -> (float) state.durability() / state.maxDurability())
                .orElse(1.0F);
        // The vanilla green-to-red durability colors.
        return Mth.hsvToRgb(share / 3.0F, 1.0F, 1.0F);
    }

    /**
     * Lists the three spells, marking the active one, and the durability.
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        int selected = savedState(stack).map(WandState::selected).orElse(0);
        List<String> keys = List.of(
                WandPart.key(WandPart.Kind.SIZE, partName(WandPart.Kind.SIZE)),
                WandPart.key(WandPart.Kind.TEXTURE, partName(WandPart.Kind.TEXTURE)),
                WandPart.key(WandPart.Kind.COLOR, partName(WandPart.Kind.COLOR)));
        for (int slot = 0; slot < keys.size(); slot++) {
            MutableComponent name = partLookup.apply(keys.get(slot))
                    .map(WandItem::spellName)
                    .orElse(Component.literal("?"));
            lines.add(slot == selected
                    ? Component.translatable("tooltip.magicboom.wand.active", name).withStyle(ChatFormatting.GOLD)
                    : Component.translatable("tooltip.magicboom.wand.spell", name).withStyle(ChatFormatting.GRAY));
        }
        WandState state = state(stack, ServerConfigLoader.get());
        lines.add(Component.translatable("tooltip.magicboom.wand.durability", state.durability(), state.maxDurability())
                .withStyle(state.broken() ? ChatFormatting.RED : ChatFormatting.DARK_GRAY));
    }

    /**
     * A spell's display name: its incantation, or for a wand-only variant its lang name.
     */
    public static MutableComponent spellName(WandDataSyncPayload.Part part) {
        if (!part.incantation().isEmpty()) {
            return Component.literal(part.incantation());
        }
        return Component.translatable("spell." + part.spell().getNamespace() + "." + part.spell().getPath());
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
