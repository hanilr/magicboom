package com.magicboom;

import net.minecraft.resources.ResourceLocation;

/**
 * Shared constants and entry point for Magic Boom.
 */
public final class MagicBoom {
    public static final String MOD_ID = "magicboom";

    private MagicBoom() {
    }

    /**
     * Runs once per loader during mod initialization.
     */
    public static void init() {
        // Shared registries and event handlers are added here as milestones land.
    }

    /**
     * Creates a resource location in the Magic Boom namespace.
     */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
