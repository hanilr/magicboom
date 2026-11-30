package com.magicboom.wand;

import com.magicboom.item.ModDataComponents;
import com.magicboom.item.ModItems;
import com.magicboom.network.WandDataSyncPayload;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.Optional;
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
                WandPart.key(WandPart.Kind.SIZE, size.getSerializedName()),
                WandPart.key(WandPart.Kind.TEXTURE, texture.getSerializedName()),
                WandPart.key(WandPart.Kind.COLOR, color.getSerializedName()));
        for (int slot = 0; slot < keys.size(); slot++) {
            MutableComponent name = partLookup.apply(keys.get(slot))
                    .map(WandItem::spellName)
                    .orElse(Component.literal("?"));
            lines.add(slot == selected
                    ? Component.translatable("tooltip.magicboom.wand.active", name).withStyle(ChatFormatting.GOLD)
                    : Component.translatable("tooltip.magicboom.wand.spell", name).withStyle(ChatFormatting.GRAY));
        }
        savedState(stack).ifPresent(state -> lines.add(Component.translatable("tooltip.magicboom.wand.durability",
                state.durability(), state.maxDurability()).withStyle(state.broken() ? ChatFormatting.RED : ChatFormatting.DARK_GRAY)));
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
}
