package com.magicboom.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.magicboom.MagicBoom;
import com.mojang.serialization.JsonOps;
import dev.architectury.platform.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads the client config once at client start, writing the defaults the first time so the
 * player can see every key. A broken file falls back to the defaults and is left untouched.
 */
public final class ClientConfigLoader {
    public static final String FILE_NAME = "magicboom-client.json";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/config");

    private static volatile ClientConfig current = ClientConfig.DEFAULTS;

    private ClientConfigLoader() {
    }

    public static ClientConfig get() {
        return current;
    }

    /** Applies a setting changed in game and writes it to the file. */
    public static void save(ClientConfig config) {
        current = config;
        Path path = Platform.getConfigFolder().resolve(FILE_NAME);
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(ClientConfig.CODEC.encodeStart(JsonOps.INSTANCE, config).getOrThrow()),
                    StandardCharsets.UTF_8);
        } catch (IOException exception) {
            LOGGER.error("Could not write client config {}.", path, exception);
        }
    }

    public static void load() {
        Path path = Platform.getConfigFolder().resolve(FILE_NAME);
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                JsonElement defaults = ClientConfig.CODEC.encodeStart(JsonOps.INSTANCE, ClientConfig.DEFAULTS).getOrThrow();
                Files.writeString(path, GSON.toJson(defaults), StandardCharsets.UTF_8);
                current = ClientConfig.DEFAULTS;
                LOGGER.info("Wrote default client config to {}.", path);
                return;
            }
            JsonElement json = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
            current = ClientConfig.CODEC.parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(message -> LOGGER.error("Invalid client config {}: {}", path, message))
                    .orElse(ClientConfig.DEFAULTS);
        } catch (IOException | RuntimeException exception) {
            LOGGER.error("Could not read client config {}; using defaults.", path, exception);
            current = ClientConfig.DEFAULTS;
        }
    }
}
