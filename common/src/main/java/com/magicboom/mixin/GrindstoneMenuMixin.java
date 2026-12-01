package com.magicboom.mixin;

import com.magicboom.spell.effect.EnchantEffect;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Capio ({@code enchant}): a grindstone offers nothing for an item that holds a lent enchantment,
 * so it cannot be turned into experience ({@code docs/balance.md} section 6).
 */
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin extends AbstractContainerMenu {
    @Shadow
    @Final
    private Container resultSlots;

    @Shadow
    @Final
    Container repairSlots;

    private GrindstoneMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "createResult", at = @At("TAIL"))
    private void magicboom$refuseLentEnchantments(CallbackInfo info) {
        if (EnchantEffect.isLent(repairSlots.getItem(0)) || EnchantEffect.isLent(repairSlots.getItem(1))) {
            resultSlots.setItem(0, ItemStack.EMPTY);
            broadcastChanges();
        }
    }
}
