package com.necrozd.client.util;

import net.minecraft.client.gui.DrawContext;

import java.util.Random;

/** Fixed-pool snow particles. No per-frame allocation. */
public final class Snowfall {

    private static final int COUNT = 110;

    private final float[] x = new float[COUNT];
    private final float[] y = new float[COUNT];
    private final float[] speed = new float[COUNT];
    private final float[] drift = new float[COUNT];
    private final float[] phase = new float[COUNT];
    private final int[] size = new int[COUNT];
    private final int[] alpha = new int[COUNT];

    private int lastWidth;
    private int lastHeight;
    private float time;

    public Snowfall() {
        Random random = new Random(20270101L);
        for (int i = 0; i < COUNT; i++) {
            x[i] = random.nextFloat();
            y[i] = random.nextFloat();
            speed[i] = 8.0F + random.nextFloat() * 26.0F;
            drift[i] = 5.0F + random.nextFloat() * 14.0F;
            phase[i] = random.nextFloat() * 6.2831853F;
            size[i] = random.nextInt(3) == 0 ? 2 : 1;
            alpha[i] = 70 + random.nextInt(140);
        }
    }

    public void render(DrawContext context, int width, int height, float delta) {
        if (width <= 0 || height <= 0) {
            return;
        }
        boolean resized = width != lastWidth || height != lastHeight;
        lastWidth = width;
        lastHeight = height;
        time += delta;

        for (int i = 0; i < COUNT; i++) {
            if (resized) {
                x[i] = x[i] * width;
                y[i] = y[i] * height;
            }
            y[i] += speed[i] * delta;
            float sway = (float) Math.sin(time * 0.8F + phase[i]) * drift[i] * delta;
            x[i] += sway;
            if (y[i] > height + 2) {
                y[i] = -2.0F;
            }
            if (x[i] < -2) {
                x[i] = width + 1;
            } else if (x[i] > width + 2) {
                x[i] = -1.0F;
            }
            int px = Math.round(x[i]);
            int py = Math.round(y[i]);
            int color = (alpha[i] << 24) | 0xFFFFFF;
            context.fill(px, py, px + size[i], py + size[i], color);
        }
    }
}