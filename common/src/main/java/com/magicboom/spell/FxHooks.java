package com.magicboom.spell;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Effects that things in the world draw every client tick. The client fills these in at start-up;
 * a dedicated server leaves them empty and never loads the drawing code.
 */
public final class FxHooks {
    /** A flying spell projectile and the id of its spell. */
    public static BiConsumer<Entity, String> projectile = (entity, spell) -> { };
    /** An open spell portal end. */
    public static Consumer<Entity> portal = entity -> { };
    /** A magic light block. */
    public static Consumer<BlockPos> light = pos -> { };

    private FxHooks() {
    }
}
