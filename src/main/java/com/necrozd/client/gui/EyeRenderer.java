package com.necrozd.client.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

/** Vector eye that tracks the cursor, blinks and dilates. No textures, no shaders. */
public final class EyeRenderer {

    private float lookX;
    private float lookY;
    private float openness = 1.0F;
    private long nextBlink;
    private long blinkStart;
    private boolean blinking;
    private float pulse;

    public EyeRenderer() {
        this.nextBlink = Util.getMeasuringTimeMs() + 2600L;
    }

    public void render(DrawContext context, int centerX, int centerY, int size,
                       double mouseX, double mouseY, float delta) {
        long now = Util.getMeasuringTimeMs();
        if (!blinking && now >= nextBlink) {
            blinking = true;
            blinkStart = now;
        }
        if (blinking) {
            long age = now - blinkStart;
            if (age < 70L) {
                openness = 1.0F - age / 70.0F;
            } else if (age < 170L) {
                openness = (age - 70L) / 100.0F;
            } else {
                openness = 1.0F;
                blinking = false;
                nextBlink = now + 3200L + (long) (Math.random() * 3600L);
            }
        }
        openness = Math.max(0.04F, Math.min(1.0F, openness));
        pulse = RenderUtil.approach(pulse, blinking ? 0.0F : 1.0F, delta, 6.0F);

        double dx = mouseX - centerX;
        double dy = mouseY - centerY;
        double distance = Math.max(1.0D, Math.sqrt(dx * dx + dy * dy));
        double reach = Math.min(1.0D, distance / 160.0D);
        float targetX = (float) (dx / distance * reach);
        float targetY = (float) (dy / distance * reach);
        lookX = RenderUtil.approach(lookX, targetX, delta, 9.0F);
        lookY = RenderUtil.approach(lookY, targetY, delta, 9.0F);

        int radiusX = Math.max(6, size / 2);
        int radiusY = Math.max(2, Math.round(size * 0.30F * openness));

        int glow = RenderUtil.accent(0.45F);
        for (int ring = 4; ring >= 1; ring--) {
            int alpha = Math.round((10 + 8 * pulse) * (5 - ring) / 4.0F);
            ellipse(context, centerX, centerY, radiusX + ring * 4, radiusY + ring * 3,
                    RenderUtil.withAlpha(glow, alpha));
        }

        ellipse(context, centerX, centerY, radiusX, radiusY, 0xFF14141B);
        ellipse(context, centerX, centerY, radiusX - 1, Math.max(1, radiusY - 1), 0xFFF1F1F7);
        ellipse(context, centerX, centerY + 1, radiusX - 2, Math.max(1, radiusY - 2), 0xFFDCDCE8);

        int irisRadius = Math.max(2, Math.round(size * 0.19F));
        int maxOffsetX = Math.max(0, radiusX - irisRadius - 3);
        int maxOffsetY = Math.max(0, radiusY - irisRadius - 1);
        int irisX = centerX + Math.round(lookX * maxOffsetX);
        int irisY = centerY + Math.round(lookY * maxOffsetY);
        int visibleIris = Math.min(irisRadius, Math.max(1, radiusY - 1));

        ellipse(context, irisX, irisY, visibleIris, visibleIris, RenderUtil.ACCENT_FROM);
        ellipse(context, irisX, irisY, Math.max(1, visibleIris - 2), Math.max(1, visibleIris - 2),
                RenderUtil.accent(0.75F));
        ellipse(context, irisX, irisY, Math.max(1, visibleIris - 4), Math.max(1, visibleIris - 4),
                RenderUtil.ACCENT_TO);

        int pupil = Math.max(1, Math.round(visibleIris * (0.42F + 0.10F * (1.0F - pulse))));
        ellipse(context, irisX, irisY, pupil, pupil, 0xFF07070C);

        int highlight = Math.max(1, visibleIris / 3);
        ellipse(context, irisX - visibleIris / 3, irisY - visibleIris / 3, highlight, highlight,
                RenderUtil.withAlpha(0xFFFFFFFF, 190));

        // Lid line keeps the shape readable when nearly closed.
        context.fill(centerX - radiusX, centerY, centerX + radiusX, centerY + 1,
                RenderUtil.withAlpha(RenderUtil.accent(0.5F), Math.round(150 * (1.0F - openness))));
    }

    /** Anti-aliased filled ellipse using per-row spans plus partial-coverage edge pixels. */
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
            float coverage = (float) (span - solid);
            int y = centerY + row;
            if (solid > 0) {
                context.fill(centerX - solid, y, centerX + solid, y + 1, color);
            }
            int edgeAlpha = Math.round(baseAlpha * coverage);
            if (edgeAlpha > 0) {
                int edgeColor = (edgeAlpha << 24) | (color & 0xFFFFFF);
                context.fill(centerX - solid - 1, y, centerX - solid, y + 1, edgeColor);
                context.fill(centerX + solid, y, centerX + solid + 1, y + 1, edgeColor);
            }
        }
    }
}