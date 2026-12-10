package com.necrozd.client.gui.component;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.gui.RenderUtil;
import net.minecraft.client.gui.DrawContext;

public final class BooleanComponent extends SettingComponent {

    private static final int HEIGHT = 14;
    private static final int SWITCH_WIDTH = 18;
    private static final int SWITCH_HEIGHT = 9;

    private final BooleanSetting value;
    private float progress;

    public BooleanComponent(BooleanSetting setting) {
        super(setting);
        this.value = setting;
        this.progress = setting.get() ? 1.0F : 0.0F;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public void render(DrawContext context, int x, int y, int width,
                       double mouseX, double mouseY, float delta, float alpha) {
        progress = RenderUtil.approach(progress, value.get() ? 1.0F : 0.0F, delta, 18.0F);
        boolean hovered = RenderUtil.inside(mouseX, mouseY, x, y, width, HEIGHT);

        String label = RenderUtil.truncate(value.getName(), width - SWITCH_WIDTH - 10);
        RenderUtil.text(context, label, x + 4, y + 3,
                RenderUtil.scaleAlpha(hovered ? RenderUtil.TEXT : RenderUtil.TEXT_DIM, alpha));

        int switchX = x + width - SWITCH_WIDTH - 3;
        int switchY = y + 2;
        int off = RenderUtil.TRACK;
        int on = RenderUtil.accent(0.35F);
        int background = RenderUtil.lerpColor(off, on, progress);
        RenderUtil.roundRect(context, switchX, switchY, SWITCH_WIDTH, SWITCH_HEIGHT, 4,
                RenderUtil.scaleAlpha(background, alpha));

        int knobX = switchX + 1 + Math.round((SWITCH_WIDTH - 9) * progress);
        int knob = RenderUtil.lerpColor(0xFF6B6B76, 0xFFFFFFFF, progress);
        RenderUtil.roundRect(context, knobX, switchY + 1, 8, SWITCH_HEIGHT - 2, 3,
                RenderUtil.scaleAlpha(knob, alpha));
    }

    @Override
    public boolean mouseClicked(int x, int y, int width, double mouseX, double mouseY, int button) {
        if (!RenderUtil.inside(mouseX, mouseY, x, y, width, HEIGHT)) {
            return false;
        }
        value.toggle();
        return true;
    }
}
