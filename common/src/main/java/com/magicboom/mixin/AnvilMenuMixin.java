package com.magicboom.mixin;

import com.magicboom.spell.effect.EnchantEffect;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Capio ({@code enchant}): an anvil offers nothing for an item that holds a lent enchantment, so
 * the enchantment cannot be made permanent by combining or renaming ({@code docs/balance.md}
 * section 6).
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Shadow
    @Final
    private DataSlot cost;

    private AnvilMenuMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access) {
        super(type, id, inventory, access);
    }

    @Inject(method = "createResult", at = @At("TAIL"))
    private void magicboom$refuseLentEnchantments(CallbackInfo info) {
        if (EnchantEffect.isLent(inputSlots.getItem(0)) || EnchantEffect.isLent(inputSlots.getItem(1))) {
            resultSlots.setItem(0, ItemStack.EMPTY);
            cost.set(0);
        }
    }
}
