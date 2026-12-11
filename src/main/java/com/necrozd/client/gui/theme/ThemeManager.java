package com.necrozd.client.gui.theme;

import com.necrozd.client.core.ClientPreferences;

public final class ThemeManager {
    private static Theme current = Theme.MIDNIGHT;
    private static float blurStrength = 8.0f;
    private static boolean blurEnabled = true;

    private ThemeManager() {}

    public static Theme current() { return current; }

    public static void set(Theme theme) {
        if (theme != null) {
            current = theme;
            try { ClientPreferences.get().setString("theme", theme.id); } catch (Throwable ignored) {}
        }
    }

    public static void load() {
        try {
            String id = ClientPreferences.get().getString("theme", "midnight");
            current = Theme.byId(id);
            blurStrength = (float) ClientPreferences.get().getDouble("blur_strength", 8.0);
            blurEnabled = ClientPreferences.get().getBoolean("blur_enabled", true);
        } catch (Throwable e) {
            current = Theme.MIDNIGHT; blurStrength = 8.0f; blurEnabled = true;
        }
    }

    public static float blurStrength() { return blurStrength; }
    public static void setBlurStrength(float v) {
        blurStrength = Math.max(0, Math.min(20, v));
        try { ClientPreferences.get().setDouble("blur_strength", blurStrength); } catch (Throwable ignored) {}
    }

    public static boolean blurEnabled() { return blurEnabled; }
    public static void setBlurEnabled(boolean v) {
        blurEnabled = v;
        try { ClientPreferences.get().setBoolean("blur_enabled", v); } catch (Throwable ignored) {}
    }

    public static void cycle(int direction) {
        Theme[] themes = Theme.values();
        int idx = 0;
        for (int i = 0; i < themes.length; i++) if (themes[i] == current) { idx = i; break; }
        idx = ((idx + direction) % themes.length + themes.length) % themes.length;
        set(themes[idx]);
    }
}
