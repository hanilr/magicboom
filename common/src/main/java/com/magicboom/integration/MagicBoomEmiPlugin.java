package com.magicboom.integration;

import com.magicboom.MagicBoom;
import com.magicboom.item.ModItems;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The same wand recipes and repair note as {@link MagicBoomJeiPlugin}, for EMI. Only EMI loads this class. */
public class MagicBoomEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        EmiStack table = EmiStack.of(new ItemStack(ModItems.WAND_CRAFTING_TABLE.get()));
        EmiRecipeCategory category = new EmiRecipeCategory(MagicBoom.id("wands"), table) {
            @Override
            public Component getName() {
                return Component.translatable("block.magicboom.wand_crafting_table");
            }
        };
        registry.addCategory(category);
        registry.addWorkstation(category, table);
        int number = 0;
        for (WandRecipes.Entry entry : WandRecipes.all()) {
            registry.addRecipe(new Wand(category, MagicBoom.id("/wands/" + number++),
                    List.of(EmiStack.of(entry.size()), EmiStack.of(entry.texture()), EmiStack.of(entry.color())),
                    EmiStack.of(entry.wand())));
        }
        registry.addRecipe(new EmiInfoRecipe(List.of(EmiStack.of(new ItemStack(ModItems.WAND_REPAIR_TABLE.get()))),
                List.of(Component.translatable("jei.magicboom.repair")), MagicBoom.id("/info/repair")));
    }

    private record Wand(EmiRecipeCategory category, ResourceLocation id, List<EmiIngredient> inputs, EmiStack wand)
            implements EmiRecipe {
        @Override
        public EmiRecipeCategory getCategory() {
            return category;
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public List<EmiIngredient> getInputs() {
            return inputs;
        }

        @Override
        public List<EmiStack> getOutputs() {
            return List.of(wand);
        }

        @Override
        public int getDisplayWidth() {
            return 130;
        }

        @Override
        public int getDisplayHeight() {
            return 18;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            for (int i = 0; i < inputs.size(); i++) {
                widgets.addSlot(inputs.get(i), i * 28, 0);
            }
            widgets.addSlot(wand, 112, 0).recipeContext(this);
        }
    }
}
