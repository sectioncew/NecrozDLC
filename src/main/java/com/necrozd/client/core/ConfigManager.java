package com.necrozd.client.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.util.SafeFiles;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Versioned module config. Presentation preferences live in ClientPreferences, not here.
 * Nothing but module state and setting values is ever written.
 */
public final class ConfigManager {

    public static final int SCHEMA = 2;
    private static final long MAX_FILE_BYTES = 256L * 1024L;
    private static final long SAVE_DEBOUNCE_MS = 750L;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static ModuleManager bound;
    private static Path file;
    private static volatile boolean dirty;
    private static boolean foreignSchema;
    private static long lastSave;

    private ConfigManager() {
    }

    private static Path file() {
        if (file == null) {
            file = FabricLoader.getInstance().getConfigDir().resolve("necrozd").resolve("modules.json");
        }
        return file;
    }

    public static void markDirty() {
        dirty = true;
    }

    public static synchronized void load(ModuleManager manager) {
        bound = manager;
        manager.setPersistenceHook(ConfigManager::markDirty);
        foreignSchema = false;

        Path path = file();
        if (!Files.exists(path)) {
            dirty = true; // write defaults on first flush
            return;
        }

        try {
            String text = SafeFiles.readLimited(path, MAX_FILE_BYTES);
            JsonElement root = JsonParser.parseString(text);
            if (!root.isJsonObject()) {
                throw new IllegalStateException("config root is not an object");
            }
            JsonObject object = root.getAsJsonObject();
            int schema = readInt(object, "schema", 1);
            if (schema > SCHEMA) {
                foreignSchema = true;
                NecrozDLCClient.LOGGER.warn(
                        "[necrozd] config schema {} is newer than supported {}; leaving the file untouched",
                        schema, SCHEMA);
                return;
            }

            int applied = 0;
            int rejected = 0;
            JsonElement modulesElement = object.get("modules");
            if (modulesElement != null && modulesElement.isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : modulesElement.getAsJsonObject().entrySet()) {
                    Module module = manager.byId(entry.getKey());
                    if (module == null || !entry.getValue().isJsonObject()) {
                        rejected++;
                        continue;
                    }
                    JsonObject moduleObject = entry.getValue().getAsJsonObject();
                    JsonElement enabled = moduleObject.get("enabled");
                    if (enabled != null && enabled.isJsonPrimitive()
                            && enabled.getAsJsonPrimitive().isBoolean()) {
                        module.setEnabled(enabled.getAsBoolean());
                    }
                    JsonElement settingsElement = moduleObject.get("settings");
                    if (settingsElement != null && settingsElement.isJsonObject()) {
                        for (Map.Entry<String, JsonElement> settingEntry
                                : settingsElement.getAsJsonObject().entrySet()) {
                            Setting setting = module.getSetting(settingEntry.getKey());
                            if (setting != null && setting.read(settingEntry.getValue())) {
                                applied++;
                            } else {
                                rejected++;
                            }
                        }
                    }
                }
            }
            NecrozDLCClient.LOGGER.info("[necrozd] config loaded: {} setting(s) applied, {} rejected",
                    applied, rejected);
            dirty = false;
            lastSave = Util.getMeasuringTimeMs();
        } catch (Exception e) {
            NecrozDLCClient.LOGGER.error("[necrozd] config could not be read, keeping defaults", e);
            SafeFiles.quarantine(path);
            dirty = true;
        }
    }

    private static int readInt(JsonObject object, String key, int fallback) {
        JsonElement element = object.get(key);
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            return element.getAsInt();
        }
        return fallback;
    }

    public static void flush(boolean force) {
        if (!dirty || bound == null) {
            return;
        }
        long now = Util.getMeasuringTimeMs();
        if (!force && now - lastSave < SAVE_DEBOUNCE_MS) {
            return;
        }
        save();
    }

    public static synchronized void save() {
        if (bound == null || foreignSchema) {
            return;
        }
        try {
            JsonObject root = new JsonObject();
            root.addProperty("schema", SCHEMA);
            root.addProperty("mod", NecrozDLCClient.getVersion());

            JsonObject modules = new JsonObject();
            for (Module module : bound.all()) {
                JsonObject moduleObject = new JsonObject();
                moduleObject.addProperty("enabled", module.isEnabled());
                JsonObject settings = new JsonObject();
                for (Setting setting : module.getSettings()) {
                    settings.add(setting.getId(), setting.write());
                }
                moduleObject.add("settings", settings);
                modules.add(module.getId(), moduleObject);
            }
            root.add("modules", modules);

            SafeFiles.atomicWrite(file(), GSON.toJson(root));
            dirty = false;
            lastSave = Util.getMeasuringTimeMs();
        } catch (Exception e) {
            NecrozDLCClient.LOGGER.error("[necrozd] config save failed", e);
        }
    }
}