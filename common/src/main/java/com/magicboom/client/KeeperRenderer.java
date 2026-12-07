package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.magicboom.npc.IslandGuardianEntity;
import com.magicboom.npc.KeeperEntity;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the Keeper with the vanilla villager model and a flat placeholder skin
 * ({@code docs/roadmap.md} section 3).
 */
public final class KeeperRenderer extends MobRenderer<KeeperEntity, VillagerModel<KeeperEntity>> {
    private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/keeper.png");

    public KeeperRenderer(EntityRendererProvider.Context context) {
        super(context, new CreatureMotion.Sage<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(KeeperEntity entity) {
        return TEXTURE;
    }

    /**
     * A wizard of the ground's villages: the same model and a skin of his own.
     */
    public static final class Wizard extends MobRenderer<com.magicboom.npc.WizardVillagerEntity, VillagerModel<com.magicboom.npc.WizardVillagerEntity>> {
        public Wizard(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Sage<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(com.magicboom.npc.WizardVillagerEntity entity) {
            return MagicBoom.id("textures/entity/wizard_" + entity.role().id() + ".png");
        }
    }

    /** A helper: a half-size wizard villager. */
    public static final class Servant extends MobRenderer<com.magicboom.entity.Helper, VillagerModel<com.magicboom.entity.Helper>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/wizard_villager.png");

        public Servant(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Sage<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.25F);
        }

        @Override
        protected void scale(com.magicboom.entity.Helper entity, com.mojang.blaze3d.vertex.PoseStack pose, float partialTick) {
            CreatureMotion.body(entity, pose, partialTick);
            pose.scale(0.5F, 0.5F, 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(com.magicboom.entity.Helper entity) {
            return TEXTURE;
        }
    }

    /**
     * The Island Guardian: the same model with his own placeholder skin.
     */
    public static final class Guardian extends MobRenderer<IslandGuardianEntity, VillagerModel<IslandGuardianEntity>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/island_guardian.png");

        public Guardian(EntityRendererProvider.Context context) {
            super(context, new CreatureMotion.Sage<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(IslandGuardianEntity entity) {
            return TEXTURE;
        }
    }
}
