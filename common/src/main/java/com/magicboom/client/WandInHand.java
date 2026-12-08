package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The held Forbidden Wand: its gem is a living eye that glances around, blinks and flares. Drawn flat
 * on both faces of the item, so it sits on the gem from every angle. Only in a hand, never on the icon.
 */
public final class WandInHand {
    // Eight 16x16 frames: looking ahead, left, right, up, down, half shut, shut, and the halo.
    private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/forbidden_eye.png");
    private static final int FRAMES = 8;
    private static final int HALF = 5;
    private static final int SHUT = 6;
    private static final int HALO = 7;
    // Where it glances, in turn, a little over a second each.
    private static final int[] GLANCES = {0, 1, 0, 2, 0, 0, 3, 1, 2, 0, 4, 0};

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
        // The same transform the item model gets, so the eye sits on the drawn gem (pixel 24, 8 of 32).
        Minecraft.getInstance().getItemRenderer().getModel(stack, holder.level(), holder, holder.getId())
                .getTransforms().getTransform(context).apply(leftHand, pose);
        pose.translate(0.25F, 0.25F, 0.0F);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));

        float blink = age % 70.0F;
        int frame = blink < 2.0F || blink >= 4.0F && blink < 6.0F ? HALF
                : blink < 4.0F ? SHUT
                : GLANCES[(int) (age / 24.0F) % GLANCES.length];
        float pulse = 0.5F + 0.5F * Mth.sin(age * 0.2F);
        // Twice in every blink cycle the halo bursts outward and fades.
        float flare = (age % 35.0F) / 12.0F;
        for (int face = -1; face <= 1; face += 2) {
            quad(pose, buffer, HALO, 0.30F + 0.07F * pulse, face * 0.033F, 0.75F + 0.25F * pulse);
            if (flare < 1.0F) {
                quad(pose, buffer, HALO, 0.28F + 0.35F * flare, face * 0.034F, 1.0F - flare);
            }
            quad(pose, buffer, frame, 0.25F, face * 0.036F, 1.0F);
        }
        pose.popPose();
    }

    private static void quad(PoseStack pose, VertexConsumer buffer, int frame, float half, float z, float alpha) {
        float left = frame / (float) FRAMES;
        float right = (frame + 1) / (float) FRAMES;
        int color = Mth.clamp((int) (alpha * 255), 0, 255) << 24 | 0xFFFFFF;
        vertex(pose, buffer, -half, -half, z, left, 1.0F, color);
        vertex(pose, buffer, half, -half, z, right, 1.0F, color);
        vertex(pose, buffer, half, half, z, right, 0.0F, color);
        vertex(pose, buffer, -half, half, z, left, 0.0F, color);
    }

    private static void vertex(PoseStack pose, VertexConsumer buffer, float x, float y, float z, float u, float v, int color) {
        buffer.addVertex(pose.last(), x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0.0F, 0.0F, z < 0 ? -1.0F : 1.0F);
    }
}
