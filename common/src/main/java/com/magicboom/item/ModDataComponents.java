package com.magicboom.item;

import com.magicboom.MagicBoom;
import com.magicboom.wand.WandState;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;

/**
 * Item data components added by Magic Boom.
 */
public final class ModDataComponents {
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(MagicBoom.MOD_ID, Registries.DATA_COMPONENT_TYPE);

    /**
     * The spell a spell book casts on right-click. Saved with the item and sent to the client, so
     * the selection screen can mark it.
     */
    public static final RegistrySupplier<DataComponentType<ResourceLocation>> SELECTED_SPELL = COMPONENTS.register(
            "selected_spell",
            () -> DataComponentType.<ResourceLocation>builder()
                    .persistent(ResourceLocation.CODEC)
                    .networkSynchronized(ResourceLocation.STREAM_CODEC)
                    .build());

    /**
     * A wand's durability, failed-cast count, and active spell. Saved with the item and sent to
     * the client for the durability bar, the tooltip, and the radial menu.
     */
    public static final RegistrySupplier<DataComponentType<WandState>> WAND = COMPONENTS.register(
            "wand",
            () -> DataComponentType.<WandState>builder()
                    .persistent(WandState.CODEC)
                    .networkSynchronized(WandState.STREAM_CODEC)
                    .build());

    /**
     * The enchantment Capio lent the item and when it is taken back
     * ({@code spell/effect/EnchantEffect}).
     */
    public static final RegistrySupplier<DataComponentType<TemporaryEnchantment>> TEMPORARY_ENCHANTMENT = COMPONENTS.register(
            "temporary_enchantment",
            () -> DataComponentType.<TemporaryEnchantment>builder()
                    .persistent(TemporaryEnchantment.CODEC)
                    .networkSynchronized(TemporaryEnchantment.STREAM_CODEC)
                    .build());

    /** The school crystal set into the item ({@code item/Crystal}). */
    public static final RegistrySupplier<DataComponentType<Crystal>> CRYSTAL = COMPONENTS.register(
            "crystal",
            () -> DataComponentType.<Crystal>builder()
                    .persistent(Crystal.CODEC)
                    .networkSynchronized(Crystal.STREAM_CODEC)
                    .build());

    /** The caster's settings per spell in a high tier book ({@code book/Tuning}). */
    public static final RegistrySupplier<DataComponentType<java.util.Map<ResourceLocation, com.magicboom.book.Tuning>>> BOOK_TUNING = COMPONENTS.register(
            "book_tuning",
            () -> DataComponentType.<java.util.Map<ResourceLocation, com.magicboom.book.Tuning>>builder()
                    .persistent(com.mojang.serialization.Codec.unboundedMap(ResourceLocation.CODEC, com.magicboom.book.Tuning.CODEC))
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.map(java.util.HashMap::new,
                            ResourceLocation.STREAM_CODEC, com.magicboom.book.Tuning.STREAM_CODEC))
                    .build());

    /** Whether a forbidden armor piece's ability is switched on ({@code item/ForbiddenArmor}). */
    public static final RegistrySupplier<DataComponentType<Boolean>> ABILITY_ON = COMPONENTS.register("ability_on",
            () -> DataComponentType.<Boolean>builder().persistent(com.mojang.serialization.Codec.BOOL)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL).build());

    /** Set on the forbidden robe while its wearer flies, so every client sees the wings. */
    public static final RegistrySupplier<DataComponentType<Boolean>> WINGS_OPEN = COMPONENTS.register("wings_open",
            () -> DataComponentType.<Boolean>builder().persistent(com.mojang.serialization.Codec.BOOL)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL).build());

    /** Set on a switched-on forbidden piece that ran out of mana: it wakes again once the mana is full. */
    public static final RegistrySupplier<DataComponentType<Boolean>> ABILITY_RESTING = COMPONENTS.register("ability_resting",
            () -> DataComponentType.<Boolean>builder().persistent(com.mojang.serialization.Codec.BOOL)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.BOOL).build());

    /** The setting a wearer chose on a forbidden piece, in that setting's unit ({@code ForbiddenArmor.Knob}). */
    public static final RegistrySupplier<DataComponentType<Integer>> ABILITY_POWER = COMPONENTS.register("ability_strength",
            () -> DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    /** The robe's climbing speed, in percent. */
    public static final RegistrySupplier<DataComponentType<Integer>> ABILITY_CLIMB = COMPONENTS.register("ability_climb",
            () -> DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());

    private ModDataComponents() {
    }

    public static void init() {
        COMPONENTS.register();
    }
}
