package com.necrozd.client.gui.component;

import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.gui.RenderUtil;
import net.minecraft.client.gui.DrawContext;

public final class ModeComponent extends SettingComponent {

    private static final int HEIGHT = 14;
    private static final int BOX_WIDTH = 62;

    private final ModeSetting value;
    private float flash;

    public ModeComponent(ModeSetting setting) {
        super(setting);
        this.value = setting;
    }

    @Override
    public int height() {
        return HEIGHT;
    }

    @Override
    public void render(DrawContext context, int x, int y, int width,
                       double mouseX, double mouseY, float delta, float alpha) {
        flash = RenderUtil.approach(flash, 0.0F, delta, 8.0F);
        String label = RenderUtil.truncate(value.getName(), width - BOX_WIDTH - 10);
        RenderUtil.text(context, label, x + 4, y + 3, RenderUtil.scaleAlpha(RenderUtil.TEXT_DIM, alpha));

        int boxX = x + width - BOX_WIDTH - 3;
        int boxY = y + 1;
        boolean hovered = RenderUtil.inside(mouseX, mouseY, boxX, boxY, BOX_WIDTH, HEIGHT - 2);
        int background = RenderUtil.lerpColor(RenderUtil.ROW_BG, RenderUtil.accent(0.5F),
                hovered ? 0.25F : flash * 0.4F);
        RenderUtil.roundRect(context, boxX, boxY, BOX_WIDTH, HEIGHT - 2, 4,
                RenderUtil.scaleAlpha(background, alpha));
        RenderUtil.roundBorder(context, boxX, boxY, BOX_WIDTH, HEIGHT - 2, 4,
                RenderUtil.scaleAlpha(RenderUtil.withAlpha(RenderUtil.accent(0.5F), hovered ? 150 : 70), alpha));

        RenderUtil.text(context, "<", boxX + 4, boxY + 2,
                RenderUtil.scaleAlpha(RenderUtil.TEXT_DIM, alpha));
        RenderUtil.text(context, ">", boxX + BOX_WIDTH - 8, boxY + 2,
                RenderUtil.scaleAlpha(RenderUtil.TEXT_DIM, alpha));

        String mode = RenderUtil.truncate(value.get(), BOX_WIDTH - 24);
        int textX = boxX + (BOX_WIDTH - RenderUtil.width(mode)) / 2;
        RenderUtil.text(context, mode, textX, boxY + 2,
                RenderUtil.scaleAlpha(RenderUtil.TEXT, alpha));
    }

    @Override
    public boolean mouseClicked(int x, int y, int width, double mouseX, double mouseY, int button) {
        int boxX = x + width - BOX_WIDTH - 3;
        int boxY = y + 1;
        if (!RenderUtil.inside(mouseX, mouseY, boxX, boxY, BOX_WIDTH, HEIGHT - 2)) {
            return false;
        }
        boolean backwards = button == 1 || mouseX < boxX + BOX_WIDTH / 2.0D;
        value.cycle(backwards ? -1 : 1);
        flash = 1.0F;
        return true;
    }
}
