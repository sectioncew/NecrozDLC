package com.necrozd.client.gui;

import com.necrozd.client.gui.theme.ThemeManager;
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

    // Константы для совместимости со старыми компонентами
    public static final int TEXT = 0xFFF0F0F5;
    public static final int TEXT_DIM = 0xFF8A8A99;
    public static final int TEXT_FAINT = 0xFF505070;
    public static final int TRACK = 0xFF2A2A3F;
    public static final int ROW_BG = 0xFF14141C;
    public static final int ACCENT_FROM = 0xFF7B2CBF;
    public static final int ACCENT_TO = 0xFF3A86FF;
    public static final int BG_TOP = 0xFF08080D;
    public static final int BG_BOTTOM = 0xFF0D0D14;
    public static final int PANEL_BG = 0xFF14141C;
    public static final int PANEL_HEADER = 0xFF1A1A24;
    public static final int BORDER = 0xFF2A2A3F;
    public static final int BORDER_HI = 0xFF3A3A5F;
    public static final int GRAPHITE = 0xFF1A1A2E;
    public static final int SILVER = 0xFFC0C0D0;
    public static final int GOOD = 0xFF4ADE80;
    public static final int WARN = 0xFFFACC15;
    public static final int BAD = 0xFFF87171;
    public static final int VOID = 0xFF000000;
    public static final int PLATE = 0xFF1A1A24;
    public static final int STEEL = 0xFF6E6E7C;
    public static final int ACCENT_A = 0xFF7B2CBF;
    public static final int ACCENT_B = 0xFF3A86FF;

    private static final Map<String, Float> animations = new HashMap<>();
    private static final List<Ripple> ripples = new ArrayList<>();
    private static final Map<String, String> TRUNCATED = new HashMap<>();
    private static long lastFrameMs = Util.getMeasuringTimeMs();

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

    public static void centeredText(DrawContext ctx, String s, int cx, int y, int color) {
        text(ctx, s, cx - width(s) / 2, y, color);
    }

    public static String truncate(String text, int maxWidth) {
        TextRenderer font = font();
        if (font == null || text == null || text.isEmpty()) return "";
        if (font.getWidth(text) <= maxWidth) return text;
        String key = maxWidth + "|" + text;
        String cached = TRUNCATED.get(key);
        if (cached != null) return cached;
        String ellipsis = "…";
        int ew = font.getWidth(ellipsis);
        int avail = Math.max(0, maxWidth - ew);
        if (avail <= 0) return ellipsis;
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            String test = result.toString() + text.charAt(i);
            if (font.getWidth(test) > avail) break;
            result.append(text.charAt(i));
        }
        String r = result.toString() + ellipsis;
        if (TRUNCATED.size() > 512) TRUNCATED.clear();
        TRUNCATED.put(key, r);
        return r;
    }

    // ===== Цвета =====
    public static int withAlpha(int color, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int alpha(int color, int alpha) { return withAlpha(color, alpha); }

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

    // ===== Анимации =====
    public static float approach(float current, float target, float delta, float speed) {
        if (!Float.isFinite(delta) || delta <= 0.0F) return current;
        float factor = 1.0F - (float) Math.exp(-speed * delta);
        float next = current + (target - current) * factor;
        return Math.abs(next - target) < 0.001F ? target : next;
    }

    public static float animate(String key, float target, float speed) {
        float dt = getDeltaSeconds();
        return animate(key, target, speed, dt);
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

    public static float getDeltaSeconds() {
        long now = Util.getMeasuringTimeMs();
        float dt = (now - lastFrameMs) / 1000.0F;
        lastFrameMs = now;
        return Math.max(0, Math.min(0.1F, dt));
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

    // ===== Геометрия =====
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
            double dy = radius - j - 0.5;
            double dx = radius - Math.sqrt(Math.max(0, (double) radius * radius - dy * dy));
            int ins = (int) Math.floor(dx);
            float edge = (float) (1.0 - (dx - ins));
            int left = x + ins + 1, right = x + width - ins - 1;
            int topY = y + j, botY = y + height - 1 - j;
            if (right > left) {
                context.fill(left, topY, right, topY + 1, color);
                context.fill(left, botY, right, botY + 1, color);
            }
            if (edge > 0.01f) {
                int ec = withAlpha(color, Math.round(alpha * edge));
                if ((ec >>> 24) > 0) {
                    context.fill(x + ins, topY, x + ins + 1, topY + 1, ec);
                    context.fill(right, topY, right + 1, topY + 1, ec);
                    context.fill(x + ins, botY, x + ins + 1, botY + 1, ec);
                    context.fill(right, botY, right + 1, botY + 1, ec);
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

    public static void roundGradient(DrawContext context, int x, int y, int width, int height,
                                     int radius, int topColor, int bottomColor) {
        if (width <= 0 || height <= 0) return;
        for (int row = 0; row < height; row++) {
            float t = height <= 1 ? 0 : row / (float) (height - 1);
            int color = lerpColor(topColor, bottomColor, t);
            context.fill(x, y + row, x + width, y + row + 1, color);
        }
    }

    // ===== Glass panel =====
    public static void glassPanel(DrawContext ctx, int x, int y, int w, int h, int r, int baseAlpha) {
        try {
            var theme = ThemeManager.current();
            ctx.fill(x + 2, y + 2, x + w + 2, y + h + 2, withAlpha(0x000000, baseAlpha / 3));
            int bg = withAlpha(theme.panelBg, Math.min(255, theme.panelBgAlpha * baseAlpha / 255));
            roundRect(ctx, x, y, w, h, r, bg);
            if (r > 0) {
                ctx.fill(x + r, y + 1, x + w - r, y + 2, withAlpha(0xFFFFFF, baseAlpha / 10));
            }
            ctx.fill(x + r + 1, y + h - 2, x + w - r - 1, y + h - 1, withAlpha(0x000000, baseAlpha / 4));
            roundBorder(ctx, x, y, w, h, r, withAlpha(theme.border, baseAlpha * 2 / 3));
        } catch (Throwable e) {
            // Fallback если ThemeManager еще не загружен
            ctx.fill(x + 2, y + 2, x + w + 2, y + h + 2, withAlpha(0x000000, baseAlpha / 3));
            roundRect(ctx, x, y, w, h, r, withAlpha(PANEL_BG, baseAlpha));
            if (r > 0) ctx.fill(x + r, y + 1, x + w - r, y + 2, withAlpha(0xFFFFFF, baseAlpha / 10));
            roundBorder(ctx, x, y, w, h, r, withAlpha(BORDER, baseAlpha * 2 / 3));
        }
    }

    public static void glass(DrawContext context, int x, int y, int width, int height, int radius) {
        glassPanel(context, x, y, width, height, radius, 225);
    }

    /** Блюр фона — симуляция через затемнение + градиент. */
    public static void blurBackground(DrawContext ctx, int w, int h, float strength) {
        try {
            if (!ThemeManager.blurEnabled() || strength <= 0) return;
        } catch (Throwable e) {
            if (strength <= 0) return;
        }
        int alpha = Math.min(200, Math.round(strength * 18));
        ctx.fill(0, 0, w, h, withAlpha(0x000000, alpha));
        int top = withAlpha(0x0A0A12, Math.round(strength * 6));
        int bot = withAlpha(0x000000, Math.round(strength * 12));
        ctx.fillGradient(0, 0, w, h, top, bot);
    }

    public static void hairline(DrawContext context, int x, int y, int width, int left, int right) {
        if (width <= 0) return;
        context.fillGradient(x, y, x + width, y + 1, left, right);
    }

    public static void glowBar(DrawContext context, int x, int y, int height, int color, float strength) {
        glowBar(context, x, y, 4, height, color, strength);
    }

    public static void glowBar(DrawContext context, int x, int y, int width, int height, int color, float strength) {
        if (width <= 0 || height <= 0 || strength <= 0.01f) return;
        int base = withAlpha(color, Math.round(strength * 255));
        context.fill(x, y, x + Math.min(2, width), y + height, base);
        if (width > 2) context.fill(x + 2, y, x + Math.min(3, width), y + height, withAlpha(color, Math.round(strength * 90)));
        if (width > 3) context.fill(x + 3, y, x + Math.min(4, width), y + height, withAlpha(color, Math.round(strength * 40)));
        if (x > 0) context.fill(x - 1, y + 1, x, y + height - 1, withAlpha(color, Math.round(strength * 50)));
    }

    // ===== Ripple =====
    public static void spawnRipple(int x, int y, int color, int maxRadius) {
        ripples.add(new Ripple(x, y, color, maxRadius, Util.getMeasuringTimeMs()));
    }

    public static void renderRipples(DrawContext context) {
        long now = Util.getMeasuringTimeMs();
        Iterator<Ripple> it = ripples.iterator();
        while (it.hasNext()) {
            Ripple r = it.next();
            float age = (now - r.startTime) / 600.0f;
            if (age >= 1.0f) { it.remove(); continue; }
            float eased = easeOutCubic(age);
            int radius = (int) (r.maxRadius * eased);
            int alpha = (int) ((1 - age) * 120);
            if (alpha <= 0) continue;
            int color = withAlpha(r.color, alpha);
            for (int i = 0; i < 12; i++) {
                double a = (i / 12.0) * Math.PI * 2;
                int dx = (int) (Math.cos(a) * radius);
                int dy = (int) (Math.sin(a) * radius);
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
        Ripple(int x, int y, int c, int r, long s) {
            this.x = x; this.y = y; this.color = c; this.maxRadius = r; this.startTime = s;
        }
    }
}