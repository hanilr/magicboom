package com.magicboom.client;

import com.magicboom.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The held Forbidden Wand: its eye pulses and shards circle it. Only in a hand, never on the icon. */
public final class WandInHand {
    private static final ModelPart CORE = ForbiddenGlowLayer.gem(0);
    private static final ModelPart SHARD = ForbiddenGlowLayer.gem(0);

    private WandInHand() {
    }

    public static void render(LivingEntity holder, ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack pose,
                              MultiBufferSource buffers) {
        if (!stack.is(ModItems.FORBIDDEN_WAND.get()) || !(context.firstPerson()
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) {
            return;
        }
        float age = holder.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        pose.pushPose();
        // The same transform the item model gets, so the effect sits on the drawn gem (pixel 24, 8 of 32).
        Minecraft.getInstance().getItemRenderer().getModel(stack, holder.level(), holder, holder.getId())
                .getTransforms().getTransform(context).apply(leftHand, pose);
        pose.translate(0.25F, 0.25F, 0.0F);
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(ForbiddenGlowLayer.GLOW));
        pose.pushPose();
        float pulse = 0.55F + 0.2F * Mth.sin(age * 0.25F);
        pose.scale(pulse, pulse, pulse);
        CORE.yRot = age * 0.12F;
        CORE.xRot = age * 0.09F;
        CORE.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        pose.scale(0.3F, 0.3F, 0.3F);
        for (int i = 0; i < 4; i++) {
            float angle = age * 0.18F + i * Mth.HALF_PI;
            SHARD.x = Mth.cos(angle) * 12.0F;
            SHARD.z = Mth.sin(angle) * 12.0F;
            SHARD.y = Mth.sin(age * 0.11F + i * 1.7F) * 6.0F;
            SHARD.yRot = angle;
            SHARD.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }
}
