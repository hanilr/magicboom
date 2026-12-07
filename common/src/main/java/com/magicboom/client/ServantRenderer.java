package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.entity.Familiar;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The servants of the forbidden summons: the raised dead as skeletons, the demon as a horned red hulk. */
public final class ServantRenderer extends HumanoidMobRenderer<Familiar, HumanoidModel<Familiar>> {
    private final ResourceLocation texture;
    private final float scale;

    private ServantRenderer(EntityRendererProvider.Context context, HumanoidModel<Familiar> model, ResourceLocation texture, float scale) {
        super(context, model, 0.5F * scale);
        this.texture = texture;
        this.scale = scale;
    }

    public static ServantRenderer dead(EntityRendererProvider.Context context) {
        return new ServantRenderer(context, new CreatureMotion.Biped<>(context.bakeLayer(ModelLayers.SKELETON)),
                ResourceLocation.withDefaultNamespace("textures/entity/skeleton/skeleton.png"), 1.0F);
    }

    public static ServantRenderer demon(EntityRendererProvider.Context context) {
        return new ServantRenderer(context, new StalkerModel<>(context.bakeLayer(StalkerModel.LAYER)),
                MagicBoom.id("textures/entity/demon_servant.png"), 1.25F);
    }

    @Override
    protected void scale(Familiar servant, PoseStack pose, float partialTick) {
        CreatureMotion.body(servant, pose, partialTick);
        pose.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(Familiar servant) {
        return texture;
    }
}
