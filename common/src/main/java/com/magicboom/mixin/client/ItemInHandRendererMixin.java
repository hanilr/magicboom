package com.magicboom.mixin.client;

import com.magicboom.client.BookInHand;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The one way a held item is drawn, in first and third person: a book is drawn open instead. */
@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void magicboom$openBook(LivingEntity holder, ItemStack stack, ItemDisplayContext context, boolean leftHand,
                                    PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo callback) {
        if (BookInHand.render(holder, stack, context, pose, buffers, light)) {
            callback.cancel();
        }
    }

    @Inject(method = "renderItem", at = @At("TAIL"))
    private void magicboom$wandGlow(LivingEntity holder, ItemStack stack, ItemDisplayContext context, boolean leftHand,
                                    PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo callback) {
        com.magicboom.client.WandInHand.render(holder, stack, context, leftHand, pose, buffers);
    }
}
