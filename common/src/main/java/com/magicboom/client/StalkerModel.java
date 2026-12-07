package com.magicboom.client;

import com.magicboom.MagicBoom;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/**
 * The model of the ground's stalkers and wardens: a humanoid that hunches, with horns, a ridge of
 * spines down its back and arms that hang past the knees. Same 64x64 skin layout as the zombie.
 */
public final class StalkerModel<T extends LivingEntity> extends HumanoidModel<T> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(MagicBoom.id("stalker"), "main");

    public StalkerModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("horn_left", CubeListBuilder.create().texOffs(56, 0).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(3.0F, -7.0F, 0.0F, 0.0F, 0.0F, 0.5F));
        head.addOrReplaceChild("horn_right", CubeListBuilder.create().texOffs(56, 0).mirror().addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(-3.0F, -7.0F, 0.0F, 0.0F, 0.0F, -0.5F));
        root.getChild("body").addOrReplaceChild("spines", CubeListBuilder.create().texOffs(16, 16).addBox(-1.0F, 0.0F, 0.0F, 2.0F, 10.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, 0.3F, 0.0F, 0.0F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 14.0F, 4.0F),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0F, -2.0F, -2.0F, 4.0F, 14.0F, 4.0F),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        // Hunched: the torso leans forward, the head juts out, the long arms hang and sway.
        body.xRot += 0.35F;
        head.xRot += 0.2F;
        head.y += 1.5F;
        head.z -= 1.5F;
        float sway = (float) Math.sin(ageInTicks * 0.08F) * 0.04F;
        rightArm.xRot += 0.15F + sway;
        leftArm.xRot += 0.15F - sway;
        head.zRot = 0;
        CreatureMotion.arms(this, entity, limbSwing, limbSwingAmount, ageInTicks);
        hat.copyFrom(head);
    }
}
