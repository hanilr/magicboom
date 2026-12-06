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

    // The mod's own synthesised sounds (tools/sounds.py): a signature for each school's casts, and the
    // portal, discovery and quest chimes.
    public static final RegistrySupplier<SoundEvent> CAST_ARCANUM = sound("cast.arcanum");
    public static final RegistrySupplier<SoundEvent> CAST_IGNIS = sound("cast.ignis");
    public static final RegistrySupplier<SoundEvent> CAST_TERRA = sound("cast.terra");
    public static final RegistrySupplier<SoundEvent> CAST_AER = sound("cast.aer");
    public static final RegistrySupplier<SoundEvent> CAST_LUMEN = sound("cast.lumen");
    public static final RegistrySupplier<SoundEvent> CAST_UMBRA = sound("cast.umbra");
    public static final RegistrySupplier<SoundEvent> PORTAL_ARRIVE = sound("portal.arrive");
    public static final RegistrySupplier<SoundEvent> SCHOOL_DISCOVER = sound("school.discover");
    public static final RegistrySupplier<SoundEvent> QUEST_COMPLETE = sound("quest.complete");

    private ModSounds() {
    }

    private static RegistrySupplier<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(MagicBoom.id(name)));
    }

    /** A school's casting signature. */
    public static SoundEvent cast(com.magicboom.spell.SpellSchool school) {
        return switch (school) {
            case IGNIS -> CAST_IGNIS.get();
            case TERRA -> CAST_TERRA.get();
            case AER -> CAST_AER.get();
            case LUMEN -> CAST_LUMEN.get();
            case UMBRA -> CAST_UMBRA.get();
            default -> CAST_ARCANUM.get();
        };
    }

    public static void init() {
        SOUNDS.register();
    }
}
