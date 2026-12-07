package com.magicboom.item;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import com.magicboom.wand.WandItem;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * One crystal and one wand, spell book or armor piece on the crafting grid: the item keeps
 * everything it had and gains the crystal. The same school again raises the level; another school
 * replaces it.
 */
public final class CrystalRecipe extends CustomRecipe {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(MagicBoom.MOD_ID, Registries.RECIPE_SERIALIZER);

    private static final RegistrySupplier<RecipeSerializer<CrystalRecipe>> SERIALIZER =
            SERIALIZERS.register("crystal", () -> new SimpleCraftingRecipeSerializer<>(CrystalRecipe::new));

    public CrystalRecipe(CraftingBookCategory category) {
        super(category);
    }

    public static void init() {
        SERIALIZERS.register();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !result(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return result(input);
    }

    private static ItemStack result(CraftingInput input) {
        ItemStack gear = ItemStack.EMPTY;
        SpellSchool school = null;
        int found = 0;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            found++;
            Optional<SpellSchool> crystal = ModItems.crystalSchool(stack.getItem());
            if (crystal.isPresent()) {
                school = crystal.get();
            } else if (stack.getItem() instanceof WandItem || stack.getItem() instanceof SpellBookItem
                    || stack.getItem() instanceof ArmorItem) {
                gear = stack;
            }
        }
        if (found != 2 || school == null || gear.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Crystal old = gear.get(ModDataComponents.CRYSTAL.get());
        int level = old != null && old.school() == school ? old.level() + 1 : 1;
        if (level > Crystal.MAX_LEVEL) {
            return ItemStack.EMPTY;
        }
        ItemStack result = gear.copyWithCount(1);
        result.set(ModDataComponents.CRYSTAL.get(), new Crystal(school, level));
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }
}
