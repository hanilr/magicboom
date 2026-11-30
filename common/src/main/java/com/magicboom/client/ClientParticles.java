package com.magicboom.client;

import com.magicboom.particle.ModParticles;
import dev.architectury.registry.client.particle.ParticleProviderRegistry;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.client.particle.SpellParticle;
import net.minecraft.core.particles.SimpleParticleType;

import java.util.List;

/**
 * Gives every cast particle the vanilla spell particle behavior; the sprites come from
 * {@code assets/magicboom/particles/<name>.json}.
 */
public final class ClientParticles {
    private ClientParticles() {
    }

    public static void init() {
        List<RegistrySupplier<SimpleParticleType>> particles = List.of(
                ModParticles.ARCANE, ModParticles.LIGHT, ModParticles.HEAL, ModParticles.SHIELD, ModParticles.TELEPORT);
        for (RegistrySupplier<SimpleParticleType> particle : particles) {
            ParticleProviderRegistry.register(particle, sprites -> new SpellParticle.Provider(sprites));
        }
    }
}
