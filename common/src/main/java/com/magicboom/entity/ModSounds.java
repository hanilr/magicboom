package com.magicboom.entity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.magicboom.MagicBoom;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every sound the mod makes. The names come from {@code sounds.json}, which {@code tools/sounds.py}
 * writes together with the sound files: a voice for each creature, a sound for each spell, for the
 * dread blocks, the machines, the portal and the quests.
 */
public final class ModSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(MagicBoom.MOD_ID, Registries.SOUND_EVENT);
    private static final Map<String, RegistrySupplier<SoundEvent>> BY_KEY = new LinkedHashMap<>();

    static {
        try (var in = ModSounds.class.getResourceAsStream("/assets/" + MagicBoom.MOD_ID + "/sounds.json")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            json.keySet().forEach(key -> BY_KEY.put(key, SOUNDS.register(key,
                    () -> SoundEvent.createVariableRangeEvent(MagicBoom.id(key)))));
        } catch (java.io.IOException | RuntimeException e) {
            throw new IllegalStateException("sounds.json is missing or broken", e);
        }
    }

    public static final RegistrySupplier<SoundEvent> LURKER_AMBIENT = BY_KEY.get("entity.lurker.ambient");
    public static final RegistrySupplier<SoundEvent> LURKER_HURT = BY_KEY.get("entity.lurker.hurt");
    public static final RegistrySupplier<SoundEvent> LURKER_DEATH = BY_KEY.get("entity.lurker.death");
    public static final RegistrySupplier<SoundEvent> REAVER_AMBIENT = BY_KEY.get("entity.reaver.ambient");
    public static final RegistrySupplier<SoundEvent> REAVER_HURT = BY_KEY.get("entity.reaver.hurt");
    public static final RegistrySupplier<SoundEvent> REAVER_DEATH = BY_KEY.get("entity.reaver.death");
    public static final RegistrySupplier<SoundEvent> PHANTOM_AMBIENT = BY_KEY.get("entity.phantom.ambient");
    public static final RegistrySupplier<SoundEvent> PHANTOM_HURT = BY_KEY.get("entity.phantom.hurt");
    public static final RegistrySupplier<SoundEvent> PHANTOM_DEATH = BY_KEY.get("entity.phantom.death");
    public static final RegistrySupplier<SoundEvent> WARDEN_AMBIENT = BY_KEY.get("entity.ruin_warden.ambient");
    public static final RegistrySupplier<SoundEvent> WARDEN_HURT = BY_KEY.get("entity.ruin_warden.hurt");
    public static final RegistrySupplier<SoundEvent> WARDEN_DEATH = BY_KEY.get("entity.ruin_warden.death");
    public static final RegistrySupplier<SoundEvent> PORTAL_ARRIVE = BY_KEY.get("portal.arrive");
    public static final RegistrySupplier<SoundEvent> SCHOOL_DISCOVER = BY_KEY.get("school.discover");
    public static final RegistrySupplier<SoundEvent> QUEST_COMPLETE = BY_KEY.get("quest.complete");

    private ModSounds() {
    }

    /** The sound with this key ({@code spell.bolt}, {@code block.dread_sand.step}), or null. */
    public static SoundEvent get(String key) {
        RegistrySupplier<SoundEvent> sound = BY_KEY.get(key);
        return sound == null ? null : sound.get();
    }

    /** The creature's voice of this kind ({@code ambient}, {@code hurt}, {@code death}), or null if it has none. */
    public static SoundEvent voice(Entity entity, String kind) {
        return get("entity." + BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath() + "." + kind);
    }

    public static void init() {
        SOUNDS.register();
    }
}
