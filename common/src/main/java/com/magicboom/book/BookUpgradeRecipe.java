package com.magicboom.book;

import com.magicboom.MagicBoom;
import com.magicboom.item.SpellBookItem;
import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * A shapeless recipe whose result keeps the old book's selected spell and enchantments.
 */
public final class BookUpgradeRecipe extends ShapelessRecipe {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(MagicBoom.MOD_ID, Registries.RECIPE_SERIALIZER);

    private static final RegistrySupplier<RecipeSerializer<ShapelessRecipe>> SERIALIZER =
            SERIALIZERS.register("book_upgrade", Serializer::new);

    private BookUpgradeRecipe(ShapelessRecipe base) {
        super(base.getGroup(), base.category(), base.getResultItem(null), base.getIngredients());
    }

    public static void init() {
        SERIALIZERS.register();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack result = super.assemble(input, registries);
        for (ItemStack stack : input.items()) {
            if (stack.getItem() instanceof SpellBookItem) {
                result.applyComponents(stack.getComponentsPatch());
            }
        }
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    private static final class Serializer implements RecipeSerializer<ShapelessRecipe> {
        @Override
        public MapCodec<ShapelessRecipe> codec() {
            return RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(BookUpgradeRecipe::new, recipe -> recipe);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ShapelessRecipe> streamCodec() {
            return RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(BookUpgradeRecipe::new, recipe -> recipe);
        }
    }
}
