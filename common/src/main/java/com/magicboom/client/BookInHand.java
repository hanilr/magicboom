package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.item.GuideBookItem;
import com.magicboom.item.SpellBookItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * A held spell or guide book is drawn as the enchanting table's book: it opens as it is taken in
 * hand and keeps turning its pages. Icons, dropped books and frames stay the flat item.
 */
public final class BookInHand {
    private static final float OPEN_TICKS = 10.0F;
    private static final float PAGE_TICKS = 45.0F;
    // Per holder and side: when the book was taken and last drawn. Not keyed on the stack, which
    // is rewritten by every selection and tuning.
    private static final Map<Long, float[]> HELD = new HashMap<>();
    private static BookModel model;

    private BookInHand() {
    }

    /** Draws the book and returns true, or returns false for anything that is not a held book. */
    public static boolean render(LivingEntity holder, ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        boolean first = context.firstPerson();
        boolean left = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        boolean hand = first || left || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        if (!hand || !(stack.getItem() instanceof SpellBookItem || stack.getItem() instanceof GuideBookItem)) {
            return false;
        }
        if (model == null) {
            model = new BookModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.BOOK));
        }
        float now = holder.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        float[] held = HELD.computeIfAbsent(holder.getId() * 2L + (left ? 1 : 0), key -> new float[] {now, now});
        // Not drawn for a moment (put away): it opens again.
        if (now - held[1] > 5.0F || now < held[1] - 5.0F) {
            held[0] = now;
        }
        held[1] = now;
        float age = now - held[0];
        float open = Mth.sin(Mth.clamp(age / OPEN_TICKS, 0.0F, 1.0F) * Mth.HALF_PI);
        float page = age / PAGE_TICKS;

        pose.pushPose();
        if (first) {
            pose.translate(left ? 0.08F : -0.08F, 0.12F, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(-30.0F));
        } else {
            pose.translate(0.0F, 0.12F, 0.1F);
            pose.mulPose(Axis.XP.rotationDegrees(15.0F));
        }
        float scale = first ? 0.75F : 0.6F;
        pose.scale(scale, scale, scale);
        // The model's pages face +X; turn them toward the reader.
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        model.setupAnim(age, Mth.clamp(Mth.frac(page + 0.25F) * 1.6F - 0.3F, 0.0F, 1.0F),
                Mth.clamp(Mth.frac(page + 0.75F) * 1.6F - 0.3F, 0.0F, 1.0F), open);
        VertexConsumer buffer = ItemRenderer.getFoilBufferDirect(buffers, RenderType.entitySolid(texture(stack)), true, stack.hasFoil());
        model.render(pose, buffer, light, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
        return true;
    }

    private static ResourceLocation texture(ItemStack stack) {
        return MagicBoom.id("textures/entity/book/" + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() + ".png");
    }
}
