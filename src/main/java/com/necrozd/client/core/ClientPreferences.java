package com.necrozd.client.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.gui.Theme;
import com.necrozd.client.util.SafeFiles;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** UI-only preferences, stored separately from module settings. Lazy, thread-safe singleton. */
public final class ClientPreferences {

    public static final double[] SCALES = {0.85D, 0.95D, 1.05D, 1.20D};
    public static final double MIN_WIDGET_SCALE = 0.60D;
    public static final double MAX_WIDGET_SCALE = 1.80D;

    private static final int SCHEMA = 1;
    private static final long MAX_FILE_BYTES = 128L * 1024L;
    private static final long SAVE_DEBOUNCE_MS = 750L;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static volatile ClientPreferences instance;

    private final Map<String, Widget> widgets = new HashMap<>();

    private Theme theme = Theme.MIDNIGHT;
    private boolean russian = true;
    private int scaleIndex = 2;
    private boolean snapGrid;

    private volatile boolean dirty;
    private long lastSave;
    private Path file;

    private ClientPreferences() {
    }

    public static ClientPreferences get() {
        ClientPreferences local = instance;
        if (local == null) {
            synchronized (ClientPreferences.class) {
                local = instance;
                if (local == null) {
                    local = new ClientPreferences();
                    instance = local;
                }
            }
        }
        return local;
    }

    /** Normalized widget placement; survives resolution and GUI-scale changes. */
    public static final class Widget {
        public double x;
        public double y;
        public double scale = 1.0D;

        Widget(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }

    public Widget widget(String key, double defaultX, double defaultY) {
        return widgets.computeIfAbsent(key, k -> new Widget(clamp01(defaultX), clamp01(defaultY)));
    }

    public void setPosition(String key, double x, double y) {
        Widget widget = widgets.get(key);
        if (widget == null || !Double.isFinite(x) || !Double.isFinite(y)) {
            return;
        }
        widget.x = clamp01(x);
        widget.y = clamp01(y);
        dirty = true;
    }

    public void setScale(String key, double scale) {
        Widget widget = widgets.get(key);
        if (widget == null || !Double.isFinite(scale)) {
            return;
        }
        widget.scale = Math.max(MIN_WIDGET_SCALE, Math.min(MAX_WIDGET_SCALE, scale));
        dirty = true;
    }

    public void resetLayouts() {
        widgets.clear();
        dirty = true;
    }

    private static double clamp01(double value) {
        return Double.isFinite(value) ? Math.max(0.0D, Math.min(1.0D, value)) : 0.0D;
    }

    public Theme theme() {
        return theme;
    }

    public void setTheme(Theme value) {
        if (value != null && value != theme) {
            theme = value;
            dirty = true;
        }
    }

    public boolean isRussian() {
        return russian;
    }

    public void setRussian(boolean value) {
        if (russian != value) {
            russian = value;
            Lang.setRussian(value);
            dirty = true;
        }
    }

    public double guiScale() {
        return SCALES[scaleIndex];
    }

    public void nextScale() {
        scaleIndex = (scaleIndex + 1) % SCALES.length;
        dirty = true;
    }

    public boolean isSnapGrid() {
        return snapGrid;
    }

    public void setSnapGrid(boolean value) {
        if (snapGrid != value) {
            snapGrid = value;
            dirty = true;
        }
    }

    private Path file() {
        if (file == null) {
            file = FabricLoader.getInstance().getConfigDir().resolve("necrozd").resolve("ui.json");
        }
        return file;
    }

    public void markDirty() {
        dirty = true;
    }

    public synchronized void load() {
        Lang.setRussian(russian);
        Path path = file();
        if (!Files.exists(path)) {
            dirty = true;
            return;
        }
        try {
            JsonObject root = JsonParser.parseString(SafeFiles.readLimited(path, MAX_FILE_BYTES))
                    .getAsJsonObject();
            int schema = root.has("schema") && root.get("schema").isJsonPrimitive()
                    ? root.get("schema").getAsInt() : 1;
            if (schema > SCHEMA) {
                NecrozDLCClient.LOGGER.warn("[necrozd] ui.json schema {} is newer than supported", schema);
                return;
            }
            if (root.has("theme") && root.get("theme").isJsonPrimitive()) {
                theme = Theme.byName(root.get("theme").getAsString());
            }
            if (root.has("russian") && root.get("russian").isJsonPrimitive()) {
                russian = root.get("russian").getAsBoolean();
                Lang.setRussian(russian);
            }
            if (root.has("scaleIndex") && root.get("scaleIndex").isJsonPrimitive()) {
                scaleIndex = Math.max(0, Math.min(SCALES.length - 1, root.get("scaleIndex").getAsInt()));
            }
            if (root.has("snapGrid") && root.get("snapGrid").isJsonPrimitive()) {
                snapGrid = root.get("snapGrid").getAsBoolean();
            }
            JsonElement layout = root.get("widgets");
            if (layout != null && layout.isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : layout.getAsJsonObject().entrySet()) {
                    if (!entry.getValue().isJsonObject()) {
                        continue;
                    }
                    JsonObject object = entry.getValue().getAsJsonObject();
                    Widget widget = widget(entry.getKey(), 0.01D, 0.01D);
                    widget.x = clamp01(readDouble(object, "x", widget.x));
                    widget.y = clamp01(readDouble(object, "y", widget.y));
                    widget.scale = Math.max(MIN_WIDGET_SCALE,
                            Math.min(MAX_WIDGET_SCALE, readDouble(object, "scale", 1.0D)));
                }
            }
            dirty = false;
            lastSave = Util.getMeasuringTimeMs();
        } catch (Exception e) {
            NecrozDLCClient.LOGGER.error("[necrozd] ui.json could not be read, keeping defaults", e);
            SafeFiles.quarantine(path);
            dirty = true;
        }
    }

    private static double readDouble(JsonObject object, String key, double fallback) {
        JsonElement element = object.get(key);
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            double value = element.getAsDouble();
            if (Double.isFinite(value)) {
                return value;
            }
        }
        return fallback;
    }

    public void flush(boolean force) {
        if (!dirty) {
            return;
        }
        long now = Util.getMeasuringTimeMs();
        if (!force && now - lastSave < SAVE_DEBOUNCE_MS) {
            return;
        }
        save();
    }

    public synchronized void save() {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("schema", SCHEMA);
            root.addProperty("theme", theme.name());
            root.addProperty("russian", russian);
            root.addProperty("scaleIndex", scaleIndex);
            root.addProperty("snapGrid", snapGrid);

            JsonObject layout = new JsonObject();
            for (Map.Entry<String, Widget> entry : widgets.entrySet()) {
                JsonObject object = new JsonObject();
                object.addProperty("x", entry.getValue().x);
                object.addProperty("y", entry.getValue().y);
                object.addProperty("scale", entry.getValue().scale);
                layout.add(entry.getKey(), object);
            }
            root.add("widgets", layout);

            SafeFiles.atomicWrite(file(), GSON.toJson(root));
            dirty = false;
            lastSave = Util.getMeasuringTimeMs();
        } catch (Exception e) {
            NecrozDLCClient.LOGGER.error("[necrozd] ui.json save failed", e);
        }
    }
}