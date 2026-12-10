package com.necrozd.client.gui;

public final class Palette {

    public static final int VOID = 0xFF000000;
    public static final int BG_TOP = 0xFF050507;
    public static final int BG_BOTTOM = 0xFF0A0A0D;
    public static final int PLATE = 0xF20C0C10;
    public static final int PLATE_SOFT = 0xE6101014;
    public static final int BORDER = 0xFF1E1E24;
    public static final int BORDER_HI = 0xFF33333C;

    public static final int TEXT = 0xFFF2F2F5;
    public static final int TEXT_DIM = 0xFF8B8B96;
    public static final int TEXT_FAINT = 0xFF55555F;

    public static final int SILVER = 0xFFD8D8E2;
    public static final int STEEL = 0xFF6E6E7C;
    public static final int GRAPHITE = 0xFF2A2A32;

    public static final int ACCENT_A = 0xFF7B2CBF;
    public static final int ACCENT_B = 0xFF3A86FF;
    public static final int ACCENT_FROM = ACCENT_A;
    public static final int ACCENT_TO = ACCENT_B;

    public static final int GOOD = 0xFF4ADE80;
    public static final int WARN = 0xFFFACC15;
    public static final int BAD = 0xFFF87171;

    private Palette() {
    }

    public static int alpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
    }

    public static int fade(int color, float factor) {
        int a = Math.round(((color >>> 24) & 0xFF) * Math.max(0.0F, Math.min(1.0F, factor)));
        return (a << 24) | (color & 0xFFFFFF);
    }

    public static int gray(int value) {
        int v = Math.max(0, Math.min(255, value));
        return 0xFF000000 | (v << 16) | (v << 8) | v;
    }

    public static int mix(int from, int to, float t) {
        float k = Math.max(0.0F, Math.min(1.0F, t));
        int a = Math.round(((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * k);
        int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * k);
        int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * k);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * k);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int accent(float t) {
        return mix(ACCENT_A, ACCENT_B, t);
    }
}