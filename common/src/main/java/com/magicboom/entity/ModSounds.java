package com.magicboom.entity;

import com.magicboom.MagicBoom;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

/** The voices of the ground's stalkers; {@code sounds.json} points each at a vanilla sound with its own pitch. */
public final class ModSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.SOUND_EVENT);

    public static final RegistrySupplier<SoundEvent> LURKER_AMBIENT = sound("entity.lurker.ambient");
    public static final RegistrySupplier<SoundEvent> LURKER_HURT = sound("entity.lurker.hurt");
    public static final RegistrySupplier<SoundEvent> LURKER_DEATH = sound("entity.lurker.death");
    public static final RegistrySupplier<SoundEvent> REAVER_AMBIENT = sound("entity.reaver.ambient");
    public static final RegistrySupplier<SoundEvent> REAVER_HURT = sound("entity.reaver.hurt");
    public static final RegistrySupplier<SoundEvent> REAVER_DEATH = sound("entity.reaver.death");
    public static final RegistrySupplier<SoundEvent> PHANTOM_AMBIENT = sound("entity.phantom.ambient");
    public static final RegistrySupplier<SoundEvent> PHANTOM_HURT = sound("entity.phantom.hurt");
    public static final RegistrySupplier<SoundEvent> PHANTOM_DEATH = sound("entity.phantom.death");
    public static final RegistrySupplier<SoundEvent> WARDEN_AMBIENT = sound("entity.ruin_warden.ambient");
    public static final RegistrySupplier<SoundEvent> WARDEN_HURT = sound("entity.ruin_warden.hurt");
    public static final RegistrySupplier<SoundEvent> WARDEN_DEATH = sound("entity.ruin_warden.death");

    private ModSounds() {
    }

    private static RegistrySupplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(MagicBoom.id(name)));
    }

    public static void init() {
        SOUNDS.register();
    }
}
