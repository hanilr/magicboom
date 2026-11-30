package com.magicboom.entity;

import com.magicboom.MagicBoom;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Magic Boom entities ({@code docs/registry.md} section 3).
 */
public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(MagicBoom.MOD_ID, Registries.ENTITY_TYPE);

    public static final RegistrySupplier<EntityType<SpellProjectile>> SPELL_PROJECTILE = ENTITIES.register(
            "spell_projectile",
            () -> EntityType.Builder.<SpellProjectile>of(SpellProjectile::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("spell_projectile"));

    private ModEntities() {
    }

    public static void init() {
        ENTITIES.register();
    }
}
