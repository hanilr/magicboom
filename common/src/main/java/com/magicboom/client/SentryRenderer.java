package com.magicboom.client;

import com.magicboom.entity.Sentry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Placeholder look of the Vigil turret ({@code docs/roadmap.md} section 3): a floating, slowly
 * turning amethyst cluster.
 */
public final class SentryRenderer extends EntityRenderer<Sentry> {
    private static final ItemStack LOOK = new ItemStack(Items.AMETHYST_CLUSTER);
    private final ItemRenderer items;

    public SentryRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
        this.shadowRadius = 0.3F;
    }

    @Override
    public void render(Sentry entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float time = entity.tickCount + partialTick;
        pose.translate(0.0, 0.45 + Math.sin(time / 10.0) * 0.05, 0.0);
        pose.mulPose(Axis.YP.rotationDegrees(time * 4.0F));
        pose.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(time / 7.0) * 18.0F));
        float pulse = 1.2F + (float) Math.sin(time / 4.0) * 0.12F;
        pose.scale(pulse, pulse, pulse);
        items.renderStatic(LOOK, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Sentry entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
