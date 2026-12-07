package com.magicboom.client;

import com.magicboom.entity.PolymorphChicken;
import net.minecraft.client.model.ChickenModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * A Pullus chicken looks like any other chicken.
 */
public final class PolymorphChickenRenderer extends MobRenderer<PolymorphChicken, ChickenModel<PolymorphChicken>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/chicken.png");

    public PolymorphChickenRenderer(EntityRendererProvider.Context context) {
        super(context, new ChickenModel<>(context.bakeLayer(ModelLayers.CHICKEN)), 0.3F);
    }

    @Override
    protected void scale(PolymorphChicken entity, com.mojang.blaze3d.vertex.PoseStack pose, float partialTick) {
        CreatureMotion.body(entity, pose, partialTick);
    }

    @Override
    public ResourceLocation getTextureLocation(PolymorphChicken entity) {
        return TEXTURE;
    }

    // Same wing flapping as the vanilla chicken renderer.
    @Override
    protected float getBob(PolymorphChicken chicken, float partialTick) {
        float flap = net.minecraft.util.Mth.lerp(partialTick, chicken.oFlap, chicken.flap);
        float flapSpeed = net.minecraft.util.Mth.lerp(partialTick, chicken.oFlapSpeed, chicken.flapSpeed);
        return (net.minecraft.util.Mth.sin(flap) + 1.0F) * flapSpeed;
    }
}
