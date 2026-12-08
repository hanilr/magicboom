package com.magicboom.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Undyed and washed uniforms keep their own colors: vanilla would tint any dyeable armor without a
 * dye leather brown.
 */
@Mixin(DyedItemColor.class)
public class DyedUniformMixin {
    @Inject(method = "getOrDefault", at = @At("HEAD"), cancellable = true)
    private static void magicboom$ownColors(ItemStack stack, int fallback, CallbackInfoReturnable<Integer> result) {
        if (!stack.has(DataComponents.DYED_COLOR)
                && stack.is(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("magicboom", "uniforms")))) {
            result.setReturnValue(-1);
        }
    }
}
