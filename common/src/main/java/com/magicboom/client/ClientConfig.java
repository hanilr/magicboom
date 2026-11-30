package com.magicboom.client;

import com.magicboom.MagicBoom;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Per-player display settings, read from {@code config/magicboom-client.json}. Particle density
 * and sound volume ({@code docs/tech.md} section 5) join this file when something uses them.
 */
public record ClientConfig(HudPosition hudPosition) {
    public static final ClientConfig DEFAULTS = new ClientConfig(HudPosition.BESIDE_HOTBAR);

    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/config");

    public static final Codec<ClientConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            // Same rule as the server config: a missing or wrong value falls back to its default
            // and is logged, and every key is written so the file documents itself.
            HudPosition.CODEC.fieldOf("hud_position").orElse(ClientConfig::logInvalidField, DEFAULTS.hudPosition())
                    .forGetter(ClientConfig::hudPosition)
    ).apply(instance, ClientConfig::new));

    private static void logInvalidField(String message) {
        LOGGER.error("Invalid client config value, using its default: {}", message);
    }
}
