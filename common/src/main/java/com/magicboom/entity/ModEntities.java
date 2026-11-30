package com.magicboom.entity;

import com.magicboom.MagicBoom;
import com.magicboom.npc.IslandGuardianEntity;
import com.magicboom.npc.KeeperEntity;
import com.magicboom.npc.StillNpc;
import com.magicboom.npc.StillNpc;
import dev.architectury.registry.level.entity.EntityAttributeRegistry;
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

    // The Keeper is villager-sized and stays where the shrine put him.
    public static final RegistrySupplier<EntityType<KeeperEntity>> KEEPER = ENTITIES.register(
            "keeper",
            () -> EntityType.Builder.<KeeperEntity>of(KeeperEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("keeper"));

    // The Island Guardian on the Regnum hub, the Keeper's size.
    public static final RegistrySupplier<EntityType<IslandGuardianEntity>> ISLAND_GUARDIAN = ENTITIES.register(
            "island_guardian",
            () -> EntityType.Builder.<IslandGuardianEntity>of(IslandGuardianEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("island_guardian"));

    private ModEntities() {
    }

    public static void init() {
        ENTITIES.register();
        EntityAttributeRegistry.register(KEEPER, StillNpc::createAttributes);
        EntityAttributeRegistry.register(ISLAND_GUARDIAN, StillNpc::createAttributes);
    }
}
