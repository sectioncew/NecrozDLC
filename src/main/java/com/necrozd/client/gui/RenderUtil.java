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

/**
 * Premium rendering utilities with animation engine, glassmorphism, ripple effects,
 * and smooth easing. All animations are frame-rate independent using delta time.
 */
public final class RenderUtil {

    // ===== COLOR PALETTE =====
    public static final int PANEL_BG = 0xD9121215;
    public static final int PANEL_HEADER = 0xE617171C;
    public static final int ROW_BG = 0xC01A1A20;
    public static final int BORDER = 0xFF2A2A33;
    public static final int BORDER_HI = 0xFF33333C;
    public static final int TEXT = 0xFFE8E8EF;
    public static final int TEXT_DIM = 0xFF8A8A99;
    public static final int TEXT_FAINT = 0xFF55555F;
    public static final int ACCENT_FROM = 0xFF7B2CBF;
    public static final int ACCENT_TO = 0xFF3A86FF;
    public static final int TRACK = 0xFF26262E;

    private static final Map<Integer, int[]> INSETS = new HashMap<>();
    private static final Map<Integer, float[]> EDGES = new HashMap<>();
    private static final Map<String, String> TRUNCATED = new HashMap<>();

    // ===== ANIMATION ENGINE =====
    private static final Map<String, Float> ANIMATIONS = new HashMap<>();
    private static final List<Ripple> RIPPLES = new ArrayList<>();
    private static long lastFrameMs = Util.getMeasuringTimeMs();

    private RenderUtil() {
    }

    public static TextRenderer font() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client == null ? null : client.textRenderer;
    }

    public static int width(String text) {
        TextRenderer renderer = font();
        return renderer == null ? 0 : renderer.getWidth(text);
    }

    public static void text(DrawContext context, String value, int x, int y, int color) {
        text(context, value, x, y, color, false);
    }

    public static void text(DrawContext context, String value, int x, int y, int color, boolean shadow) {
        TextRenderer renderer = font();
        if (renderer == null || value == null || value.isEmpty()) return;
        context.drawText(renderer, value, x, y, color, shadow);
    }

    // ===== FRAME-RATE INDEPENDENT ANIMATION =====
    /** Key-based animation storage (for named elements like panels, modules). */
    public static float animate(String key, float target, float speed) {
        float dt = getDeltaSeconds();
        float current = ANIMATIONS.getOrDefault(key, 0.0F);
        float factor = 1.0F - (float) Math.exp(-speed * dt);
        float next = current + (target - current) * factor;
        if (Math.abs(next - target) < 0.001F) next = target;
        ANIMATIONS.put(key, next);
        return next;
    }

    public static float getDeltaSeconds() {
        long now = Util.getMeasuringTimeMs();
        float dt = (now - lastFrameMs) / 1000.0F;
        lastFrameMs = now;
        return Math.min(dt, 0.1F);
    }

    /**
     * Frame-rate independent exponential approach (legacy API kept for backward compat).
     * Used by BooleanComponent, ModuleButton, EyeRenderer, etc.
     */
    public static float approach(float current, float target, float delta, float speed) {
        if (!Float.isFinite(delta) || delta <= 0.0F) {
            return current;
        }
        float factor = 1.0F - (float) Math.exp(-speed * delta);
        float next = current + (target - current) * factor;
        return Math.abs(next - target) < 0.001F ? target : next;
    }

    /** Cubic ease-out: fast start, slow end. */
    public static float easeOutCubic(float t) {
        float k = Math.max(0.0F, Math.min(1.0F, t));
        float inv = 1.0F - k;
        return 1.0F - inv * inv * inv;
    }

    /** Cubic ease-in-out: slow start, fast middle, slow end. */
    public static float easeInOutCubic(float t) {
        float k = Math.max(0.0F, Math.min(1.0F, t));
        return k < 0.5F ? 4.0F * k * k * k : 1.0F - (float) Math.pow(-2.0F * k + 2.0F, 3.0D) / 2.0F;
    }

    // ===== COLOR UTILITIES =====
    public static int alpha(int color, int a) {
        return withAlpha(color, a);
    }

    public static int withAlpha(int color, int a) {
        int alpha = Math.max(0, Math.min(255, a));
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    public static int scaleAlpha(int color, float factor) {
        int a = Math.round(((color >>> 24) & 0xFF) * Math.max(0.0F, Math.min(1.0F, factor)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    public static int lerp(int from, int to, float t) {
        return lerpColor(from, to, t);
    }

    public static int lerpColor(int from, int to, float t) {
        float k = Math.max(0.0F, Math.min(1.0F, t));
        int a = Math.round(((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * k);
        int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * k);
        int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * k);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * k);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int accent(float t) {
        return lerpColor(ACCENT_FROM, ACCENT_TO, t);
    }

    // ===== GEOMETRY =====
    public static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    private static int[] insets(int radius) {
        int[] cached = INSETS.get(radius);
        if (cached == null) {
            cached = new int[radius];
            float[] edge = new float[radius];
            for (int j = 0; j < radius; j++) {
                double dy = radius - j - 0.5D;
                double dx = radius - Math.sqrt(Math.max(0.0D, (double) radius * radius - dy * dy));
                cached[j] = (int) Math.floor(dx);
                edge[j] = (float) (1.0D - (dx - cached[j]));
            }
            INSETS.put(radius, cached);
            EDGES.put(radius, edge);
        }
        return cached;
    }

    private static float[] edges(int radius) {
        insets(radius);
        return EDGES.get(radius);
    }

    // ===== ROUNDED SHAPES =====
    public static void roundRect(DrawContext context, int x, int y, int width, int height,
                                 int radius, int color) {
        if (width <= 0 || height <= 0 || (color >>> 24) == 0) return;
        int r = Math.max(0, Math.min(Math.min(radius, width / 2), height / 2));
        if (r == 0) {
            context.fill(x, y, x + width, y + height, color);
            return;
        }
        int[] inset = insets(r);
        float[] edge = edges(r);
        int baseAlpha = (color >>> 24) & 0xFF;

        context.fill(x, y + r, x + width, y + height - r, color);
        for (int j = 0; j < r; j++) {
            int ins = inset[j];
            int left = x + ins + 1;
            int right = x + width - ins - 1;
            int edgeColor = withAlpha(color, Math.round(baseAlpha * edge[j]));
            int topY = y + j;
            int bottomY = y + height - 1 - j;

            if (right > left) {
                context.fill(left, topY, right, topY + 1, color);
                context.fill(left, bottomY, right, bottomY + 1, color);
            }
            if ((edgeColor >>> 24) > 0) {
                context.fill(x + ins, topY, x + ins + 1, topY + 1, edgeColor);
                context.fill(right, topY, right + 1, topY + 1, edgeColor);
                context.fill(x + ins, bottomY, x + ins + 1, bottomY + 1, edgeColor);
                context.fill(right, bottomY, right + 1, bottomY + 1, edgeColor);
            }
        }
    }

    public static void roundGradient(DrawContext context, int x, int y, int width, int height,
                                     int radius, int top, int bottom) {
        if (width <= 0 || height <= 0) return;
        int r = Math.max(0, Math.min(Math.min(radius, width / 2), height / 2));
        int[] inset = r > 0 ? insets(r) : null;
        float[] edge = r > 0 ? edges(r) : null;

        for (int row = 0; row < height; row++) {
            float t = height <= 1 ? 0.0F : row / (float) (height - 1);
            int color = lerpColor(top, bottom, t);
            int ins = 0;
            float coverage = 1.0F;
            if (r > 0 && row < r) {
                ins = inset[row];
                coverage = edge[row];
            } else if (r > 0 && row >= height - r) {
                int k = height - 1 - row;
                ins = inset[k];
                coverage = edge[k];
            }
            int left = x + ins + (r > 0 ? 1 : 0);
            int right = x + width - ins - (r > 0 ? 1 : 0);
            int rowY = y + row;
            if (right > left) {
                context.fill(left, rowY, right, rowY + 1, color);
            }
            if (r > 0) {
                int edgeColor = scaleAlpha(color, coverage);
                if ((edgeColor >>> 24) > 0) {
                    context.fill(x + ins, rowY, x + ins + 1, rowY + 1, edgeColor);
                    context.fill(right, rowY, right + 1, rowY + 1, edgeColor);
                }
            }
        }
    }

    public static void roundBorder(DrawContext context, int x, int y, int width, int height,
                                   int radius, int color) {
        if (width <= 2 || height <= 2) return;
        int r = Math.max(0, Math.min(Math.min(radius, width / 2), height / 2));
        context.fill(x + r, y, x + width - r, y + 1, color);
        context.fill(x + r, y + height - 1, x + width - r, y + height, color);
        context.fill(x, y + r, x + 1, y + height - r, color);
        context.fill(x + width - 1, y + r, x + width, y + height - r, color);
        if (r == 0) return;
        int[] inset = insets(r);
        float[] edge = edges(r);
        int baseAlpha = (color >>> 24) & 0xFF;
        for (int j = 0; j < r; j++) {
            int ins = inset[j];
            int edgeColor = withAlpha(color, Math.round(baseAlpha * edge[j]));
            if ((edgeColor >>> 24) == 0) continue;
            int topY = y + j;
            int bottomY = y + height - 1 - j;
            int right = x + width - ins - 1;
            context.fill(x + ins, topY, x + ins + 1, topY + 1, edgeColor);
            context.fill(right, topY, right + 1, topY + 1, edgeColor);
            context.fill(x + ins, bottomY, x + ins + 1, bottomY + 1, edgeColor);
            context.fill(right, bottomY, right + 1, bottomY + 1, edgeColor);
        }
    }

    // ===== PREMIUM GLASS PANEL =====
    public static void glass(DrawContext context, int x, int y, int width, int height, int radius) {
        context.fill(x + 2, y + 2, x + width + 2, y + height + 2, withAlpha(0x000000, 60));
        roundGradient(context, x, y, width, height, radius,
                withAlpha(0xFF1F1F26, 225),
                withAlpha(0xFF14141A, 235));
        context.fill(x + radius, y + 1, x + width - radius, y + 2, withAlpha(0xFFFFFF, 18));
        roundBorder(context, x, y, width, height, radius, withAlpha(BORDER_HI, 160));
        context.fill(x + radius + 1, y + height - 2, x + width - radius - 1, y + height - 1,
                withAlpha(0x000000, 40));
    }

    public static void hairline(DrawContext context, int x, int y, int width, int left, int right) {
        if (width <= 0) return;
        context.fillGradient(x, y, x + width, y + 1, left, right);
    }

    /**
     * Glowing accent bar on the left side of a module button (legacy API kept).
     * Used by ModuleButton for the enabled indicator.
     */
    public static void glowBar(DrawContext context, int x, int y, int height, int color, float strength) {
        if (height <= 0 || strength <= 0.01F) return;
        int base = withAlpha(color, Math.round(strength * 255));
        context.fill(x, y, x + 2, y + height, base);
        context.fill(x + 2, y, x + 3, y + height, withAlpha(color, Math.round(strength * 90)));
        context.fill(x + 3, y, x + 4, y + height, withAlpha(color, Math.round(strength * 40)));
        context.fill(x - 1, y + 1, x, y + height - 1, withAlpha(color, Math.round(strength * 50)));
    }

    // ===== RIPPLE EFFECT =====
    public static void spawnRipple(int x, int y, int color, int maxRadius) {
        RIPPLES.add(new Ripple(x, y, color, maxRadius, Util.getMeasuringTimeMs()));
    }

    public static void renderRipples(DrawContext context) {
        long now = Util.getMeasuringTimeMs();
        Iterator<Ripple> it = RIPPLES.iterator();
        while (it.hasNext()) {
            Ripple r = it.next();
            float age = (now - r.startMs) / 500.0F;
            if (age >= 1.0F) {
                it.remove();
                continue;
            }
            float eased = easeOutCubic(age);
            int radius = Math.round(eased * r.maxRadius);
            int alpha = Math.round((1.0F - eased) * 120);
            if (alpha <= 0) continue;

            int color = withAlpha(r.color, alpha);
            for (int i = 0; i < 360; i += 4) {
                double rad = Math.toRadians(i);
                int px = r.x + Math.round((float) (Math.cos(rad) * radius));
                int py = r.y + Math.round((float) (Math.sin(rad) * radius));
                context.fill(px, py, px + 1, py + 1, color);
            }
        }
    }

    private static final class Ripple {
        final int x, y, color, maxRadius;
        final long startMs;
        Ripple(int x, int y, int color, int maxRadius, long startMs) {
            this.x = x; this.y = y; this.color = color;
            this.maxRadius = maxRadius; this.startMs = startMs;
        }
    }

    // ===== PULSE GLOW =====
    public static int pulseAlpha(float min, float max, float periodMs) {
        long now = Util.getMeasuringTimeMs();
        float phase = (now % (long) periodMs) / periodMs;
        float wave = 0.5F + 0.5F * (float) Math.sin(phase * Math.PI * 2.0D);
        return Math.round(min + (max - min) * wave);
    }

    // ===== SCISSOR =====
    public static void scissor(DrawContext context, int x, int y, int width, int height) {
        context.enableScissor(x, y, x + Math.max(0, width), y + Math.max(0, height));
    }

    public static void endScissor(DrawContext context) {
        context.disableScissor();
    }

    // ===== TEXT TRUNCATION =====
    public static String truncate(String value, int maxWidth) {
        if (value == null) return "";
        if (width(value) <= maxWidth) return value;
        String key = maxWidth + "|" + value;
        String cached = TRUNCATED.get(key);
        if (cached != null) return cached;
        int budget = Math.max(0, maxWidth - width(".."));
        int end = value.length();
        while (end > 0 && width(value.substring(0, end)) > budget) end--;
        String result = value.substring(0, end) + "..";
        if (TRUNCATED.size() > 512) TRUNCATED.clear();
        TRUNCATED.put(key, result);
        return result;
    }
}