package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.entity.WildDragon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A blocky dragon: body, neck, horned head, two beating wings, tail and legs. */
public class WildDragonRenderer extends MobRenderer<WildDragon, WildDragonRenderer.Model> {
    private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/wild_dragon.png");

    public WildDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(Model.layer().bakeRoot()), 2.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(WildDragon dragon) {
        return TEXTURE;
    }

    @Override
    protected void scale(WildDragon dragon, PoseStack pose, float partialTick) {
        pose.scale(2.5F, 2.5F, 2.5F);
        pose.translate(0.0F, -0.4F, 0.0F);
    }

    public static class Model extends HierarchicalModel<WildDragon> {
        private final ModelPart root;
        private final ModelPart left;
        private final ModelPart right;
        private final ModelPart tail;

        Model(ModelPart root) {
            this.root = root;
            this.left = root.getChild("left_wing");
            this.right = root.getChild("right_wing");
            this.tail = root.getChild("tail");
        }

        static LayerDefinition layer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition parts = mesh.getRoot();
            parts.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -4, -8, 10, 8, 16), PartPose.offset(0, 14, 0));
            PartDefinition neck = parts.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(0, 24).addBox(-2, -2, -8, 4, 4, 8),
                    PartPose.offsetAndRotation(0, 12, -7, -0.4F, 0, 0));
            neck.addOrReplaceChild("head", CubeListBuilder.create()
                            .texOffs(24, 24).addBox(-3, -3, -7, 6, 5, 7)
                            .texOffs(0, 0).addBox(-3, -6, -2, 1, 3, 1)
                            .texOffs(0, 0).addBox(2, -6, -2, 1, 3, 1),
                    PartPose.offsetAndRotation(0, 0, -8, 0.4F, 0, 0));
            parts.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 40).addBox(0, 0, -5, 18, 1, 11), PartPose.offset(5, 11, 0));
            parts.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 40).mirror().addBox(-18, 0, -5, 18, 1, 11), PartPose.offset(-5, 11, 0));
            parts.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 24).addBox(-2, -2, 0, 4, 4, 8)
                    .texOffs(0, 24).addBox(-1, -1, 8, 2, 2, 8), PartPose.offset(0, 13, 8));
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    parts.addOrReplaceChild("leg" + x + z, CubeListBuilder.create().texOffs(48, 0).addBox(-1.5F, 0, -1.5F, 3, 6, 3),
                            PartPose.offset(x * 4, 17, z * 5));
                }
            }
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(WildDragon dragon, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
            float beat = Mth.sin(age * 0.25F) * 0.6F;
            left.zRot = beat;
            right.zRot = -beat;
            tail.yRot = Mth.sin(age * 0.12F) * 0.3F;
        }
    }
}
