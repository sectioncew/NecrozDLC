package com.necrozd.client.gui;

import com.necrozd.client.core.Lang;

public enum Theme {

    MIDNIGHT("Midnight", "Полночь",
            0xFF8B5CF6, 0xFF6D28D9, 0xF214121C, 0xF20B0A12, 0xFF2A2440),
    CRIMSON("Crimson", "Багровый",
            0xFFFF4D6D, 0xFFBE123C, 0xF21A1013, 0xF20E080A, 0xFF3A2226),
    AQUA("Aqua", "Аква",
            0xFF22D3EE, 0xFF0E7490, 0xF20E1A1E, 0xF2081014, 0xFF1E3A44),
    EMERALD("Emerald", "Изумруд",
            0xFF34D399, 0xFF047857, 0xF20E1A15, 0xF208120C, 0xFF1E3A30),
    AMBER("Amber", "Янтарь",
            0xFFFBBF24, 0xFFB45309, 0xF21A160E, 0xF20F0C06, 0xFF3A3020),
    MONO("Mono", "Моно",
            0xFFE5E7EB, 0xFF9CA3AF, 0xF216161A, 0xF20C0C10, 0xFF2E2E36);

    public static final int TEXT = 0xFFF5F5F7;
    public static final int TEXT_DIM = 0xFFA1A1AA;
    public static final int GOOD = 0xFF4ADE80;
    public static final int WARN = 0xFFFACC15;
    public static final int BAD = 0xFFF87171;

    private final String en;
    private final String ru;
    private final int accent;
    private final int accentDim;
    private final int panelTop;
    private final int panelBottom;
    private final int border;

    Theme(String en, String ru, int accent, int accentDim, int panelTop, int panelBottom, int border) {
        this.en = en;
        this.ru = ru;
        this.accent = accent;
        this.accentDim = accentDim;
        this.panelTop = panelTop;
        this.panelBottom = panelBottom;
        this.border = border;
    }

    public String label() {
        return Lang.get(en, ru);
    }

    public int accent() {
        return accent;
    }

    public int accentDim() {
        return accentDim;
    }

    public int panelTop() {
        return panelTop;
    }

    public int panelBottom() {
        return panelBottom;
    }

    public int border() {
        return border;
    }

    public Theme next() {
        Theme[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static Theme byName(String name) {
        if (name != null) {
            for (Theme theme : values()) {
                if (theme.name().equalsIgnoreCase(name.trim())) {
                    return theme;
                }
            }
        }
        return MIDNIGHT;
    }
}