package com.magicboom.block;

import com.magicboom.entity.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.SoundType;

/** Block sounds made of the mod's own sounds, looked up when they are first needed (the sounds register later than the blocks). */
public final class ModSoundTypes {
    public static final SoundType DREAD_SAND = family("block.dread_sand.");
    public static final SoundType DREAD_WOOD = family("block.dread_wood.");
    public static final SoundType ALTAR = machine("altar");
    public static final SoundType VAULT = machine("vault");
    public static final SoundType BOARD = machine("board");
    public static final SoundType POOL = machine("pool");
    public static final SoundType TABLE = machine("table");
    public static final SoundType PAD = machine("pad");

    private ModSoundTypes() {
    }

    private static SoundType family(String prefix) {
        return new Lazy(prefix + "break", prefix + "step", prefix + "place", prefix + "hit", prefix + "fall");
    }

    private static SoundType machine(String name) {
        String key = "interact." + name;
        return new Lazy(key, key, key, key, key);
    }

    private static final class Lazy extends SoundType {
        private final String brk, step, place, hit, fall;

        Lazy(String brk, String step, String place, String hit, String fall) {
            super(1.0F, 1.0F, SoundEvents.STONE_BREAK, SoundEvents.STONE_STEP, SoundEvents.STONE_PLACE, SoundEvents.STONE_HIT, SoundEvents.STONE_FALL);
            this.brk = brk;
            this.step = step;
            this.place = place;
            this.hit = hit;
            this.fall = fall;
        }

        private static SoundEvent of(String key, SoundEvent fallback) {
            SoundEvent sound = ModSounds.get(key);
            return sound == null ? fallback : sound;
        }

        @Override public SoundEvent getBreakSound() { return of(brk, SoundEvents.STONE_BREAK); }
        @Override public SoundEvent getStepSound() { return of(step, SoundEvents.STONE_STEP); }
        @Override public SoundEvent getPlaceSound() { return of(place, SoundEvents.STONE_PLACE); }
        @Override public SoundEvent getHitSound() { return of(hit, SoundEvents.STONE_HIT); }
        @Override public SoundEvent getFallSound() { return of(fall, SoundEvents.STONE_FALL); }
    }
}
