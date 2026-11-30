package com.magicboom.client;

import com.magicboom.entity.SpellProjectile;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/**
 * Spell projectiles have no model; the projectile draws its own particle trail, so the renderer
 * only exists to satisfy the entity renderer registry.
 */
public final class SpellProjectileRenderer extends EntityRenderer<SpellProjectile> {
    public SpellProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellProjectile entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
