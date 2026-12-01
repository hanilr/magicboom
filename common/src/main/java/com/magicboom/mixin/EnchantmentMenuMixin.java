package com.magicboom.mixin;

import com.magicboom.spell.effect.EnchantEffect;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;

/**
 * Capio ({@code enchant}): an enchanting table offers no enchantments for an item that holds a lent
 * one ({@code docs/balance.md} section 6). With every cost at 0 the table's buttons do nothing.
 */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin extends AbstractContainerMenu {
    @Shadow
    @Final
    private Container enchantSlots;

    @Shadow
    @Final
    public int[] costs;

    @Shadow
    @Final
    public int[] enchantClue;

    @Shadow
    @Final
    public int[] levelClue;

    private EnchantmentMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "slotsChanged", at = @At("TAIL"))
    private void magicboom$refuseLentEnchantments(Container container, CallbackInfo info) {
        if (container == enchantSlots && EnchantEffect.isLent(enchantSlots.getItem(0))) {
            Arrays.fill(costs, 0);
            Arrays.fill(enchantClue, -1);
            Arrays.fill(levelClue, -1);
            broadcastChanges();
        }
    }
}
