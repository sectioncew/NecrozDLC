package com.necrozd.client.gui;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import com.necrozd.client.core.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 115;
    private static final int PANEL_HEADER_HEIGHT = 22;
    private static final int MODULE_HEIGHT = 18;
    private static final int SETTING_HEIGHT = 18;
    private static final int CORNER_RADIUS = 6;

    private final List<CategoryPanel> panels = new ArrayList<>();
    private long openTime;
    private float introProgress = 0;
    private float bgAlpha = 0;

    public ClickGuiScreen() {
        super(Text.literal("NECROZDLC ClickGUI"));
    }

    @Override
    protected void init() {
        super.init();
        panels.clear();

        int x = 30;
        int y = 40;
        int columnCount = 0;
        int maxPerColumn = Math.max(1, (height - 80) / 240);

        for (ModuleCategory category : ModuleCategory.values()) {
            List<Module> modules = NecrozDLCClient.MODULES.byCategory(category);
            if (modules.isEmpty()) continue;

            if (columnCount >= maxPerColumn && columnCount > 0) {
                x += PANEL_WIDTH + 12;
                y = 40;
                columnCount = 0;
            }

            CategoryPanel panel = new CategoryPanel(category, x, y, modules);
            panel.introDelay = panels.size() * 60;
            panels.add(panel);
            y += Math.min(240, PANEL_HEADER_HEIGHT + modules.size() * MODULE_HEIGHT + 8) + 12;
            columnCount++;
        }

        this.openTime = Util.getMeasuringTimeMs();
        this.introProgress = 0;
        this.bgAlpha = 0;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        long currentTime = Util.getMeasuringTimeMs();
        long elapsed = currentTime - openTime;
        float rawIntro = MathHelper.clamp(elapsed / 500.0f, 0, 1);
        introProgress = RenderUtil.easeOutCubic(rawIntro);
        bgAlpha = RenderUtil.approach(bgAlpha, 1.0F, delta, 6.0F);

        int bgTop = RenderUtil.withAlpha(Palette.BG_TOP, Math.round(240 * bgAlpha));
        int bgBottom = RenderUtil.withAlpha(Palette.BG_BOTTOM, Math.round(250 * bgAlpha));
        context.fillGradient(0, 0, width, height, bgTop, bgBottom);

        drawTitleBar(context, mouseX, mouseY);

        for (CategoryPanel panel : panels) {
            panel.render(context, mouseX, mouseY, delta, elapsed, introProgress);
        }

        RenderUtil.renderRipples(context);

        String hint = "Left-click: toggle  •  Right-click: settings  •  Drag header: move  •  ESC: close";
        int hintWidth = RenderUtil.width(hint);
        if (hintWidth > 0) {
            RenderUtil.text(context, hint, (width - hintWidth) / 2, height - 16,
                    RenderUtil.withAlpha(Palette.TEXT_FAINT, Math.round(180 * introProgress)), false);
        }
    }

    private void drawTitleBar(DrawContext context, int mouseX, int mouseY) {
        int barHeight = 30;
        RenderUtil.glass(context, 0, 0, width, barHeight, 0);
        RenderUtil.hairline(context, 0, barHeight - 1, width,
                RenderUtil.withAlpha(Palette.ACCENT_FROM, 220),
                RenderUtil.withAlpha(Palette.ACCENT_TO, 220));

        String title = "NECROZDLC";
        RenderUtil.text(context, title, 14, 9, Palette.TEXT, false);

        String version = "v" + NecrozDLCClient.getVersion();
        int titleWidth = RenderUtil.width(title);
        RenderUtil.text(context, version, 14 + titleWidth + 8, 11, Palette.TEXT_DIM, false);

        String stats = NecrozDLCClient.MODULES.enabledCount() + "/" + NecrozDLCClient.MODULES.size() + " enabled";
        int statsWidth = RenderUtil.width(stats);
        RenderUtil.text(context, stats, width - statsWidth - 14, 11, Palette.TEXT_DIM, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = panels.size() - 1; i >= 0; i--) {
            if (panels.get(i).mouseClicked(mouseX, mouseY, button)) return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        for (CategoryPanel panel : panels) {
            panel.mouseReleased();
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        for (CategoryPanel panel : panels) {
            if (panel.mouseDragged(mouseX, mouseY, deltaX, deltaY)) return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        for (int i = panels.size() - 1; i >= 0; i--) {
            if (panels.get(i).mouseScrolled(mouseX, mouseY, verticalAmount)) return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static class CategoryPanel {
        private final ModuleCategory category;
        private final List<Module> modules;
        private float x, y;
        private float targetX, targetY;
        private float dragOffsetX, dragOffsetY;
        private boolean dragging = false;
        private float scroll = 0, targetScroll = 0;
        private float expandProgress = 1.0F;
        private boolean expanded = true;
        private Module expandedModule = null;
        private float expandedModuleProgress = 0;
        private float headerHover = 0;
        private long introDelay;
        private long lastUpdateMs;

        public CategoryPanel(ModuleCategory category, float x, float y, List<Module> modules) {
            this.category = category;
            this.x = this.targetX = x;
            this.y = this.targetY = y;
            this.modules = modules;
            this.lastUpdateMs = Util.getMeasuringTimeMs();
        }

        private int contentHeight() {
            int h = 0;
            for (Module m : modules) {
                h += MODULE_HEIGHT;
                if (expandedModule == m) {
                    h += m.getSettings().size() * SETTING_HEIGHT + 8;
                }
            }
            return h;
        }

        private int visibleContent() {
            return Math.min(contentHeight(), 220);
        }

        public void render(DrawContext context, int mouseX, int mouseY, float dt,
                           long sinceOpen, float globalAlpha) {
            long now = Util.getMeasuringTimeMs();
            float frameDt = (now - lastUpdateMs) / 1000.0F;
            lastUpdateMs = now;

            float introStart = sinceOpen - introDelay;
            float introRaw = MathHelper.clamp(introStart / 400.0F, 0.0F, 1.0F);
            float introEased = RenderUtil.easeOutCubic(introRaw);

            x = RenderUtil.approach(x, targetX, frameDt, 16.0F);
            y = RenderUtil.approach(y, targetY, frameDt, 16.0F);
            scroll = RenderUtil.approach(scroll, targetScroll, frameDt, 14.0F);
            expandProgress = RenderUtil.approach(expandProgress, expanded ? 1.0F : 0.0F, frameDt, 12.0F);

            int ix = Math.round(x);
            int iy = Math.round(y + (1.0F - introEased) * 30.0F);
            int panelHeight = PANEL_HEADER_HEIGHT + visibleContent() + 8;

            boolean headerHovered = RenderUtil.inside(mouseX, mouseY, ix, iy, PANEL_WIDTH, PANEL_HEADER_HEIGHT)
                    || dragging;
            headerHover = RenderUtil.approach(headerHover, headerHovered ? 1.0F : 0.0F, frameDt, 10.0F);

            float scale = 0.85F + 0.15F * introEased;
            int alpha = Math.round(globalAlpha * introEased * 255.0F);
            if (alpha < 4) return;

            context.fill(ix + 3, iy + 5, ix + PANEL_WIDTH + 3, iy + panelHeight + 5,
                    RenderUtil.withAlpha(0x000000, alpha / 3));

            RenderUtil.glass(context, ix, iy, PANEL_WIDTH, panelHeight, CORNER_RADIUS);

            int tint = category.tint();
            int headerTop = RenderUtil.lerpColor(tint, 0xFF1A1A22, 0.4F);
            int headerBottom = RenderUtil.lerpColor(tint, 0xFF101014, 0.6F);
            context.fillGradient(ix + 1, iy + 1, ix + PANEL_WIDTH - 1, iy + PANEL_HEADER_HEIGHT - 1,
                    RenderUtil.withAlpha(headerTop, Math.round(220 * globalAlpha * introEased)),
                    RenderUtil.withAlpha(headerBottom, Math.round(80 * globalAlpha * introEased)));

            if (headerHover > 0.01F) {
                context.fill(ix + 1, iy + 1, ix + PANEL_WIDTH - 1, iy + PANEL_HEADER_HEIGHT - 1,
                        RenderUtil.withAlpha(tint, Math.round(50 * headerHover * globalAlpha)));
            }

            RenderUtil.text(context, category.label(), ix + 10, iy + 7,
                    RenderUtil.withAlpha(0xFFFFFF, Math.round(255 * globalAlpha * introEased)), false);

            String count = Integer.toString(modules.size());
            int countWidth = RenderUtil.width(count);
            int badgeX = ix + PANEL_WIDTH - countWidth - 16;
            RenderUtil.roundRect(context, badgeX - 4, iy + 6, countWidth + 8, 12, 3,
                    RenderUtil.withAlpha(0x000000, Math.round(100 * globalAlpha * introEased)));
            RenderUtil.text(context, count, badgeX, iy + 8,
                    RenderUtil.withAlpha(0xFFFFFF, Math.round(220 * globalAlpha * introEased)), false);

            if (expanded && expandProgress > 0.05F) {
                int contentY = iy + PANEL_HEADER_HEIGHT;
                int contentHeight = visibleContent();
                RenderUtil.scissor(context, ix + 1, contentY, PANEL_WIDTH - 2, contentHeight);

                int moduleY = contentY - Math.round(scroll);
                int moduleIndex = 0;
                for (Module module : modules) {
                    float moduleStagger = moduleIndex * 0.04F;
                    float moduleProgress = MathHelper.clamp(
                            (expandProgress - moduleStagger) / (1.0F - moduleStagger), 0, 1);

                    if (moduleY >= contentY - MODULE_HEIGHT && moduleY < contentY + contentHeight
                            && moduleProgress > 0.01F) {
                        renderModule(context, module, ix + 4, moduleY, PANEL_WIDTH - 8,
                                mouseX, mouseY, globalAlpha * introEased * moduleProgress, frameDt);
                    }
                    moduleY += MODULE_HEIGHT;
                    if (expandedModule == module) {
                        moduleY += module.getSettings().size() * SETTING_HEIGHT + 8;
                    }
                    moduleIndex++;
                }

                RenderUtil.endScissor(context);

                int totalContent = contentHeight();
                if (totalContent > contentHeight) {
                    float scrollRatio = scroll / (totalContent - contentHeight);
                    int barHeight = Math.max(16, Math.round((float) contentHeight / totalContent * contentHeight));
                    int barY = contentY + Math.round(scrollRatio * (contentHeight - barHeight));
                    RenderUtil.roundRect(context, ix + PANEL_WIDTH - 4, barY, 3, barHeight, 2,
                            RenderUtil.withAlpha(Palette.ACCENT_FROM,
                                    Math.round(180 * globalAlpha * introEased)));
                }
            }

            RenderUtil.roundBorder(context, ix, iy, PANEL_WIDTH, panelHeight, CORNER_RADIUS,
                    RenderUtil.withAlpha(Palette.BORDER_HI, Math.round(140 * globalAlpha * introEased)));
        }

        private void renderModule(DrawContext context, Module module, int x, int y, int width,
                                  double mouseX, double mouseY, float alpha, float dt) {
            boolean hovered = RenderUtil.inside(mouseX, mouseY, x, y, width, MODULE_HEIGHT);
            float hoverT = RenderUtil.approach(0, hovered ? 1.0F : 0.0F, dt, 12.0F);
            float enableT = RenderUtil.approach(0, module.isEnabled() ? 1.0F : 0.0F, dt, 10.0F);

            int a = Math.round(alpha * 255.0F);
            if (a < 4) return;

            int bgColor = RenderUtil.lerpColor(
                    RenderUtil.withAlpha(0x000000, 0),
                    RenderUtil.withAlpha(Palette.ACCENT_FROM, 45), hoverT);
            if ((bgColor >>> 24) > 0) {
                RenderUtil.roundRect(context, x, y + 1, width, MODULE_HEIGHT - 2, 4, bgColor);
            }

            if (enableT > 0.01F) {
                int barColor = RenderUtil.withAlpha(
                        RenderUtil.accent(0.5F), Math.round(255 * enableT * alpha));
                RenderUtil.roundRect(context, x, y + 4, 2, MODULE_HEIGHT - 8, 1, barColor);
            }

            int textColor = RenderUtil.lerpColor(Palette.TEXT_DIM, Palette.TEXT, enableT);
            RenderUtil.text(context, module.getName(), x + 8, y + 5,
                    RenderUtil.withAlpha(textColor, a), false);

            if (!module.getSettings().isEmpty()) {
                String indicator = (expandedModule == module) ? "−" : "+";
                RenderUtil.text(context, indicator, x + width - 10, y + 5,
                        RenderUtil.withAlpha(Palette.TEXT_FAINT, a), false);
            }

            if (expandedModule == module) {
                expandedModuleProgress = RenderUtil.approach(expandedModuleProgress, 1.0F, dt, 10.0F);
                int settingY = y + MODULE_HEIGHT + 3;
                int settingIndex = 0;
                for (Setting setting : module.getSettings()) {
                    float settingStagger = settingIndex * 0.03F;
                    float settingProgress = MathHelper.clamp(
                            (expandedModuleProgress - settingStagger) / (1.0F - settingStagger), 0, 1);

                    if (settingProgress > 0.01F) {
                        int settingAlpha = Math.round(alpha * settingProgress * 255.0F);
                        renderSetting(context, setting, x + 6, settingY, width - 12,
                                mouseX, mouseY, settingAlpha, dt);
                    }
                    settingY += SETTING_HEIGHT;
                    settingIndex++;
                }
            }
        }

        private void renderSetting(DrawContext context, Setting setting, int x, int y, int width,
                                   double mouseX, double mouseY, int alpha, float dt) {
            context.fill(x, y, x + width, y + SETTING_HEIGHT - 2,
                    RenderUtil.withAlpha(0x000000, Math.round(alpha * 0.15F)));

            if (setting instanceof BooleanSetting bs) {
                renderBooleanSetting(context, bs, x, y, width, alpha, dt);
            } else if (setting instanceof NumberSetting ns) {
                renderNumberSetting(context, ns, x, y, width, mouseX, alpha, dt);
            } else if (setting instanceof ModeSetting ms) {
                renderModeSetting(context, ms, x, y, width, alpha);
            }
        }

        private void renderBooleanSetting(DrawContext context, BooleanSetting setting,
                                          int x, int y, int width, int alpha, float dt) {
            String label = RenderUtil.truncate(setting.getName(), width - 32);
            RenderUtil.text(context, label, x + 4, y + 5,
                    RenderUtil.withAlpha(Palette.TEXT_DIM, alpha), false);

            float pillT = RenderUtil.approach(0, setting.get() ? 1.0F : 0.0F, dt, 14.0F);
            int pillX = x + width - 26;
            int pillY = y + 4;
            int pillW = 22, pillH = 10;
            int pillBg = RenderUtil.lerpColor(Palette.GRAPHITE, Palette.ACCENT_FROM, pillT);
            RenderUtil.roundRect(context, pillX, pillY, pillW, pillH, pillH / 2,
                    RenderUtil.withAlpha(pillBg, alpha));

            int knobX = pillX + 1 + Math.round((pillW - pillH) * pillT);
            RenderUtil.roundRect(context, knobX, pillY + 1, pillH - 2, pillH - 2, (pillH - 2) / 2,
                    RenderUtil.withAlpha(0xFFFFFF, alpha));
        }

        private void renderNumberSetting(DrawContext context, NumberSetting setting,
                                         int x, int y, int width, double mouseX, int alpha, float dt) {
            String label = RenderUtil.truncate(setting.getName(), width - 50);
            RenderUtil.text(context, label, x + 4, y + 2,
                    RenderUtil.withAlpha(Palette.TEXT_DIM, alpha), false);

            String value = setting.format();
            int valueWidth = RenderUtil.width(value);
            RenderUtil.text(context, value, x + width - valueWidth - 4, y + 2,
                    RenderUtil.withAlpha(Palette.TEXT, alpha), false);

            int sliderY = y + 12;
            context.fill(x + 4, sliderY + 1, x + width - 4, sliderY + 3,
                    RenderUtil.withAlpha(Palette.BORDER, 200));

            int filled = Math.round((float) setting.getFraction() * (width - 8));
            if (filled > 0) {
                context.fillGradient(x + 4, sliderY + 1, x + 4 + filled, sliderY + 3,
                        RenderUtil.withAlpha(Palette.ACCENT_FROM, alpha),
                        RenderUtil.withAlpha(Palette.ACCENT_TO, alpha));
            }

            int handleX = x + 4 + Math.round((float) setting.getFraction() * (width - 12));
            RenderUtil.roundRect(context, handleX, sliderY - 1, 4, 6, 2,
                    RenderUtil.withAlpha(0xFFFFFF, alpha));
        }

        private void renderModeSetting(DrawContext context, ModeSetting setting,
                                       int x, int y, int width, int alpha) {
            String label = RenderUtil.truncate(setting.getName(), width - 16);
            RenderUtil.text(context, label, x + 4, y + 2,
                    RenderUtil.withAlpha(Palette.TEXT_DIM, alpha), false);

            String mode = "< " + setting.get() + " >";
            int modeWidth = RenderUtil.width(mode);
            RenderUtil.text(context, mode, x + (width - modeWidth) / 2, y + 11,
                    RenderUtil.withAlpha(Palette.ACCENT_FROM, alpha), false);
        }

        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            int ix = Math.round(x);
            int iy = Math.round(y);
            int panelHeight = PANEL_HEADER_HEIGHT + visibleContent() + 8;

            if (RenderUtil.inside(mouseX, mouseY, ix, iy, PANEL_WIDTH, PANEL_HEADER_HEIGHT)) {
                if (button == 0) {
                    dragging = true;
                    dragOffsetX = (float) (mouseX - x);
                    dragOffsetY = (float) (mouseY - y);
                    RenderUtil.spawnRipple((int) mouseX, (int) mouseY, category.tint(), 60);
                    return true;
                }
                if (button == 1) {
                    expanded = !expanded;
                    if (!expanded) expandedModule = null;
                    RenderUtil.spawnRipple(ix + PANEL_WIDTH / 2, iy + PANEL_HEADER_HEIGHT / 2,
                            category.tint(), 40);
                    return true;
                }
            }

            if (expanded && mouseX >= ix && mouseX < ix + PANEL_WIDTH
                    && mouseY >= iy + PANEL_HEADER_HEIGHT && mouseY < iy + panelHeight) {
                int moduleY = iy + PANEL_HEADER_HEIGHT - Math.round(scroll);
                for (Module module : modules) {
                    if (mouseY >= moduleY && mouseY < moduleY + MODULE_HEIGHT) {
                        if (button == 0) {
                            module.toggle();
                            RenderUtil.spawnRipple((int) mouseX, (int) mouseY,
                                    module.isEnabled() ? Palette.ACCENT_FROM : Palette.TEXT_DIM, 30);
                            return true;
                        }
                        if (button == 1 && !module.getSettings().isEmpty()) {
                            expandedModule = (expandedModule == module) ? null : module;
                            expandedModuleProgress = 0;
                            return true;
                        }
                    }
                    moduleY += MODULE_HEIGHT;
                    if (expandedModule == module) {
                        moduleY += module.getSettings().size() * SETTING_HEIGHT + 8;
                    }
                }

                if (expandedModule != null) {
                    int settingY = iy + PANEL_HEADER_HEIGHT - Math.round(scroll);
                    for (Module module : modules) {
                        settingY += MODULE_HEIGHT;
                        if (expandedModule == module) {
                            settingY += 3;
                            for (Setting setting : module.getSettings()) {
                                if (mouseY >= settingY && mouseY < settingY + SETTING_HEIGHT - 2) {
                                    handleSettingClick(setting, ix + 10, settingY,
                                            PANEL_WIDTH - 20, mouseX, mouseY, button);
                                    return true;
                                }
                                settingY += SETTING_HEIGHT;
                            }
                            break;
                        }
                    }
                }
            }
            return false;
        }

        private void handleSettingClick(Setting setting, int x, int y, int width,
                                        double mouseX, double mouseY, int button) {
            if (setting instanceof BooleanSetting bs) {
                if (mouseX >= x + width - 26) bs.toggle();
            } else if (setting instanceof NumberSetting ns) {
                if (mouseY >= y + 11 && mouseY < y + 16) {
                    float fraction = (float) ((mouseX - (x + 4)) / (width - 8.0F));
                    fraction = MathHelper.clamp(fraction, 0.0F, 1.0F);
                    ns.setFraction(fraction);
                }
            } else if (setting instanceof ModeSetting ms) {
                ms.cycle(button == 0 ? 1 : -1);
            }
        }

        public void mouseReleased() {
            dragging = false;
        }

        public boolean mouseDragged(double mouseX, double mouseY, double deltaX, double deltaY) {
            if (dragging) {
                targetX = (float) (mouseX - dragOffsetX);
                targetY = (float) (mouseY - dragOffsetY);
                return true;
            }
            return false;
        }

        public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
            int ix = Math.round(x);
            int iy = Math.round(y);
            int panelHeight = PANEL_HEADER_HEIGHT + visibleContent() + 8;

            if (!RenderUtil.inside(mouseX, mouseY, ix, iy, PANEL_WIDTH, panelHeight)) return false;
            int totalContent = contentHeight();
            int visible = visibleContent();
            if (totalContent <= visible) return false;
            float maxScroll = totalContent - visible;
            targetScroll = MathHelper.clamp(targetScroll - (float) amount * 20.0F, 0.0F, maxScroll);
            return true;
        }
    }
}