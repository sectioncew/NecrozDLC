package com.necrozd.client.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.necrozd.client.gui.Theme;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Store for presentation preferences: theme, language, scale, HUD positions,
 * plus arbitrary string/double/boolean data for ThemeManager and other subsystems.
 */
public final class ClientPreferences {
    private static final Logger LOGGER = LoggerFactory.getLogger("necrozd/ui");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile ClientPreferences instance;
    private static final Object LOCK = new Object();

    private Theme theme = Theme.EMERALD;
    private String language = "ru_ru";
    private double scale = 1.0;
    private final Map<String, HudPosition> hudPositions = new LinkedHashMap<>();
    private final Map<String, Double> hudScales = new LinkedHashMap<>();
    private final Map<String, Object> data = new LinkedHashMap<>();
    private Path configFile;
    private boolean dirty = false;

    public record HudPosition(double x, double y) { }
    public record Widget(double x, double y, double scale) { }

    private ClientPreferences() { }

    public static ClientPreferences get() {
        if (instance == null) {
            synchronized (LOCK) {
                if (instance == null) {
                    instance = new ClientPreferences();
                    instance.initialize();
                }
            }
        }
        return instance;
    }

    private void initialize() {
        this.configFile = FabricLoader.getInstance().getConfigDir().resolve("necrozd-ui.json");
        load();
    }

    // ===== HUD scale =====
    public double hudScale(String id) {
        return Math.max(0.60, Math.min(1.80, hudScales.getOrDefault(id, 1.0)));
    }

    public void setHudScale(String id, double value) {
        if (id == null || !id.matches("[a-z0-9_]+") || !Double.isFinite(value)) return;
        hudScales.put(id, Math.max(0.60, Math.min(1.80, Math.round(value * 20.0) / 20.0)));
        dirty = true;
    }

    /** Алиас для setHudScale — используется в Commands. */
    public void setScale(String id, double value) {
        setHudScale(id, value);
    }

    public Widget widget(String id, double defaultX, double defaultY) {
        HudPosition pos = hudPositions.get(id);
        double x = pos == null ? defaultX : pos.x();
        double y = pos == null ? defaultY : pos.y();
        return new Widget(x, y, hudScale(id));
    }

    // ===== Theme / Language / Scale =====
    public Theme theme() { return theme; }
    public String language() { return language; }
    public double scale() { return scale; }

    /** Алиас для scale() — используется в NecrozBaseScreen/NecrozScreen. */
    public double guiScale() { return scale; }

    public void setTheme(Theme t) {
        if (t != null) {
            theme = t;
            save();
        }
    }

    public void setRussian(boolean russian) {
        language = russian ? "ru_ru" : "en_us";
        save();
    }

    public void setLanguage(String lang) {
        if ("ru_ru".equals(lang) || "en_us".equals(lang)) {
            language = lang;
            save();
        }
    }

    public void setGuiScale(double value) {
        if (Double.isFinite(value)) {
            scale = Math.max(0.85, Math.min(1.30, value));
            save();
        }
    }

    public void nextTheme() {
        theme = Theme.values()[(theme.ordinal() + 1) % Theme.values().length];
        save();
    }

    public void nextLanguage() {
        language = language.equals("ru_ru") ? "en_us" : "ru_ru";
        save();
    }

    public void nextScale() {
        if (scale >= 1.20) scale = 0.85;
        else if (scale >= 1.05) scale = 1.20;
        else if (scale >= 0.95) scale = 1.05;
        else scale = 0.95;
        save();
    }

    /** Мост к новой системе тем. */
    public com.necrozd.client.gui.theme.Theme guiTheme() {
        try {
            return com.necrozd.client.gui.theme.ThemeManager.current();
        } catch (Throwable ignored) {
            return com.necrozd.client.gui.theme.Theme.MIDNIGHT;
        }
    }

    // ===== HUD positions =====
    public int hudX(String id, int defaultX, int screenWidth) {
        HudPosition position = hudPositions.get(id);
        return position == null ? defaultX : (int) Math.round(position.x() * Math.max(1, screenWidth));
    }

    public int hudY(String id, int defaultY, int screenHeight) {
        HudPosition position = hudPositions.get(id);
        return position == null ? defaultY : (int) Math.round(position.y() * Math.max(1, screenHeight));
    }

    public int hudX(String id, int defaultX, int screenWidth, int widgetWidth) {
        return Math.max(0, Math.min(Math.max(0, screenWidth - widgetWidth), hudX(id, defaultX, screenWidth)));
    }

    public int hudY(String id, int defaultY, int screenHeight, int widgetHeight) {
        return Math.max(0, Math.min(Math.max(0, screenHeight - widgetHeight), hudY(id, defaultY, screenHeight)));
    }

    public void setHudPositionTransient(String id, int x, int y, int screenWidth, int screenHeight) {
        double nx = Math.max(0.0, Math.min(1.0, x / (double) Math.max(1, screenWidth)));
        double ny = Math.max(0.0, Math.min(1.0, y / (double) Math.max(1, screenHeight)));
        hudPositions.put(id, new HudPosition(nx, ny));
        dirty = true;
    }

    public void setHudPosition(String id, int x, int y, int screenWidth, int screenHeight) {
        setHudPositionTransient(id, x, y, screenWidth, screenHeight);
        save();
    }

    public void resetHudPositions() {
        hudPositions.clear();
        hudScales.clear();
        save();
    }

    // ===== Translations =====
    public String tr(String ru, String en) {
        return language.equals("ru_ru") ? ru : en;
    }

    public String moduleName(String id, String fallback) {
        if (language.equals("en_us")) return fallback;
        return switch (id) {
            case "watermark" -> "Ватермарка";
            case "coordinates" -> "Координаты";
            case "potion_hud" -> "Эффекты зелий";
            case "target_info" -> "Информация о цели";
            case "armor_status" -> "Прочность брони";
            case "performance_monitor" -> "Монитор производительности";
            case "keystrokes" -> "Клавиши движения";
            case "auto_sprint" -> "Авто-бег";
            case "fov_changer" -> "Изменение FOV";
            case "fullbright" -> "Полная яркость";
            case "no_hurt_cam" -> "Без тряски камеры";
            default -> fallback;
        };
    }

    public String moduleDescription(String id, String fallback) {
        if (language.equals("en_us")) return fallback;
        return switch (id) {
            case "watermark" -> "Показывает логотип и версию клиента.";
            case "coordinates" -> "Показывает текущие координаты и измерение.";
            case "potion_hud" -> "Список активных эффектов и оставшегося времени.";
            case "target_info" -> "Показывает доступные данные игрока под прицелом.";
            case "armor_status" -> "Показывает прочность надетой брони.";
            case "performance_monitor" -> "Отображает FPS и использование памяти Java.";
            case "keystrokes" -> "Показывает состояние клавиш движения.";
            case "auto_sprint" -> "Автоматически включает бег при движении вперёд.";
            case "fov_changer" -> "Изменяет поле зрения в безопасных пределах.";
            case "fullbright" -> "Применяет ночное зрение для видимости в темноте.";
            case "no_hurt_cam" -> "Отключает тряску камеры при получении урона.";
            default -> fallback;
        };
    }

    // ===== Arbitrary data (ThemeManager, blur, etc.) =====
    public void setString(String key, String value) {
        if (key == null || value == null) return;
        data.put(key, value);
        dirty = true;
    }

    public String getString(String key, String defaultValue) {
        Object v = data.get(key);
        return v instanceof String s ? s : defaultValue;
    }

    public void setDouble(String key, double value) {
        if (!Double.isFinite(value)) return;
        data.put(key, value);
        dirty = true;
    }

    public double getDouble(String key, double defaultValue) {
        Object v = data.get(key);
        if (v instanceof Number n) return n.doubleValue();
        return defaultValue;
    }

    public void setBoolean(String key, boolean value) {
        data.put(key, value);
        dirty = true;
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        Object v = data.get(key);
        if (v instanceof Boolean b) return b;
        return defaultValue;
    }

    public void setInt(String key, int value) {
        data.put(key, value);
        dirty = true;
    }

    public int getInt(String key, int defaultValue) {
        Object v = data.get(key);
        if (v instanceof Number n) return n.intValue();
        return defaultValue;
    }

    // ===== Load / Save =====
    public void load() {
        if (configFile == null || !Files.isRegularFile(configFile)) return;
        try {
            if (Files.size(configFile) > 32_768L) throw new IOException("UI preferences file is too large.");
            JsonObject json = JsonParser.parseString(Files.readString(configFile, StandardCharsets.UTF_8)).getAsJsonObject();

            if (json.has("theme")) {
                try { theme = Theme.valueOf(json.get("theme").getAsString()); }
                catch (RuntimeException ignored) { theme = Theme.EMERALD; }
            }
            if (json.has("language")) {
                String value = json.get("language").getAsString();
                if (value.equals("ru_ru") || value.equals("en_us")) language = value;
            }
            if (json.has("scale")) {
                double value = json.get("scale").getAsDouble();
                if (Double.isFinite(value)) scale = Math.max(0.85, Math.min(1.30, value));
            }
            if (json.has("hudScale") && json.get("hudScale").isJsonObject()) {
                JsonObject scales = json.getAsJsonObject("hudScale");
                for (String id : scales.keySet()) {
                    if (!id.matches("[a-z0-9_]+")) continue;
                    try {
                        double sv = scales.get(id).getAsDouble();
                        if (Double.isFinite(sv)) hudScales.put(id, Math.max(0.60, Math.min(1.80, sv)));
                    } catch (RuntimeException ignored) { }
                }
            }
            if (json.has("hud") && json.get("hud").isJsonObject()) {
                JsonObject hud = json.getAsJsonObject("hud");
                for (String id : hud.keySet()) {
                    if (!id.matches("[a-z0-9_]+")) continue;
                    try {
                        JsonObject point = hud.getAsJsonObject(id);
                        double x = point.get("x").getAsDouble();
                        double y = point.get("y").getAsDouble();
                        if (Double.isFinite(x) && Double.isFinite(y)) {
                            hudPositions.put(id, new HudPosition(Math.max(0, Math.min(1, x)), Math.max(0, Math.min(1, y))));
                        }
                    } catch (RuntimeException ignored) { }
                }
            }
            if (json.has("data") && json.get("data").isJsonObject()) {
                JsonObject dataObj = json.getAsJsonObject("data");
                for (Map.Entry<String, JsonElement> entry : dataObj.entrySet()) {
                    String key = entry.getKey();
                    JsonElement el = entry.getValue();
                    if (!key.matches("[a-z0-9_]+")) continue;
                    try {
                        if (el.isJsonPrimitive()) {
                            if (el.getAsJsonPrimitive().isBoolean()) data.put(key, el.getAsBoolean());
                            else if (el.getAsJsonPrimitive().isNumber()) data.put(key, el.getAsDouble());
                            else if (el.getAsJsonPrimitive().isString()) data.put(key, el.getAsString());
                        }
                    } catch (RuntimeException ignored) { }
                }
            }
        } catch (Exception exception) {
            LOGGER.warn("UI preferences could not be loaded; defaults will be used.", exception);
        }
    }

    public void save() {
        if (configFile == null) return;
        Path temporary = configFile.resolveSibling(configFile.getFileName() + ".tmp");
        try {
            Files.createDirectories(configFile.getParent());
            JsonObject json = new JsonObject();
            json.addProperty("theme", theme.name());
            json.addProperty("language", language);
            json.addProperty("scale", scale);

            JsonObject hud = new JsonObject();
            hudPositions.forEach((id, position) -> {
                JsonObject point = new JsonObject();
                point.addProperty("x", position.x());
                point.addProperty("y", position.y());
                hud.add(id, point);
            });
            json.add("hud", hud);

            JsonObject scales = new JsonObject();
            hudScales.forEach(scales::addProperty);
            json.add("hudScale", scales);

            if (!data.isEmpty()) {
                JsonObject dataObj = new JsonObject();
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    Object v = entry.getValue();
                    if (v instanceof Boolean b) dataObj.addProperty(entry.getKey(), b);
                    else if (v instanceof Number n) dataObj.addProperty(entry.getKey(), n);
                    else if (v instanceof String s) dataObj.addProperty(entry.getKey(), s);
                }
                json.add("data", dataObj);
            }

            Files.writeString(temporary, GSON.toJson(json), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, configFile,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, configFile, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } catch (IOException exception) {
            LOGGER.error("Could not save UI preferences.", exception);
            try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
        }
    }

    public void flush(boolean force) {
        if (force || dirty) save();
    }

    public boolean isDirty() { return dirty; }
}