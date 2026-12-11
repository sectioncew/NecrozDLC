package com.necrozd.client.gui;

/**
 * Legacy theme enum — используется старыми компонентами (Gui, NecrozScreen,
 * ModuleSettingsScreen, HudDraw, Notifications, PerfSampler).
 * Новая система тем находится в com.necrozd.client.gui.theme.Theme.
 */
public enum Theme {
    EMERALD("Emerald", 0xFF8DEB9D, 0xE911171B, 0xF0182228),
    VIOLET("Violet",  0xFFB69CFF, 0xE912101B, 0xF01D1928),
    OCEAN("Ocean",   0xFF67C9F5, 0xE910171F, 0xF0182530),
    AMBER("Amber",   0xFFFFC46B, 0xE91A1510, 0xF0252018),
    CRIMSON("Crimson", 0xFFFF7185, 0xE9181015, 0xF022171E),
    ICE("Ice",       0xFF9BE7E5, 0xE910181B, 0xF0182528);

    // ===== Статические константы (Theme.TEXT и т.д.) =====
    public static final int TEXT = 0xFFF0F0F8;
    public static final int TEXT_DIM = 0xFFA0A0B0;
    public static final int TEXT_FAINT = 0xFF606070;
    public static final int GOOD = 0xFF4ADE80;
    public static final int WARN = 0xFFFACC15;
    public static final int BAD = 0xFFF87171;
    public static final int BORDER = 0xFF2A2A3F;
    public static final int BORDER_HI = 0xFF3A3A5F;
    public static final int GRAPHITE = 0xFF1A1A2E;
    public static final int SILVER = 0xFFC0C0D0;
    public static final int STEEL = 0xFF6E6E7C;
    public static final int VOID = 0xFF000000;
    public static final int PLATE = 0xFF1A1A24;
    public static final int PANEL_BG = 0xFF14141C;
    public static final int TRACK = 0xFF2A2A3F;
    public static final int ROW_BG = 0xFF14141C;

    private final String label;
    public final int accentColor;
    public final int background;
    public final int panel;

    Theme(String label, int accentColor, int background, int panel) {
        this.label = label;
        this.accentColor = accentColor;
        this.background = background;
        this.panel = panel;
    }

    // ===== Instance accessors =====

    /** Человекочитаемое имя темы. */
    public String label() {
        return label;
    }

    /** Основной акцентный цвет. */
    public int accent() {
        return accentColor;
    }

    /** Приглушённый акцент (для градиентов и второстепенных элементов). */
    public int accentDim() {
        return blend(accentColor, 0xFF0A0A12, 0.55f);
    }

    /** Цвет фона экрана. */
    public int background() {
        return background;
    }

    /** Базовый цвет панели. */
    public int panel() {
        return panel;
    }

    /** Верхняя часть градиента панели (чуть светлее). */
    public int panelTop() {
        int c = blend(panel, 0xFFFFFFFF, 0.06f);
        return (panel & 0xFF000000) | (c & 0x00FFFFFF);
    }

    /** Нижняя часть градиента панели (чуть темнее). */
    public int panelBottom() {
        int c = blend(panel, 0xFF000000, 0.22f);
        return (panel & 0xFF000000) | (c & 0x00FFFFFF);
    }

    /** Цвет границы панели ( непрозрачный, HudDraw сам применит alpha). */
    public int border() {
        int c = blend(panel, 0xFFFFFFFF, 0.16f);
        return 0xFF000000 | (c & 0x00FFFFFF);
    }

    /** Градиент акцента к белому (для нового кода). */
    public int accent(float t) {
        return blend(accentColor, TEXT, Math.max(0f, Math.min(1f, t)));
    }

    // ===== Convenience instance accessors к статическим константам =====
    public int text() { return TEXT; }
    public int textDim() { return TEXT_DIM; }
    public int textFaint() { return TEXT_FAINT; }
    public int good() { return GOOD; }
    public int warn() { return WARN; }
    public int bad() { return BAD; }

    // ===== Утилиты =====

    /** ARGB-интерполяция между двумя цветами. */
    private static int blend(int a, int b, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int aa = (a >>> 24) & 0xFF, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int na = Math.round(aa + (ba - aa) * k);
        int nr = Math.round(ar + (br - ar) * k);
        int ng = Math.round(ag + (bg - ag) * k);
        int nb = Math.round(ab + (bb - ab) * k);
        return (na << 24) | (nr << 16) | (ng << 8) | nb;
    }

    public static Theme byId(String id) {
        if (id == null) return EMERALD;
        for (Theme t : values()) {
            if (t.name().equalsIgnoreCase(id) || t.label.equalsIgnoreCase(id)) return t;
        }
        return EMERALD;
    }
}