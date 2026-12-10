package com.necrozd.client.gui.component;

import com.necrozd.client.core.NumberSetting;
import com.necrozd.client.gui.RenderUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public final class SliderComponent extends SettingComponent {

    private static final int HEIGHT = 20;
    private static final int TRACK_HEIGHT = 4;
    private static final int PADDING = 5;

    private final NumberSetting value;
    private float display;
    private boolean dragging;

    public SliderComponent(NumberSetting setting) {
        super(setting);
        this.value = setting;
        this.display = (float) setting.getFraction();
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    private int trackX(int x, int width) {
        return x + PADDING;
    }

    private int trackWidth(int width) {
        return Math.max(4, width - PADDING * 2);
    }

    @Override
    public void render(DrawContext context, int x, int y, int width,
                       double mouseX, double mouseY, float delta, float alpha) {
        display = RenderUtil.approach(display, (float) value.getFraction(), delta, dragging ? 40.0F : 20.0F);

        String label = RenderUtil.truncate(value.getName(), width - 40);
        RenderUtil.text(context, label, x + PADDING, y + 1,
                RenderUtil.scaleAlpha(RenderUtil.TEXT_DIM, alpha));

        String shown = value.format();
        RenderUtil.text(context, shown, x + width - PADDING - RenderUtil.width(shown), y + 1,
                RenderUtil.scaleAlpha(dragging ? RenderUtil.accent(0.6F) : RenderUtil.TEXT, alpha));

        int trackX = trackX(x, width);
        int trackWidth = trackWidth(width);
        int trackY = y + 12;
        RenderUtil.roundRect(context, trackX, trackY, trackWidth, TRACK_HEIGHT, 2,
                RenderUtil.scaleAlpha(RenderUtil.TRACK, alpha));

        int filled = Math.max(0, Math.round(display * trackWidth));
        if (filled > 0) {
            RenderUtil.roundGradient(context, trackX, trackY, filled, TRACK_HEIGHT, 2,
                    RenderUtil.scaleAlpha(RenderUtil.ACCENT_FROM, alpha),
                    RenderUtil.scaleAlpha(RenderUtil.ACCENT_TO, alpha));
        }

        int handleX = trackX + Math.round(display * (trackWidth - 5));
        int handleColor = dragging ? 0xFFFFFFFF : RenderUtil.lerpColor(RenderUtil.accent(0.5F), 0xFFFFFFFF, 0.4F);
        RenderUtil.roundRect(context, handleX, trackY - 2, 5, TRACK_HEIGHT + 4, 2,
                RenderUtil.scaleAlpha(handleColor, alpha));
        if (dragging) {
            RenderUtil.roundRect(context, handleX - 1, trackY - 3, 7, TRACK_HEIGHT + 6, 3,
                    RenderUtil.scaleAlpha(RenderUtil.withAlpha(RenderUtil.accent(0.5F), 70), alpha));
        }
    }

    private void apply(int x, int width, double mouseX) {
        int trackX = trackX(x, width);
        int trackWidth = trackWidth(width);
        double fraction = (mouseX - trackX) / (double) trackWidth;
        fraction = Math.max(0.0D, Math.min(1.0D, fraction));
        double span = value.getMax() - value.getMin();
        double raw = value.getMin() + fraction * span;
        double step = value.getStep() * (Screen.hasShiftDown() ? 10.0D : 1.0D);
        if (step > 0.0D) {
            raw = value.getMin() + Math.round((raw - value.getMin()) / step) * step;
        }
        value.set(raw);
    }

    @Override
    public boolean mouseClicked(int x, int y, int width, double mouseX, double mouseY, int button) {
        int trackY = y + 10;
        if (!RenderUtil.inside(mouseX, mouseY, x, trackY, width, HEIGHT - 8)) {
            return false;
        }
        if (Screen.hasAltDown()) {
            value.reset();
            return true;
        }
        dragging = true;
        apply(x, width, mouseX);
        return true;
    }

    @Override
    public boolean mouseDragged(int x, int y, int width, double mouseX, double mouseY) {
        if (!dragging) {
            return false;
        }
        apply(x, width, mouseX);
        return true;
    }

    @Override
    public boolean mouseReleased() {
        if (!dragging) {
            return false;
        }
        dragging = false;
        return true;
    }
}
