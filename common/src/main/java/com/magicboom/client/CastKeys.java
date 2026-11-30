package com.magicboom.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * The cast key: {@code ~} (the grave accent key) by default, rebindable in the vanilla controls
 * menu.
 */
public final class CastKeys {
    public static final KeyMapping CAST = new KeyMapping("key.magicboom.cast", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_GRAVE_ACCENT, "key.categories.magicboom");

    private CastKeys() {
    }

    public static void init() {
        KeyMappingRegistry.register(CAST);
        ClientTickEvent.CLIENT_POST.register(CastKeys::openOnPress);
    }

    private static void openOnPress(Minecraft minecraft) {
        while (CAST.consumeClick()) {
            if (minecraft.screen == null && minecraft.player != null) {
                minecraft.setScreen(new CastScreen());
            }
        }
    }
}
