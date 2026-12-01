package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.entity.MirrorWisp;
import com.magicboom.entity.RuneConstruct;
import com.magicboom.npc.SchoolMasterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.GhastModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder looks of the Arcanum school ({@code docs/roadmap.md} section 3): vanilla models with
 * flat purple textures from {@code tools/arcanum_assets.py}.
 */
public final class SchoolRenderers {
    private SchoolRenderers() {
    }

    /** The Rune Construct: the zombie model, a little larger, in rune stone. */
    public static final class Construct extends HumanoidMobRenderer<RuneConstruct, HumanoidModel<RuneConstruct>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/rune_construct.png");
        private static final float SCALE = 1.15F;

        public Construct(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }

        @Override
        protected void scale(RuneConstruct entity, PoseStack pose, float partialTick) {
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(RuneConstruct entity) {
            return TEXTURE;
        }
    }

    /** The Thread Weaver: the zombie model, taller, in a threaded robe. */
    public static final class Weaver extends HumanoidMobRenderer<com.magicboom.entity.ThreadWeaver, HumanoidModel<com.magicboom.entity.ThreadWeaver>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/thread_weaver.png");
        private static final float SCALE = 1.1F;

        public Weaver(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.6F);
        }

        @Override
        protected void scale(com.magicboom.entity.ThreadWeaver entity, PoseStack pose, float partialTick) {
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.ThreadWeaver entity) {
            return TEXTURE;
        }
    }

    /** Aetheron: the zombie model, half again a player's size, in glowing runes. */
    public static final class AetheronRenderer extends HumanoidMobRenderer<com.magicboom.entity.Aetheron, HumanoidModel<com.magicboom.entity.Aetheron>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/aetheron.png");
        private static final float SCALE = 1.5F;

        public AetheronRenderer(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.8F);
        }

        @Override
        protected void scale(com.magicboom.entity.Aetheron entity, PoseStack pose, float partialTick) {
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.Aetheron entity) {
            return TEXTURE;
        }
    }

    /** The Mirror Wisp: a small, pale ghast. */
    public static final class Wisp extends MobRenderer<MirrorWisp, GhastModel<MirrorWisp>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/mirror_wisp.png");
        // The ghast model fills its hitbox at 4.5 for 4 blocks; this fits the wisp's 0.8.
        private static final float SCALE = 0.9F;

        public Wisp(EntityRendererProvider.Context context) {
            super(context, new GhastModel<>(context.bakeLayer(ModelLayers.GHAST)), 0.25F);
        }

        @Override
        protected void scale(MirrorWisp entity, PoseStack pose, float partialTick) {
            pose.scale(SCALE, SCALE, SCALE);
        }

        @Override
        public ResourceLocation getTextureLocation(MirrorWisp entity) {
            return TEXTURE;
        }
    }

    /** A school master: the villager model in the school's robe. */
    public static final class Master extends MobRenderer<SchoolMasterEntity, VillagerModel<SchoolMasterEntity>> {
        public Master(EntityRendererProvider.Context context) {
            super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(SchoolMasterEntity entity) {
            return MagicBoom.id("textures/entity/master_" + entity.school().getSerializedName() + ".png");
        }
    }
}
