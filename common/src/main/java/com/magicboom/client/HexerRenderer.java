package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.entity.DreadRaider;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The hexer in the pillager's shape: hooded, arms folded until it casts, eyes that shine in the dark. */
public class HexerRenderer extends MobRenderer<DreadRaider.Hexer, HexerRenderer.Model> {
    private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/hexer.png");
    private static final RenderType EYES = RenderType.eyes(MagicBoom.id("textures/entity/hexer_eyes.png"));

    public HexerRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(ModelLayers.PILLAGER)), 0.5F);
        addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    protected void scale(DreadRaider.Hexer entity, com.mojang.blaze3d.vertex.PoseStack pose, float partialTick) {
        CreatureMotion.body(entity, pose, partialTick);
    }

    @Override
    public ResourceLocation getTextureLocation(DreadRaider.Hexer hexer) {
        return TEXTURE;
    }

    public static class Model extends HierarchicalModel<DreadRaider.Hexer> {
        private final ModelPart root;
        private final ModelPart head;
        private final ModelPart folded;
        private final ModelPart rightArm;
        private final ModelPart leftArm;
        private final ModelPart rightLeg;
        private final ModelPart leftLeg;

        Model(ModelPart root) {
            this.root = root;
            this.head = root.getChild("head");
            this.folded = root.getChild("arms");
            this.rightArm = root.getChild("right_arm");
            this.leftArm = root.getChild("left_arm");
            this.rightLeg = root.getChild("right_leg");
            this.leftLeg = root.getChild("left_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(DreadRaider.Hexer hexer, float swing, float amount, float age, float headYaw, float headPitch) {
            head.yRot = headYaw * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD;
            rightLeg.xRot = Mth.cos(swing * 0.6662F) * 1.4F * amount * 0.5F;
            leftLeg.xRot = Mth.cos(swing * 0.6662F + Mth.PI) * 1.4F * amount * 0.5F;
            // Casting: both arms rise and weave, like an evoker's.
            boolean casting = hexer.isAggressive();
            folded.visible = !casting;
            rightArm.visible = casting;
            leftArm.visible = casting;
            float weave = Mth.cos(age * 0.6662F) * 0.25F;
            rightArm.xRot = weave;
            leftArm.xRot = weave;
            rightArm.zRot = 2.356F;
            leftArm.zRot = -2.356F;
            rightArm.yRot = Mth.sin(age * 0.5F) * 0.5F;
            leftArm.yRot = -rightArm.yRot;
            head.zRot = Mth.sin(age * 0.05F) * 0.12F;
        }
    }
}
