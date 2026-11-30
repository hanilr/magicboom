package com.magicboom.particle;

import com.magicboom.MagicBoom;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;

/**
 * The cast particles named by the spell JSON ({@code particle}). They reuse vanilla sprites until
 * custom art exists ({@code assets/magicboom/particles/}).
 */
public final class ModParticles {
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(MagicBoom.MOD_ID, Registries.PARTICLE_TYPE);

    public static final RegistrySupplier<SimpleParticleType> ARCANE = register("arcane");
    public static final RegistrySupplier<SimpleParticleType> LIGHT = register("light");
    public static final RegistrySupplier<SimpleParticleType> HEAL = register("heal");
    public static final RegistrySupplier<SimpleParticleType> SHIELD = register("shield");
    public static final RegistrySupplier<SimpleParticleType> TELEPORT = register("teleport");

    private ModParticles() {
    }

    // The constructor of SimpleParticleType is protected, so each type is an empty subclass.
    private static RegistrySupplier<SimpleParticleType> register(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(false) {
        });
    }

    public static void init() {
        PARTICLES.register();
    }
}
