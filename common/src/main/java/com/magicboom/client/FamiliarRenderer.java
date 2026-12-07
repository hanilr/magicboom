package com.magicboom.client;

import com.magicboom.entity.Familiar;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a familiar as a tamed wolf. The vanilla wolf renderer is typed to {@code Wolf}, so the
 * subclass gets this thin one with the tame skin.
 */
public final class FamiliarRenderer extends MobRenderer<Familiar, WolfModel<Familiar>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/wolf/wolf_tame.png");

    public FamiliarRenderer(EntityRendererProvider.Context context) {
        super(context, new WolfModel<>(context.bakeLayer(ModelLayers.WOLF)), 0.5F);
    }

    @Override
    protected float getBob(Familiar entity, float partialTick) {
        return entity.getTailAngle();
    }

    @Override
    protected void scale(Familiar entity, com.mojang.blaze3d.vertex.PoseStack pose, float partialTick) {
        CreatureMotion.body(entity, pose, partialTick);
    }

    @Override
    public ResourceLocation getTextureLocation(Familiar entity) {
        return TEXTURE;
    }
}
