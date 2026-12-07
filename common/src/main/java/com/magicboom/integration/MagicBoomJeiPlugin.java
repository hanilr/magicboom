package com.magicboom.integration;

import com.magicboom.MagicBoom;
import com.magicboom.item.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Shows the wand tables in JEI. Only loaded when JEI is installed and looks for it: JEI itself
 * already shows every crafting-table recipe, the book upgrades and potions included.
 */
public class MagicBoomJeiPlugin implements IModPlugin {
    private static final RecipeType<WandRecipes.Entry> WANDS = RecipeType.create(MagicBoom.MOD_ID, "wand_crafting", WandRecipes.Entry.class);

    @Override
    public ResourceLocation getPluginUid() {
        return MagicBoom.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Wands(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(WANDS, WandRecipes.all());
        registration.addIngredientInfo(new ItemStack(ModItems.WAND_REPAIR_TABLE.get()), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.magicboom.repair"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModItems.WAND_CRAFTING_TABLE.get()), WANDS);
    }

    private static final class Wands implements IRecipeCategory<WandRecipes.Entry> {
        private final IDrawable icon;

        private Wands(IGuiHelper gui) {
            icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(ModItems.WAND_CRAFTING_TABLE.get()));
        }

        @Override
        public RecipeType<WandRecipes.Entry> getRecipeType() {
            return WANDS;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("block.magicboom.wand_crafting_table");
        }

        @Override
        public int getWidth() {
            return 130;
        }

        @Override
        public int getHeight() {
            return 18;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, WandRecipes.Entry recipe, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).addItemStack(recipe.size());
            builder.addSlot(RecipeIngredientRole.INPUT, 29, 1).addItemStack(recipe.texture());
            builder.addSlot(RecipeIngredientRole.INPUT, 57, 1).addItemStack(recipe.color());
            builder.addSlot(RecipeIngredientRole.OUTPUT, 105, 1).addItemStack(recipe.wand());
        }
    }
}
