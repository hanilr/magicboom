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
        super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(KeeperEntity entity) {
        return TEXTURE;
    }

    /**
     * The Island Guardian: the same model with his own placeholder skin.
     */
    public static final class Guardian extends MobRenderer<IslandGuardianEntity, VillagerModel<IslandGuardianEntity>> {
        private static final ResourceLocation TEXTURE = MagicBoom.id("textures/entity/island_guardian.png");

        public Guardian(EntityRendererProvider.Context context) {
            super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(IslandGuardianEntity entity) {
            return TEXTURE;
        }
    }
}
