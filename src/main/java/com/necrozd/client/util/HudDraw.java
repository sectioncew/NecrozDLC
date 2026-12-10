package com.necrozd.client.util;

import com.necrozd.client.gui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/** Shared HUD/GUI primitives. Premium glass panel style; allocation-free render path. */
public final class HudDraw {

    private static String lastGradientSource;
    private static String[] lastGradientParts;

    private static boolean captureArmed;
    private static boolean captured;
    private static int capturedX;
    private static int capturedY;
    private static int capturedWidth;
    private static int capturedHeight;

    private HudDraw() {
    }

    public static void armWidgetCapture() {
        captureArmed = true;
        captured = false;
    }

    public static void disarmWidgetCapture() {
        captureArmed = false;
    }

    public static boolean hasCapturedWidget() {
        return captured;
    }

    public static int capturedX() {
        return capturedX;
    }

    public static int capturedY() {
        return capturedY;
    }

    public static int capturedWidth() {
        return capturedWidth;
    }

    public static int capturedHeight() {
        return capturedHeight;
    }

    public static TextRenderer font() {
        return MinecraftClient.getInstance().textRenderer;
    }

    public static int textWidth(String text) {
        return font().getWidth(text);
    }

    public static int textHeight() {
        return font().fontHeight;
    }

    public static int alpha(int argb, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (argb & 0xFFFFFF);
    }

    private static int scaleAlpha(int argb, int percent) {
        return ((argb >>> 24) * Math.max(0, Math.min(100, percent))) / 100;
    }

    public static int blend(int from, int to, float ratio) {
        float t = Math.max(0.0F, Math.min(1.0F, ratio));
        int a = (int) (((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
        int r = (int) (((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
        int g = (int) (((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
        int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int text(DrawContext context, String value, int x, int y, int color, boolean shadow) {
        return context.drawText(font(), value, x, y, color, shadow);
    }

    /**
     * Premium glass panel: gradient body, 1px rounded corners, inner top highlight,
     * crisp border and a neon hairline along the bottom edge.
     */
    public static void panel(DrawContext context, int x, int y, int width, int height,
                             Theme theme, int opacityPercent) {
        if (width < 3 || height < 3) {
            return;
        }
        if (captureArmed && !captured) {
            capturedX = x;
            capturedY = y;
            capturedWidth = width;
            capturedHeight = height;
            captured = true;
        }

        int top = alpha(theme.panelTop(), scaleAlpha(theme.panelTop(), opacityPercent));
        int bottom = alpha(theme.panelBottom(), scaleAlpha(theme.panelBottom(), opacityPercent));
        int border = alpha(theme.border(),
                Math.min(255, scaleAlpha(theme.border(), opacityPercent) + 45));

        context.fillGradient(x + 1, y, x + width - 1, y + height, top, bottom);
        context.fill(x + 1, y + 1, x + width - 1, y + 2, alpha(0xFFFFFF, 12));
        context.fill(x + 1, y + 1, x + 2, y + height - 1, alpha(0xFFFFFF, 6));

        context.fill(x + 1, y, x + width - 1, y + 1, border);
        context.fill(x + 1, y + height - 1, x + width - 1, y + height, border);
        context.fill(x, y + 1, x + 1, y + height - 1, border);
        context.fill(x + width - 1, y + 1, x + width, y + height - 1, border);

        int hairline = alpha(theme.accent(), Math.round(scaleAlpha(theme.accent(), opacityPercent) * 0.45F));
        context.fillGradient(x + 2, y + height - 2, x + width - 2, y + height - 1, hairline, hairline);
    }

    public static void accentEdge(DrawContext context, int x, int y, int height, Theme theme) {
        if (height < 6) {
            return;
        }
        context.fillGradient(x + 1, y + 2, x + 3, y + height - 2, theme.accent(), theme.accentDim());
    }

    public static void separator(DrawContext context, int x, int y, int height, Theme theme) {
        context.fill(x, y + 2, x + 1, y + height - 2, alpha(theme.border(), 190));
    }

    public static void gradientText(DrawContext context, String value, int x, int y,
                                    int from, int to, boolean shadow) {
        if (value == null || value.isEmpty()) {
            return;
        }
        String[] parts = lastGradientParts;
        if (!value.equals(lastGradientSource) || parts == null || parts.length != value.length()) {
            parts = new String[value.length()];
            for (int i = 0; i < value.length(); i++) {
                parts[i] = String.valueOf(value.charAt(i));
            }
            lastGradientSource = value;
            lastGradientParts = parts;
        }
        int cursor = x;
        int last = Math.max(1, value.length() - 1);
        for (int i = 0; i < parts.length; i++) {
            cursor += context.drawText(font(), parts[i], cursor, y, blend(from, to, i / (float) last), shadow);
        }
    }

    public static int chipWidth(String label, String value) {
        int width = 6;
        if (label != null && !label.isEmpty()) {
            width += textWidth(label) + 3;
        }
        return width + textWidth(value) + 1;
    }

    public static int chip(DrawContext context, int x, int y, int height,
                           String label, String value, int valueColor, Theme theme, boolean shadow) {
        int width = chipWidth(label, value);
        context.fill(x, y + 1, x + width, y + height - 1, alpha(theme.accent(), 26));
        context.fill(x, y + 1, x + 1, y + height - 1, alpha(theme.accent(), 70));
        int cursor = x + 3;
        int textY = y + (height - 8) / 2;
        if (label != null && !label.isEmpty()) {
            text(context, label, cursor, textY, Theme.TEXT_DIM, shadow);
            cursor += textWidth(label) + 3;
        }
        text(context, value, cursor, textY, valueColor, shadow);
        return width;
    }

    public static void bar(DrawContext context, int x, int y, int width, int height,
                           double fraction, int color, int background) {
        context.fill(x, y, x + width, y + height, background);
        int filled = (int) Math.round(Math.max(0.0D, Math.min(1.0D, fraction)) * (width - 2));
        if (filled > 0) {
            context.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, color);
        }
    }

    public static void logo(DrawContext context, int x, int y, int size, Theme theme) {
        if (size < 6) {
            return;
        }
        context.fill(x + 1, y, x + size - 1, y + size, alpha(theme.accent(), 34));
        context.fill(x, y + 1, x + size, y + size - 1, alpha(theme.accent(), 34));
        int pad = Math.max(2, size / 5);
        int inner = size - pad * 2;
        if (inner < 3) {
            return;
        }
        int bar = Math.max(1, inner / 4);
        int top = y + pad;
        int left = x + pad;
        int right = x + size - pad - bar;
        context.fill(left, top, left + bar, top + inner, theme.accent());
        context.fill(right, top, right + bar, top + inner, theme.accent());
        for (int i = 0; i < inner; i++) {
            int dx = left + Math.round((inner - bar) * (i / (float) (inner - 1)));
            context.fill(dx, top + i, dx + bar, top + i + 1,
                    blend(theme.accent(), theme.accentDim(), i / (float) inner));
        }
    }

    public static void outline(DrawContext context, int x, int y, int width, int height, int color) {
        context.fill(x, y, x + width, y + 1, color);
        context.fill(x, y + height - 1, x + width, y + height, color);
        context.fill(x, y + 1, x + 1, y + height - 1, color);
        context.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    public static int anchorX(double normalized, int width, int screenWidth) {
        int value = (int) Math.round(normalized * screenWidth);
        return Math.max(2, Math.min(Math.max(2, screenWidth - width - 2), value));
    }

    public static int anchorY(double normalized, int height, int screenHeight) {
        int value = (int) Math.round(normalized * screenHeight);
        return Math.max(2, Math.min(Math.max(2, screenHeight - height - 2), value));
    }
}