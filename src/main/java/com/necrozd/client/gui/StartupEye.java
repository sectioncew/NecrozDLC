package com.necrozd.client.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

/**
 * The client eye. Fully covers the Mojang reload splash with an opaque black scene.
 * Vector-only: the font is not guaranteed to be loaded during resource reload, so even
 * the percentage is drawn with seven-segment glyphs.
 */
public final class StartupEye {

    public static final StartupEye INSTANCE = new StartupEye();

    /** Segment bits: 1 top, 2 top-left, 4 top-right, 8 middle, 16 bottom-left, 32 bottom-right, 64 bottom. */
    private static final int[] DIGITS = {
            0b01110111 & 0x7F, 0, 0, 0, 0, 0, 0, 0, 0, 0
    };
    private static final int[] SEGMENTS = {
            0b0111111, // 0
            0b0100100, // 1
            0b1011101, // 2
            0b1101101, // 3
            0b1100110, // 4
            0b1101011, // 5
            0b1111011, // 6
            0b0100101, // 7
            0b1111111, // 8
            0b1101111  // 9
    };

    private float lookX;
    private float lookY;
    private float openness = 1.0F;
    private float targetOpenness = 1.0F;
    private long lastMs;
    private float spin;
    private float breathe;
    private float scan;

    private StartupEye() {
        this.lastMs = Util.getMeasuringTimeMs();
    }

    public void beginClose() {
        targetOpenness = 0.04F;
    }

    public void wake() {
        targetOpenness = 1.0F;
    }

    public float openness() {
        return openness;
    }

    private float tick(float speed) {
        long now = Util.getMeasuringTimeMs();
        float delta = Math.min(0.05F, Math.max(0.0F, (now - lastMs) / 1000.0F));
        lastMs = now;
        openness = RenderUtil.approach(openness, targetOpenness, delta, speed);
        spin += delta * 0.22F;
        breathe += delta;
        scan += delta * 0.35F;
        if (scan > 2.0F) {
            scan -= 2.0F;
        }
        return delta;
    }

    /** Opaque takeover of the reload splash. */
    public void renderSplash(DrawContext context, int width, int height,
                             int mouseX, int mouseY, float progress) {
        float delta = tick(5.0F);
        context.fill(0, 0, width, height, Palette.VOID);
        context.fillGradient(0, 0, width, height, Palette.BG_TOP, Palette.BG_BOTTOM);

        int size = Math.max(64, (int) (Math.min(width, height) * 0.72F));
        int centerX = width / 2;
        int centerY = (int) (height * 0.44F);
        track(mouseX, mouseY, centerX, centerY, delta);

        drawVignette(context, width, height, centerX, centerY, size);
        drawRings(context, centerX, centerY, size);
        drawEye(context, centerX, centerY, size, 1.0F);
        drawProgress(context, width, height, progress);
    }

    public void renderMenu(DrawContext context, int centerX, int centerY, int size,
                           int mouseX, int mouseY) {
        float delta = tick(3.0F);
        track(mouseX, mouseY, centerX, centerY, delta);
        drawRings(context, centerX, centerY, size);
        drawEye(context, centerX, centerY, size, 0.8F);
    }

    private void track(float mouseX, float mouseY, float centerX, float centerY, float delta) {
        double dx = mouseX - centerX;
        double dy = mouseY - centerY;
        double distance = Math.max(1.0D, Math.sqrt(dx * dx + dy * dy));
        double reach = Math.min(1.0D, distance / 200.0D);
        lookX = RenderUtil.approach(lookX, (float) (dx / distance * reach), delta, 7.0F);
        lookY = RenderUtil.approach(lookY, (float) (dy / distance * reach), delta, 7.0F);
    }

    private void drawVignette(DrawContext context, int width, int height,
                              int centerX, int centerY, int size) {
        float pulse = (float) Math.sin(breathe * 1.1F) * 0.5F + 0.5F;
        for (int ring = 8; ring >= 1; ring--) {
            int alpha = Math.round((4 + 5 * pulse) * (9 - ring) / 8.0F);
            ellipse(context, centerX, centerY,
                    size / 2 + ring * 10, Math.round(size * 0.30F) + ring * 7,
                    Palette.alpha(Palette.gray(120), alpha));
        }
        context.fillGradient(0, 0, width, 26, Palette.alpha(Palette.VOID, 200), Palette.alpha(Palette.VOID, 0));
        context.fillGradient(0, height - 30, width, height,
                Palette.alpha(Palette.VOID, 0), Palette.alpha(Palette.VOID, 210));
    }

    private void drawRings(DrawContext context, int centerX, int centerY, int size) {
        int radiusX = size / 2 + 26;
        int radiusY = Math.round(size * 0.30F) + 18;

        ringOutline(context, centerX, centerY, radiusX, radiusY, Palette.alpha(Palette.BORDER_HI, 110));
        ringOutline(context, centerX, centerY, radiusX + 9, radiusY + 6, Palette.alpha(Palette.BORDER, 90));

        for (int i = 0; i < 48; i++) {
            double angle = spin + i * (Math.PI * 2.0D / 48.0D);
            int x = centerX + (int) Math.round(Math.cos(angle) * (radiusX + 9));
            int y = centerY + (int) Math.round(Math.sin(angle) * (radiusY + 6));
            boolean major = i % 8 == 0;
            int length = major ? 4 : 1;
            int alpha = major ? 170 : 55;
            context.fill(x, y, x + length, y + 1, Palette.alpha(Palette.SILVER, alpha));
        }

        // Two counter-rotating markers.
        for (int marker = 0; marker < 2; marker++) {
            double angle = -spin * (marker == 0 ? 2.4F : 1.6F) + marker * Math.PI;
            int x = centerX + (int) Math.round(Math.cos(angle) * radiusX);
            int y = centerY + (int) Math.round(Math.sin(angle) * radiusY);
            context.fill(x - 1, y - 1, x + 2, y + 2, Palette.alpha(Palette.accent(marker * 0.9F), 190));
        }
    }

    private void drawEye(DrawContext context, int centerX, int centerY, int size, float intensity) {
        int radiusX = Math.max(10, size / 2);
        int radiusY = Math.max(1, Math.round(size * 0.30F * openness));

        // Socket and sclera in graphite, not white.
        ellipse(context, centerX, centerY + 2, radiusX + 2, radiusY + 2, Palette.alpha(Palette.VOID, 230));
        ellipse(context, centerX, centerY, radiusX, radiusY, Palette.gray(16));
        ellipse(context, centerX, centerY, radiusX - 2, Math.max(1, radiusY - 2), Palette.gray(30));
        ellipse(context, centerX, centerY - 1, radiusX - 5, Math.max(1, radiusY - 4), Palette.gray(44));
        ellipse(context, centerX, centerY + 2, radiusX - 9, Math.max(1, radiusY - 7), Palette.gray(26));

        // Upper lid shadow.
        for (int row = 0; row < Math.max(1, radiusY / 2); row++) {
            int alpha = Math.round(70 * (1.0F - row / (float) Math.max(1, radiusY / 2)));
            double normalized = (row - radiusY) / (double) (radiusY + 0.5D);
            double span = radiusX * Math.sqrt(Math.max(0.0D, 1.0D - normalized * normalized));
            int solid = (int) Math.floor(span);
            if (solid > 0) {
                context.fill(centerX - solid, centerY - radiusY + row, centerX + solid,
                        centerY - radiusY + row + 1, Palette.alpha(Palette.VOID, alpha));
            }
        }

        int irisRadius = Math.max(3, Math.round(size * 0.215F));
        int offsetX = Math.max(0, radiusX - irisRadius - 6);
        int offsetY = Math.max(0, radiusY - irisRadius - 2);
        int irisX = centerX + Math.round(lookX * offsetX);
        int irisY = centerY + Math.round(lookY * offsetY);
        int visible = Math.min(irisRadius, Math.max(1, radiusY - 1));

        // Iris: limbal ring, graphite body, cold inner collar.
        ellipse(context, irisX, irisY, visible, visible, Palette.gray(8));
        ellipse(context, irisX, irisY, Math.max(1, visible - 1), Math.max(1, visible - 1), Palette.gray(22));
        ellipse(context, irisX, irisY, Math.max(1, visible - 4), Math.max(1, visible - 4), Palette.gray(38));
        ellipse(context, irisX, irisY, Math.max(1, visible - 8), Math.max(1, visible - 8),
                Palette.mix(Palette.gray(52), Palette.ACCENT_B, 0.18F));

        // Radial fibres.
        int fibres = 28;
        for (int i = 0; i < fibres; i++) {
            double angle = i * (Math.PI * 2.0D / fibres) + spin * 0.15F;
            int inner = Math.max(1, visible / 3);
            int outer = Math.max(inner + 1, visible - 2);
            int x1 = irisX + (int) Math.round(Math.cos(angle) * inner);
            int y1 = irisY + (int) Math.round(Math.sin(angle) * inner);
            int x2 = irisX + (int) Math.round(Math.cos(angle) * outer);
            int y2 = irisY + (int) Math.round(Math.sin(angle) * outer);
            int alpha = i % 3 == 0 ? 46 : 22;
            line(context, x1, y1, x2, y2, Palette.alpha(Palette.SILVER, alpha));
        }

        // Aperture blades around the pupil.
        int blades = 6;
        int bladeRadius = Math.max(2, Math.round(visible * 0.62F));
        for (int i = 0; i < blades; i++) {
            double angle = -spin * 0.5F + i * (Math.PI * 2.0D / blades);
            int x = irisX + (int) Math.round(Math.cos(angle) * bladeRadius);
            int y = irisY + (int) Math.round(Math.sin(angle) * bladeRadius);
            context.fill(x, y, x + 2, y + 1, Palette.alpha(Palette.SILVER, 40));
        }

        int pupil = Math.max(1, Math.round(visible * 0.46F));
        ellipse(context, irisX, irisY, pupil + 1, pupil + 1, Palette.alpha(Palette.VOID, 200));
        ellipse(context, irisX, irisY, pupil, pupil, Palette.VOID);

        // Specular highlights.
        int highlight = Math.max(1, visible / 3);
        ellipse(context, irisX - visible / 3, irisY - visible / 3, highlight, highlight,
                Palette.alpha(Palette.SILVER, Math.round(215 * intensity)));
        ellipse(context, irisX + visible / 3, irisY + visible / 4, Math.max(1, highlight / 2),
                Math.max(1, highlight / 2), Palette.alpha(Palette.SILVER, 110));
        context.fill(irisX - visible / 2, irisY + visible / 3, irisX - visible / 4, irisY + visible / 3 + 1,
                Palette.alpha(Palette.accent(0.8F), 90));

        // Sweeping scan line across the sclera.
        if (openness > 0.5F) {
            float phase = scan < 1.0F ? scan : 2.0F - scan;
            int scanX = centerX - radiusX + Math.round(phase * radiusX * 2);
            for (int row = -radiusY + 1; row < radiusY; row++) {
                double normalized = row / (double) (radiusY + 0.5D);
                double span = radiusX * Math.sqrt(Math.max(0.0D, 1.0D - normalized * normalized));
                if (Math.abs(scanX - centerX) < span) {
                    context.fill(scanX, centerY + row, scanX + 1, centerY + row + 1,
                            Palette.alpha(Palette.SILVER, 16));
                }
            }
        }

        // Lid seam and lashes when closing.
        int seamAlpha = Math.round(220 * (1.0F - openness));
        if (seamAlpha > 4) {
            context.fill(centerX - radiusX, centerY, centerX + radiusX, centerY + 1,
                    Palette.alpha(Palette.SILVER, seamAlpha));
            context.fill(centerX - radiusX, centerY + 1, centerX + radiusX, centerY + 2,
                    Palette.alpha(Palette.VOID, seamAlpha));
            for (int i = -4; i <= 4; i++) {
                int lx = centerX + i * Math.max(2, radiusX / 5);
                context.fill(lx, centerY + 2, lx + 1, centerY + 4,
                        Palette.alpha(Palette.STEEL, seamAlpha / 2));
            }
        }
    }

    private void drawProgress(DrawContext context, int width, int height, float progress) {
        int barWidth = Math.min(260, width - 48);
        int x = (width - barWidth) / 2;
        int y = height - 30;
        float clamped = Math.max(0.0F, Math.min(1.0F, progress));

        context.fill(x - 1, y - 1, x + barWidth + 1, y + 5, Palette.alpha(Palette.BORDER, 200));
        context.fill(x, y, x + barWidth, y + 3, Palette.gray(18));
        int filled = Math.round(clamped * barWidth);
        if (filled > 0) {
            for (int i = 0; i < filled; i++) {
                int shade = 90 + Math.round(120 * (i / (float) Math.max(1, barWidth)));
                context.fill(x + i, y, x + i + 1, y + 3, Palette.gray(shade));
            }
            context.fill(x + filled - 1, y - 2, x + filled, y + 5, Palette.alpha(Palette.SILVER, 220));
            context.fill(x + filled - 3, y, x + filled, y + 3, Palette.alpha(Palette.accent(0.7F), 120));
        }

        int percent = Math.round(clamped * 100.0F);
        int digitsWidth = 3 * 7 + 8;
        int digitsX = (width - digitsWidth) / 2;
        int digitsY = y - 16;
        int hundreds = percent / 100;
        int tens = (percent / 10) % 10;
        int ones = percent % 10;
        int cursor = digitsX;
        if (hundreds > 0) {
            cursor += drawDigit(context, cursor, digitsY, hundreds) + 2;
        }
        if (hundreds > 0 || tens > 0) {
            cursor += drawDigit(context, cursor, digitsY, tens) + 2;
        }
        cursor += drawDigit(context, cursor, digitsY, ones) + 3;
        context.fill(cursor, digitsY + 1, cursor + 1, digitsY + 2, Palette.TEXT_DIM);
        context.fill(cursor + 3, digitsY + 6, cursor + 4, digitsY + 7, Palette.TEXT_DIM);
        line(context, cursor, digitsY + 7, cursor + 4, digitsY, Palette.TEXT_DIM);
    }

    /** Seven-segment digit, 5x9. Returns drawn width. */
    private static int drawDigit(DrawContext context, int x, int y, int digit) {
        int mask = SEGMENTS[Math.max(0, Math.min(9, digit))];
        int color = Palette.TEXT;
        int w = 5;
        int h = 9;
        if ((mask & 1) != 0) {
            context.fill(x + 1, y, x + w - 1, y + 1, color);
        }
        if ((mask & 2) != 0) {
            context.fill(x, y + 1, x + 1, y + h / 2, color);
        }
        if ((mask & 4) != 0) {
            context.fill(x + w - 1, y + 1, x + w, y + h / 2, color);
        }
        if ((mask & 8) != 0) {
            context.fill(x + 1, y + h / 2, x + w - 1, y + h / 2 + 1, color);
        }
        if ((mask & 16) != 0) {
            context.fill(x, y + h / 2 + 1, x + 1, y + h - 1, color);
        }
        if ((mask & 32) != 0) {
            context.fill(x + w - 1, y + h / 2 + 1, x + w, y + h - 1, color);
        }
        if ((mask & 64) != 0) {
            context.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
        }
        return w;
    }

    private static void ringOutline(DrawContext context, int centerX, int centerY,
                                    int radiusX, int radiusY, int color) {
        int steps = 120;
        for (int i = 0; i < steps; i++) {
            double angle = i * (Math.PI * 2.0D / steps);
            int x = centerX + (int) Math.round(Math.cos(angle) * radiusX);
            int y = centerY + (int) Math.round(Math.sin(angle) * radiusY);
            context.fill(x, y, x + 1, y + 1, color);
        }
    }

    private static void line(DrawContext context, int x1, int y1, int x2, int y2, int color) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) {
            context.fill(x1, y1, x1 + 1, y1 + 1, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int x = x1 + (x2 - x1) * i / steps;
            int y = y1 + (y2 - y1) * i / steps;
            context.fill(x, y, x + 1, y + 1, color);
        }
    }

    private static void ellipse(DrawContext context, int centerX, int centerY,
                                int radiusX, int radiusY, int color) {
        if (radiusX <= 0 || radiusY <= 0 || (color >>> 24) == 0) {
            return;
        }
        int baseAlpha = (color >>> 24) & 0xFF;
        for (int row = -radiusY; row <= radiusY; row++) {
            double normalized = row / (double) (radiusY + 0.5D);
            double span = radiusX * Math.sqrt(Math.max(0.0D, 1.0D - normalized * normalized));
            int solid = (int) Math.floor(span);
            int edgeAlpha = Math.round(baseAlpha * (float) (span - solid));
            int y = centerY + row;
            if (solid > 0) {
                context.fill(centerX - solid, y, centerX + solid, y + 1, color);
            }
            if (edgeAlpha > 0) {
                int edgeColor = (edgeAlpha << 24) | (color & 0xFFFFFF);
                context.fill(centerX - solid - 1, y, centerX - solid, y + 1, edgeColor);
                context.fill(centerX + solid, y, centerX + solid + 1, y + 1, edgeColor);
            }
        }
    }
}