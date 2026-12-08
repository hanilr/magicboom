package com.magicboom.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Loads and stores the server config. The file is written with defaults the first time, so a
 * player or server owner can edit it without guessing the key names.
 *
 * <p>The config is read once during mod initialization. Syncing it to clients is part of the
 * networking milestone.
 */
public final class ServerConfigLoader {
    public static final String FILE_NAME = "magicboom-server.json";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/config");

    private static volatile ServerConfig current = ServerConfig.DEFAULTS;

    private ServerConfigLoader() {
    }

    /**
     * Returns the config that is currently in use. Never null: a missing or broken file falls back
     * to {@link ServerConfig#DEFAULTS}.
     */
    public static ServerConfig get() {
        return current;
    }

    /**
     * Reads the config file, creating it with defaults when it does not exist yet. A malformed
     * file is reported and replaced in memory by the defaults; the file itself is left untouched so
     * the mistake can be fixed by hand.
     */
    public static void load() {
        Path path = Platform.getConfigFolder().resolve(FILE_NAME);
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                Files.writeString(path, toJson(ServerConfig.DEFAULTS), StandardCharsets.UTF_8);
                current = ServerConfig.DEFAULTS;
                LOGGER.info("Wrote default server config to {}.", path);
                return;
            }

            JsonElement json = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
            // A file from an older version lacks the newer keys; add them once instead of erroring on every start.
            if (json.isJsonObject()) {
                List<String> added = addMissingKeys(json.getAsJsonObject());
                if (!added.isEmpty()) {
                    Files.writeString(path, GSON.toJson(json), StandardCharsets.UTF_8);
                    LOGGER.info("Added new keys to server config {}: {}", path, added);
                }
            }
            current = ServerConfig.CODEC.parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(message -> LOGGER.error("Invalid server config {}: {}", path, message))
                    .orElse(ServerConfig.DEFAULTS);
            LOGGER.info("Loaded server config from {}: {}", path, current);
        } catch (IOException | RuntimeException exception) {
            LOGGER.error("Could not read server config {}; using defaults.", path, exception);
            current = ServerConfig.DEFAULTS;
        }
    }

    static List<String> addMissingKeys(JsonObject json) {
        JsonObject defaults = JsonParser.parseString(toJson(ServerConfig.DEFAULTS)).getAsJsonObject();
        List<String> added = new ArrayList<>();
        defaults.entrySet().forEach(entry -> {
            if (!json.has(entry.getKey())) {
                json.add(entry.getKey(), entry.getValue());
                added.add(entry.getKey());
            }
        });
        return added;
    }

    private static String toJson(ServerConfig config) {
        JsonElement json = ServerConfig.CODEC.encodeStart(JsonOps.INSTANCE, config)
                .result()
                .orElseThrow(() -> new IllegalStateException("Default server config is not encodable"));
        return GSON.toJson(json);
    }
}
