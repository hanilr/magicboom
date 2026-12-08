package com.magicboom.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.platform.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The creature, arena, spell and quest numbers, adjustable in {@code config/magicboom-balance.json}.
 * Each is named {@code Class.CONSTANT} and read once, when its class loads. The file is filled with
 * the numbers in use whenever a server stops, so there is something to edit.
 */
public final class Balance {
    private static final Logger LOGGER = LoggerFactory.getLogger("magicboom/balance");
    private static JsonObject values;

    private Balance() {
    }

    public static void init() {
        LifecycleEvent.SERVER_STOPPED.register(server -> write());
    }

    public static int i(String key, int normal) {
        return (int) Math.round(d(key, normal));
    }

    public static long l(String key, long normal) {
        return Math.round(d(key, normal));
    }

    public static float f(String key, float normal) {
        return (float) d(key, normal);
    }

    public static synchronized double d(String key, double normal) {
        if (values == null) {
            values = read();
        }
        if (values.has(key)) {
            try {
                return values.get(key).getAsDouble();
            } catch (RuntimeException exception) {
                LOGGER.error("{} is not a number, using {}", key, normal);
                return normal;
            }
        }
        values.addProperty(key, normal);
        return normal;
    }

    private static Path file() {
        return Platform.getConfigFolder().resolve("magicboom-balance.json");
    }

    private static JsonObject read() {
        try {
            if (Files.exists(file())) {
                return JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            }
        } catch (Throwable exception) {
            // Also the unit tests, which run without a loader to say where the config folder is.
            LOGGER.error("Could not read the balance file, using the built-in numbers: {}", exception.toString());
            // Never written over: the owner's edits are still in it.
            broken = true;
        }
        return new JsonObject();
    }

    private static boolean broken;

    private static synchronized void write() {
        if (values == null || broken) {
            return;
        }
        try {
            Files.writeString(file(), new GsonBuilder().setPrettyPrinting().create().toJson(values));
        } catch (IOException exception) {
            LOGGER.error("Could not write {}: {}", file(), exception.getMessage());
        }
    }
}
