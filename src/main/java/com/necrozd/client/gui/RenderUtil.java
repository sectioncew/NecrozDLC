package com.necrozd.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class RenderUtil {

    public static final int TEXT = 0xFFF0F0F5;
    public static final int TEXT_DIM = 0xFF8A8A99;
    public static final int TEXT_FAINT = 0xFF505060;
    public static final int TRACK = 0xFF2A2A38;
    public static final int ROW_BG = 0xFF14141C;
    public static final int ACCENT_FROM = 0xFF7B2CBF;
    public static final int ACCENT_TO = 0xFF3A86FF;
    public static final int BG_TOP = 0xFF08080D;
    public static final int BG_BOTTOM = 0xFF0D0D14;
    public static final int PANEL_BG = 0xFF14141C;
    public static final int PANEL_HEADER = 0xFF1A1A24;
    public static final int BORDER = 0xFF2A2A38;
    public static final int BORDER_HI = 0xFF3A3A4A;
    public static final int GRAPHITE = 0xFF1A1A2E;
    public static final int SILVER = 0xFFC0C0D0;

    private static final Map<String, Float> animations = new HashMap<>();
    private static final List<Ripple> ripples = new ArrayList<>();
    private static final Map<String, String> TRUNCATED = new HashMap<>();

    private RenderUtil() {}

    public static TextRenderer font() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client != null ? client.textRenderer : null;
    }

    public static int width(String text) {
        TextRenderer font = font();
        return font != null ? font.getWidth(text) : 0;
    }

    public static void text(DrawContext context, String text, int x, int y, int color) {
        text(context, text, x, y, color, false);
    }

    public static void text(DrawContext context, String text, int x, int y, int color, boolean shadow) {
        TextRenderer font = font();
        if (font != null && text != null && !text.isEmpty()) {
            context.drawText(font, text, x, y, color, shadow);
        }
    }

    public static String truncate(String text, int maxWidth) {
        TextRenderer font = font();
        if (font == null || text == null || text.isEmpty()) return "";
        if (font.getWidth(text) <= maxWidth) return text;
        String key = maxWidth + "|" + text;
        String cached = TRUNCATED.get(key);
        if (cached != null) return cached;

        String ellipsis = "...";
        int ellipsisWidth = font.getWidth(ellipsis);
        int available = Math.max(0, maxWidth - ellipsisWidth);
        if (available <= 0) return ellipsis;

        StringBuilder result = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            String test = result.toString() + text.charAt(i);
            if (font.getWidth(test) > available) break;
            result.append(text.charAt(i));
        }

        String truncated = result.toString() + ellipsis;
        if (TRUNCATED.size() > 512) TRUNCATED.clear();
        TRUNCATED.put(key, truncated);
        return truncated;
    }

    // === Color utilities (manual, no ColorHelper.Argb dependency) ===
    public static int withAlpha(int color, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int alpha(int color, int alpha) {
        return withAlpha(color, alpha);
    }

    public static int scaleAlpha(int color, float factor) {
        int a = (color >>> 24) & 0xFF;
        int newAlpha = Math.max(0, Math.min(255, Math.round(a * factor)));
        return (color & 0x00FFFFFF) | (newAlpha << 24);
    }

    public static int lerpColor(int color1, int color2, float progress) {
        float p = Math.max(0, Math.min(1, progress));
        int a1 = (color1 >>> 24) & 0xFF, r1 = (color1 >> 16) & 0xFF, g1 = (color1 >> 8) & 0xFF, b1 = color1 & 0xFF;
        int a2 = (color2 >>> 24) & 0xFF, r2 = (color2 >> 16) & 0xFF, g2 = (color2 >> 8) & 0xFF, b2 = color2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * p);
        int r = (int) (r1 + (r2 - r1) * p);
        int g = (int) (g1 + (g2 - g1) * p);
        int b = (int) (b1 + (b2 - b1) * p);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int accent(float progress) {
        return lerpColor(ACCENT_FROM, ACCENT_TO, progress);
    }

    // === Animations ===
    public static float approach(float current, float target, float delta, float speed) {
        if (!Float.isFinite(delta) || delta <= 0.0F) return current;
        float factor = 1.0F - (float) Math.exp(-speed * delta);
        float next = current + (target - current) * factor;
        return Math.abs(next - target) < 0.001F ? target : next;
    }

    // Overload for 3 params (ArrayListModule compatibility)
    public static float animate(String key, float target, float speed) {
        float delta = 0.016F; // ~60fps fallback
        return animate(key, target, speed, delta);
    }

    public static float animate(String key, float target, float speed, float deltaSeconds) {
        Float current = animations.get(key);
        if (current == null) current = 0.0F;
        if (!Float.isFinite(deltaSeconds) || deltaSeconds <= 0.0F) return current;
        float factor = 1.0F - (float) Math.exp(-speed * deltaSeconds);
        float next = current + (target - current) * factor;
        if (Math.abs(next - target) < 0.001F) next = target;
        animations.put(key, next);
        return next;
    }

    public static float easeOutCubic(float t) {
        float k = Math.max(0, Math.min(1, t));
        float inv = 1.0f - k;
        return 1.0f - inv * inv * inv;
    }

    public static float easeInOutCubic(float t) {
        float k = Math.max(0, Math.min(1, t));
        return k < 0.5f ? 4.0f * k * k * k : 1.0f - (float) Math.pow(-2.0f * k + 2.0f, 3.0f) / 2.0f;
    }

    public static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    public static void roundRect(DrawContext context, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0 || (color >>> 24) == 0) return;
        radius = Math.max(0, Math.min(radius, Math.min(width / 2, height / 2)));
        if (radius == 0) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }
        context.fill(x + radius, y, x + width - radius, y + height, color);
        context.fill(x, y + radius, x + radius, y + height - radius, color);
        context.fill(x + width - radius, y + radius, x + width, y + height - radius, color);

        int alpha = (color >>> 24) & 0xFF;
        for (int j = 0; j < radius; j++) {
            double dy = radius - j - 0.5D;
            double dx = radius - Math.sqrt(Math.max(0.0D, (double) radius * radius - dy * dy));
            int ins = (int) Math.floor(dx);
            float edge = (float) (1.0D - (dx - ins));
            int left = x + ins + 1;
            int right = x + width - ins - 1;
            int topY = y + j;
            int bottomY = y + height - 1 - j;
            if (right > left) {
                context.fill(left, topY, right, topY + 1, color);
                context.fill(left, bottomY, right, bottomY + 1, color);
            }
            if (edge > 0.01F) {
                int edgeColor = withAlpha(color, Math.round(alpha * edge));
                if ((edgeColor >>> 24) > 0) {
                    context.fill(x + ins, topY, x + ins + 1, topY + 1, edgeColor);
                    context.fill(right, topY, right + 1, topY + 1, edgeColor);
                    context.fill(x + ins, bottomY, x + ins + 1, bottomY + 1, edgeColor);
                    context.fill(right, bottomY, right + 1, bottomY + 1, edgeColor);
                }
            }
        }
    }

    public static void roundBorder(DrawContext context, int x, int y, int width, int height, int radius, int color) {
        if (width <= 2 || height <= 2) return;
        radius = Math.max(0, Math.min(radius, Math.min(width / 2, height / 2)));
        context.fill(x + radius, y, x + width - radius, y + 1, color);
        context.fill(x + radius, y + height - 1, x + width - radius, y + height, color);
        context.fill(x, y + radius, x + 1, y + height - radius, color);
        context.fill(x + width - 1, y + radius, x + width, y + height - radius, color);
        if (radius > 0) {
            context.fill(x, y, x + 1, y + 1, color);
            context.fill(x + width - 1, y, x + width, y + 1, color);
            context.fill(x, y + height - 1, x + 1, y + height, color);
            context.fill(x + width - 1, y + height - 1, x + width, y + height, color);
        }
    }

    // === roundGradient (used by NecrozTitleScreen, SliderComponent, Panel) ===
    public static void roundGradient(DrawContext context, int x, int y, int width, int height,
                                     int radius, int topColor, int bottomColor) {
        if (width <= 0 || height <= 0) return;
        // Render row by row with interpolated color, using roundRect per row for corners
        for (int row = 0; row < height; row++) {
            float t = height <= 1 ? 0 : row / (float) (height - 1);
            int color = lerpColor(topColor, bottomColor, t);
            // For simplicity, fill the row without rounded corners on individual rows
            context.fill(x, y + row, x + width, y + row + 1, color);
        }
    }

    public static void glass(DrawContext context, int x, int y, int width, int height, int radius) {
        roundRect(context, x, y, width, height, radius, withAlpha(PANEL_BG, 225));
        if (radius > 0) {
            context.fill(x + radius, y + 1, x + width - radius, y + 2, withAlpha(0xFFFFFF, 20));
        }
        context.fill(x + radius + 1, y + height - 2, x + width - radius - 1, y + height - 1, withAlpha(0x000000, 50));
    }

    public static void hairline(DrawContext context, int x, int y, int width, int left, int right) {
        if (width <= 0) return;
        context.fillGradient(x, y, x + width, y + 1, left, right);
    }

    // glowBar: supports BOTH old (5 params) and new (6 params) signatures
    public static void glowBar(DrawContext context, int x, int y, int width, int height, int color) {
        glowBar(context, x, y, width, height, color, 1.0f);
    }

    public static void glowBar(DrawContext context, int x, int y, int height, int color, float strength) {
        glowBar(context, x, y, 4, height, color, strength);
    }

    public static void glowBar(DrawContext context, int x, int y, int width, int height, int color, float strength) {
        if (width <= 0 || height <= 0 || strength <= 0.01F) return;
        int base = withAlpha(color, Math.round(strength * 255));
        context.fill(x, y, x + Math.min(2, width), y + height, base);
        if (width > 2) {
            context.fill(x + 2, y, x + Math.min(3, width), y + height, withAlpha(color, Math.round(strength * 90)));
        }
        if (width > 3) {
            context.fill(x + 3, y, x + Math.min(4, width), y + height, withAlpha(color, Math.round(strength * 40)));
        }
        if (x > 0) {
            context.fill(x - 1, y + 1, x, y + height - 1, withAlpha(color, Math.round(strength * 50)));
        }
    }

    public static void spawnRipple(int x, int y, int color, int maxRadius) {
        ripples.add(new Ripple(x, y, color, maxRadius, Util.getMeasuringTimeMs()));
    }

    public static void renderRipples(DrawContext context) {
        long now = Util.getMeasuringTimeMs();
        Iterator<Ripple> it = ripples.iterator();
        while (it.hasNext()) {
            Ripple r = it.next();
            float age = (now - r.startTime) / 600.0F;
            if (age >= 1.0F) {
                it.remove();
                continue;
            }
            float eased = easeOutCubic(age);
            int radius = (int) (r.maxRadius * eased);
            int alpha = (int) ((1.0F - age) * 100);
            if (alpha <= 0) continue;
            int color = withAlpha(r.color, alpha);
            for (int i = 0; i < 8; i++) {
                float angle = (float) (i * Math.PI / 4.0);
                int dx = (int) (Math.cos(angle) * radius);
                int dy = (int) (Math.sin(angle) * radius);
                context.fill(r.x + dx - 1, r.y + dy - 1, r.x + dx + 1, r.y + dy + 1, color);
            }
        }
    }

    public static void scissor(DrawContext context, int x, int y, int width, int height) {
        context.enableScissor(x, y, x + Math.max(0, width), y + Math.max(0, height));
    }

    public static void endScissor(DrawContext context) {
        context.disableScissor();
    }

    private static class Ripple {
        final int x, y, color, maxRadius;
        final long startTime;
        Ripple(int x, int y, int color, int maxRadius, long startTime) {
            this.x = x; this.y = y; this.color = color;
            this.maxRadius = maxRadius; this.startTime = startTime;
        }
    }
}