package com.necrozd.client.gui;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.NumberSetting;
import com.necrozd.client.core.Setting;
import com.necrozd.client.gui.component.BooleanComponent;
import com.necrozd.client.gui.component.ModeComponent;
import com.necrozd.client.gui.component.SettingComponent;
import com.necrozd.client.gui.component.SliderComponent;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** One module row: glow bar, hover easing and an inline, animated settings block. */
public final class ModuleButton {

    private static final int ROW_HEIGHT = 16;
    private static final int SETTINGS_PADDING = 4;

    private final Module module;
    private final List<SettingComponent> components = new ArrayList<>();
    private final int settingsHeight;

    private float hover;
    private float enabled;
    private float expand;
    private boolean expanded;

    private int lastX;
    private int lastY;
    private int lastWidth;

    public ModuleButton(Module module) {
        this.module = module;
        int total = 0;
        for (Setting setting : module.getSettings()) {
            SettingComponent component = create(setting);
            if (component != null) {
                components.add(component);
                total += component.height();
            }
        }
        this.settingsHeight = total > 0 ? total + SETTINGS_PADDING : 0;
        this.enabled = module.isEnabled() ? 1.0F : 0.0F;
    }

    private static SettingComponent create(Setting setting) {
        if (setting instanceof BooleanSetting value) {
            return new BooleanComponent(value);
        }
        if (setting instanceof NumberSetting value) {
            return new SliderComponent(value);
        }
        if (setting instanceof ModeSetting value) {
            return new ModeComponent(value);
        }
        return null;
    }

    public Module module() {
        return module;
    }

    public boolean hasSettings() {
        return !components.isEmpty();
    }

    public void collapse() {
        expanded = false;
    }

    public int height() {
        return ROW_HEIGHT + Math.round(expand * settingsHeight);
    }

    public void render(DrawContext context, int x, int y, int width,
                       double mouseX, double mouseY, float delta) {
        lastX = x;
        lastY = y;
        lastWidth = width;

        boolean hovered = RenderUtil.inside(mouseX, mouseY, x, y, width, ROW_HEIGHT);
        hover = RenderUtil.approach(hover, hovered ? 1.0F : 0.0F, delta, 16.0F);
        enabled = RenderUtil.approach(enabled, module.isEnabled() ? 1.0F : 0.0F, delta, 12.0F);
        expand = RenderUtil.approach(expand, expanded ? 1.0F : 0.0F, delta, 14.0F);

        int background = RenderUtil.lerpColor(RenderUtil.ROW_BG,
                RenderUtil.withAlpha(RenderUtil.accent(0.5F), 60), hover * 0.55F);
        RenderUtil.roundRect(context, x, y, width, ROW_HEIGHT, 4, background);

        if (enabled > 0.01F) {
            RenderUtil.glowBar(context, x + 1, y + 3, ROW_HEIGHT - 6,
                    RenderUtil.accent(0.25F + 0.5F * enabled), enabled);
            RenderUtil.roundRect(context, x, y, width, ROW_HEIGHT, 4,
                    RenderUtil.withAlpha(RenderUtil.accent(0.4F), Math.round(26 * enabled)));
        }

        int nameColor = RenderUtil.lerpColor(RenderUtil.TEXT_DIM, RenderUtil.TEXT, Math.max(enabled, hover));
        String name = RenderUtil.truncate(module.getName(), width - (hasSettings() ? 22 : 12));
        RenderUtil.text(context, name, x + 7, y + 4, nameColor, false);

        if (hasSettings()) {
            int arrowX = x + width - 10;
            int arrowColor = RenderUtil.lerpColor(RenderUtil.TEXT_DIM, RenderUtil.accent(0.7F), expand);
            RenderUtil.text(context, expand > 0.5F ? "-" : "+", arrowX, y + 4, arrowColor, false);
        }

        int blockHeight = Math.round(expand * settingsHeight);
        if (blockHeight <= 1) {
            return;
        }
        int blockY = y + ROW_HEIGHT;
        RenderUtil.roundRect(context, x + 2, blockY, width - 4, blockHeight, 4,
                RenderUtil.withAlpha(0xFF0E0E12, Math.round(200 * expand)));

        RenderUtil.scissor(context, x + 2, blockY, width - 4, blockHeight);
        int componentY = blockY + 2;
        float alpha = Math.max(0.0F, Math.min(1.0F, expand));
        for (SettingComponent component : components) {
            component.render(context, x + 3, componentY, width - 8, mouseX, mouseY, delta, alpha);
            componentY += component.height();
        }
        RenderUtil.endScissor(context);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (RenderUtil.inside(mouseX, mouseY, lastX, lastY, lastWidth, ROW_HEIGHT)) {
            if (button == 1) {
                if (hasSettings()) {
                    expanded = !expanded;
                }
                return true;
            }
            module.toggle();
            return true;
        }
        if (expanded && expand > 0.6F) {
            int blockY = lastY + ROW_HEIGHT;
            int blockHeight = Math.round(expand * settingsHeight);
            if (RenderUtil.inside(mouseX, mouseY, lastX + 2, blockY, lastWidth - 4, blockHeight)) {
                int componentY = blockY + 2;
                for (SettingComponent component : components) {
                    if (component.mouseClicked(lastX + 3, componentY, lastWidth - 8,
                            mouseX, mouseY, button)) {
                        return true;
                    }
                    componentY += component.height();
                }
                return true;
            }
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY) {
        if (!expanded) {
            return false;
        }
        int componentY = lastY + ROW_HEIGHT + 2;
        for (SettingComponent component : components) {
            if (component.mouseDragged(lastX + 3, componentY, lastWidth - 8, mouseX, mouseY)) {
                return true;
            }
            componentY += component.height();
        }
        return false;
    }

    public boolean mouseReleased() {
        boolean handled = false;
        for (SettingComponent component : components) {
            handled |= component.mouseReleased();
        }
        return handled;
    }
}
