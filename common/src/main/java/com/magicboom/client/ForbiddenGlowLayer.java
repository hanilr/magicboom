package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.item.ForbiddenArmor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * What the forbidden armor shows while awake: with sight, burning eyes and a turning ring of the six
 * schools above the hood; with swiftness, a charged shimmer over the boots.
 */
public final class ForbiddenGlowLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** Six 2x2x2 gem skins side by side, then the eyes; drawn by {@code tools/pixel_items.py}. */
    static final ResourceLocation GLOW = MagicBoom.id("textures/entity/forbidden_glow.png");
    private static final ResourceLocation SWIRL = ResourceLocation.withDefaultNamespace("textures/entity/creeper/creeper_armor.png");
    private final ModelPart[] gems = new ModelPart[6];
    private final ModelPart eyes;
    private final ModelPart boot;

    public ForbiddenGlowLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
        for (int i = 0; i < gems.length; i++) {
            gems[i] = gem(i);
        }
        MeshDefinition mesh = new MeshDefinition();
        // Just in front of the hood's face opening (the helmet reaches z -5).
        mesh.getRoot().addOrReplaceChild("eyes", CubeListBuilder.create().texOffs(48, 0).addBox(-3.0F, -4.0F, -5.1F, 2, 1, 0)
                .texOffs(48, 0).addBox(1.0F, -4.0F, -5.1F, 2, 1, 0), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("boot", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-2.0F, 6.0F, -2.0F, 4, 6, 4, new CubeDeformation(1.3F)), PartPose.ZERO);
        ModelPart root = LayerDefinition.create(mesh, 64, 32).bakeRoot();
        eyes = root.getChild("eyes");
        boot = root.getChild("boot");
    }

    /** One small cube wearing the i-th school's colour. */
    static ModelPart gem(int i) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("gem", CubeListBuilder.create().texOffs(i * 8, 0).addBox(-1.0F, -1.0F, -1.0F, 2, 2, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32).bakeRoot().getChild("gem");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        if (ForbiddenArmor.isOn(player, EquipmentSlot.HEAD)) {
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOW));
            eyes.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            for (int i = 0; i < gems.length; i++) {
                float angle = age * 0.09F + i * Mth.TWO_PI / gems.length;
                gems[i].x = Mth.cos(angle) * 6.0F;
                gems[i].z = Mth.sin(angle) * 6.0F;
                gems[i].y = -12.0F + Mth.sin(age * 0.15F + i) * 0.8F;
                gems[i].yRot = age * 0.2F;
                gems[i].xRot = age * 0.13F;
                gems[i].render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
            pose.popPose();
        }
        if (ForbiddenArmor.isOn(player, EquipmentSlot.FEET)) {
            float scroll = age * 0.01F;
            VertexConsumer swirl = buffers.getBuffer(RenderType.energySwirl(SWIRL, scroll % 1.0F, scroll % 1.0F));
            for (ModelPart leg : new ModelPart[] {getParentModel().rightLeg, getParentModel().leftLeg}) {
                pose.pushPose();
                leg.translateAndRotate(pose);
                boot.render(pose, swirl, light, OverlayTexture.NO_OVERLAY, 0xFFB050FF);
                pose.popPose();
            }
        }
    }
}
