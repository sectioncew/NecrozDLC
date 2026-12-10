package com.necrozd.client.gui;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ClientPreferences;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import com.necrozd.client.core.Setting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Premium Deluxe ClickGUI — LiquidBounce-inspired glassmorphism with smooth animations,
 * ripple effects on click, and frame-rate independent easing.
 */
public final class ClickGuiScreen extends Screen {

    private static final int PANEL_WIDTH = 160;
    private static final int PANEL_HEADER = 26;
    private static final int MODULE_HEIGHT = 22;
    private static final int SETTING_HEIGHT = 20;
    private static final int CORNER_RADIUS = 8;

    private final List<Panel> panels = new ArrayList<>();
    private float openProgress;
    private float bgAlpha;

    public ClickGuiScreen() {
        super(Text.literal("NECROZDLC"));
    }

    @Override
    protected void init() {
        super.init();
        if (!panels.isEmpty()) return;

        int x = 40;
        int y = 50;
        int columnCount = 0;
        int maxPerColumn = Math.max(1, (height - 100) / 220);

        for (ModuleCategory category : ModuleCategory.values()) {
            List<Module> modules = NecrozDLCClient.MODULES.byCategory(category);
            if (modules.isEmpty()) continue;
            if (columnCount >= maxPerColumn && columnCount > 0) {
                x += PANEL_WIDTH + 16;
                y = 50;
                columnCount = 0;
            }
            Panel panel = new Panel(category, x, y);
            panel.introDelay = panels.size() * 50;
            panels.add(panel);
            y += Math.min(240, PANEL_HEADER + modules.size() * MODULE_HEIGHT + 8) + 16;
            columnCount++;
        }
        openProgress = 0.0F;
        bgAlpha = 0.0F;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        float dt = RenderUtil.getDeltaSeconds();
        openProgress = RenderUtil.animate("gui.open", 1.0F, 6.0F);
        bgAlpha = RenderUtil.animate("gui.bg", 1.0F, 5.0F);

        // Premium dark background with subtle vignette
        int bgTop = RenderUtil.withAlpha(0xFF05050A, Math.round(245 * bgAlpha));
        int bgBottom = RenderUtil.withAlpha(0xFF0A0A10, Math.round(250 * bgAlpha));
        context.fillGradient(0, 0, width, height, bgTop, bgBottom);

        // Top title bar with glass effect
        drawTitleBar(context, mouseX, mouseY);

        // Render panels (with intro stagger)
        long sinceOpen = (long) (openProgress * 2000);
        for (Panel panel : panels) {
            panel.render(context, mouseX, mouseY, dt, sinceOpen, openProgress);
        }

        // Render ripples
        RenderUtil.renderRipples(context);

        // Footer hint
        String hint = "Left-click: toggle  •  Right-click: settings  •  Drag header: move  •  ESC: close";
        int hintWidth = RenderUtil.width(hint);
        RenderUtil.text(context, hint, (width - hintWidth) / 2, height - 14,
                RenderUtil.withAlpha(Palette.TEXT_FAINT, Math.round(200 * openProgress)), false);
    }

    private void drawTitleBar(DrawContext context, int mouseX, int mouseY) {
        int barHeight = 32;
        RenderUtil.glass(context, 0, 0, width, barHeight, 0);
        RenderUtil.hairline(context, 0, barHeight - 1, width,
                RenderUtil.withAlpha(Palette.ACCENT_FROM, 200),
                RenderUtil.withAlpha(Palette.ACCENT_B, 200));

        String title = "NECROZDLC";
        RenderUtil.text(context, title, 14, 11, Palette.TEXT, false);

        String version = "v" + NecrozDLCClient.getVersion();
        int titleWidth = RenderUtil.width(title);
        RenderUtil.text(context, version, 14 + titleWidth + 8, 12, Palette.TEXT_DIM, false);

        String stats = NecrozDLCClient.MODULES.enabledCount() + "/" + NecrozDLCClient.MODULES.size() + " modules";
        int statsWidth = RenderUtil.width(stats);
        RenderUtil.text(context, stats, width - statsWidth - 14, 12, Palette.TEXT_DIM, false);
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
        for (Panel panel : panels) {
            panel.mouseReleased(mouseX, mouseY, button);
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        for (Panel panel : panels) {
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

    // ===== PANEL =====
    private static final class Panel {
        private final ModuleCategory category;
        private final List<Module> modules;
        private float x, y, targetX, targetY;
        private float dragOffsetX, dragOffsetY;
        private boolean dragging;
        private float scroll, targetScroll;
        private float expandProgress;
        private boolean expanded = true;
        private Module expandedModule;
        private long introDelay;
        private float introProgress;

        // Smooth hover state
        private float headerHover;

        Panel(ModuleCategory category, float x, float y) {
            this.category = category;
            this.x = this.targetX = x;
            this.y = this.targetY = y;
            this.modules = NecrozDLCClient.MODULES.byCategory(category);
        }

        int contentHeight() {
            int h = 0;
            for (Module m : modules) {
                h += MODULE_HEIGHT;
                if (expandedModule == m) {
                    h += m.getSettings().size() * SETTING_HEIGHT + 8;
                }
            }
            return h;
        }

        int visibleContent() {
            return Math.min(contentHeight(), 220);
        }

        void render(DrawContext context, int mouseX, int mouseY, float dt, long sinceOpen, float global) {
            // Intro animation with stagger
            float introStart = sinceOpen - introDelay;
            float introRaw = Math.max(0.0F, Math.min(1.0F, introStart / 400.0F));
            introProgress = RenderUtil.animate("panel.intro." + category.name(),
                    RenderUtil.easeOutCubic(introRaw), 8.0F);

            // Smooth movement
            x = RenderUtil.animate("panel.x." + category.name(), targetX, 16.0F);
            y = RenderUtil.animate("panel.y." + category.name(), targetY, 16.0F);
            scroll = RenderUtil.animate("panel.scroll." + category.name(), targetScroll, 14.0F);
            expandProgress = RenderUtil.animate("panel.expand." + category.name(),
                    expanded ? 1.0F : 0.0F, 12.0F);

            int ix = Math.round(x);
            int iy = Math.round(y + (1.0F - introProgress) * 30.0F);
            int panelHeight = PANEL_HEADER + visibleContent() + 8;

            // Smooth header hover
            boolean headerHovered = RenderUtil.inside(mouseX, mouseY, ix, iy, PANEL_WIDTH, PANEL_HEADER)
                    || dragging;
            headerHover = RenderUtil.animate("panel.hover." + category.name(),
                    headerHovered ? 1.0F : 0.0F, 10.0F);

            // Scale intro effect
            float scale = 0.8F + 0.2F * introProgress;
            MatrixStack matrices = context.getMatrices();
            matrices.push();
            float cx = ix + PANEL_WIDTH / 2.0F;
            float cy = iy + panelHeight / 2.0F;
            matrices.translate(cx, cy, 0);
            matrices.scale(scale, scale, 1.0F);
            matrices.translate(-cx, -cy, 0);

            // Render panel body
            renderBody(context, ix, iy, panelHeight, mouseX, mouseY, global);

            matrices.pop();
        }

        private void renderBody(DrawContext context, int ix, int iy, int panelHeight,
                                int mouseX, int mouseY, float global) {
            int a = Math.round(global * introProgress * 255.0F);
            if (a < 4) return;

            // Drop shadow
            context.fill(ix + 3, iy + 5, ix + PANEL_WIDTH + 3, iy + panelHeight + 5,
                    RenderUtil.withAlpha(0x000000, a / 3));

            // Glass body
            RenderUtil.glass(context, ix, iy, PANEL_WIDTH, panelHeight, CORNER_RADIUS);

            // Header with gradient tint by category
            int tint = category.tint();
            int headerTop = RenderUtil.lerpColor(tint, 0xFF1A1A22, 0.4F);
            int headerBottom = RenderUtil.lerpColor(tint, 0xFF101014, 0.6F);
            context.fillGradient(ix + 1, iy + 1, ix + PANEL_WIDTH - 1, iy + PANEL_HEADER - 1,
                    RenderUtil.withAlpha(headerTop, Math.round(220 * global * introProgress)),
                    RenderUtil.withAlpha(headerBottom, Math.round(80 * global * introProgress)));

            // Hover glow on header
            if (headerHover > 0.01F) {
                context.fill(ix + 1, iy + 1, ix + PANEL_WIDTH - 1, iy + PANEL_HEADER - 1,
                        RenderUtil.withAlpha(tint, Math.round(40 * headerHover * global)));
            }

            // Category name
            String name = category.label();
            RenderUtil.text(context, name, ix + 10, iy + 9,
                    RenderUtil.withAlpha(0xFFFFFF, Math.round(255 * global * introProgress)), false);

            // Module count badge
            String count = Integer.toString(modules.size());
            int countWidth = RenderUtil.width(count);
            int badgeX = ix + PANEL_WIDTH - countWidth - 16;
            RenderUtil.roundRect(context, badgeX - 4, iy + 7, countWidth + 8, 14, 4,
                    RenderUtil.withAlpha(0x000000, Math.round(80 * global * introProgress)));
            RenderUtil.text(context, count, badgeX, iy + 10,
                    RenderUtil.withAlpha(0xFFFFFF, Math.round(200 * global * introProgress)), false);

            // Content
            if (expanded && expandProgress > 0.05F) {
                int contentY = iy + PANEL_HEADER;
                int contentHeight = visibleContent();
                RenderUtil.scissor(context, ix + 1, contentY, PANEL_WIDTH - 2, contentHeight);

                int moduleY = contentY - Math.round(scroll);
                for (Module module : modules) {
                    if (moduleY >= contentY - MODULE_HEIGHT && moduleY < contentY + contentHeight) {
                        renderModule(context, module, ix + 4, moduleY, PANEL_WIDTH - 8,
                                mouseX, mouseY, global * introProgress * expandProgress);
                    }
                    moduleY += MODULE_HEIGHT;
                    if (expandedModule == module) {
                        moduleY += module.getSettings().size() * SETTING_HEIGHT + 8;
                    }
                }

                RenderUtil.endScissor(context);

                // Scrollbar
                int totalContent = contentHeight();
                if (totalContent > contentHeight) {
                    float scrollRatio = scroll / (totalContent - contentHeight);
                    int barHeight = Math.max(16, Math.round((float) contentHeight / totalContent * contentHeight));
                    int barY = contentY + Math.round(scrollRatio * (contentHeight - barHeight));
                    RenderUtil.roundRect(context, ix + PANEL_WIDTH - 4, barY, 3, barHeight, 2,
                            RenderUtil.withAlpha(Palette.ACCENT_FROM,
                                    Math.round(180 * global * introProgress)));
                }
            }
        }

        private void renderModule(DrawContext context, Module module, int x, int y, int width,
                                  double mouseX, double mouseY, float global) {
            boolean hovered = RenderUtil.inside(mouseX, mouseY, x, y, width, MODULE_HEIGHT);
            float hoverT = RenderUtil.animate("mod.hover." + module.getId(),
                    hovered ? 1.0F : 0.0F, 12.0F);
            float enableT = RenderUtil.animate("mod.enable." + module.getId(),
                    module.isEnabled() ? 1.0F : 0.0F, 10.0F);

            int a = Math.round(global * 255.0F);
            if (a < 4) return;

            // Hover background
            int bgColor = RenderUtil.lerpColor(
                    RenderUtil.withAlpha(0x000000, 0),
                    RenderUtil.withAlpha(Palette.ACCENT_FROM, 40), hoverT);
            if ((bgColor >>> 24) > 0) {
                RenderUtil.roundRect(context, x, y + 1, width, MODULE_HEIGHT - 2, 4, bgColor);
            }

            // Enabled indicator bar (left side, gradient)
            if (enableT > 0.01F) {
                int barColor = RenderUtil.withAlpha(
                        RenderUtil.accent(0.5F), Math.round(255 * enableT * global));
                RenderUtil.roundRect(context, x, y + 4, 2, MODULE_HEIGHT - 8, 1, barColor);
            }

            // Module name
            int textColor = RenderUtil.lerpColor(Palette.TEXT_DIM, Palette.TEXT, enableT);
            RenderUtil.text(context, module.getName(), x + 8, y + 7,
                    RenderUtil.withAlpha(textColor, a), false);

            // Settings indicator
            if (!module.getSettings().isEmpty()) {
                String indicator = (expandedModule == module) ? "−" : "+";
                RenderUtil.text(context, indicator, x + width - 10, y + 7,
                        RenderUtil.withAlpha(Palette.TEXT_FAINT, a), false);
            }

            // Expanded settings
            if (expandedModule == module) {
                int settingY = y + MODULE_HEIGHT + 3;
                for (Setting setting : module.getSettings()) {
                    renderSetting(context, setting, x + 6, settingY, width - 12, mouseX, mouseY, global);
                    settingY += SETTING_HEIGHT;
                }
            }
        }

        private void renderSetting(DrawContext context, Setting setting, int x, int y, int width,
                                   double mouseX, double mouseY, float global) {
            int a = Math.round(global * 255.0F);
            if (a < 4) return;

            context.fill(x, y, x + width, y + SETTING_HEIGHT - 2,
                    RenderUtil.withAlpha(0x000000, Math.round(40 * global)));

            if (setting instanceof BooleanSetting bs) {
                String label = RenderUtil.truncate(bs.getName(), width - 32);
                RenderUtil.text(context, label, x + 4, y + 6,
                        RenderUtil.withAlpha(Palette.TEXT_DIM, a), false);

                // Animated pill toggle
                float pillT = RenderUtil.animate("set." + setting.getId(), bs.get() ? 1.0F : 0.0F, 12.0F);
                int pillX = x + width - 26;
                int pillY = y + 5;
                int pillW = 22, pillH = 10;
                int pillBg = RenderUtil.lerpColor(Palette.GRAPHITE, Palette.ACCENT_FROM, pillT);
                RenderUtil.roundRect(context, pillX, pillY, pillW, pillH, pillH / 2,
                        RenderUtil.withAlpha(pillBg, a));
                int knobX = pillX + 1 + Math.round((pillW - pillH) * pillT);
                RenderUtil.roundRect(context, knobX, pillY + 1, pillH - 2, pillH - 2, (pillH - 2) / 2,
                        RenderUtil.withAlpha(0xFFFFFF, a));

            } else if (setting instanceof NumberSetting ns) {
                String label = RenderUtil.truncate(ns.getName(), width - 50);
                RenderUtil.text(context, label, x + 4, y + 2,
                        RenderUtil.withAlpha(Palette.TEXT_DIM, a), false);
                String value = ns.format();
                int valueWidth = RenderUtil.width(value);
                RenderUtil.text(context, value, x + width - valueWidth - 4, y + 2,
                        RenderUtil.withAlpha(Palette.TEXT, a), false);

                // Animated slider
                int sliderY = y + 12;
                context.fill(x + 4, sliderY + 1, x + width - 4, sliderY + 3,
                        RenderUtil.withAlpha(Palette.BORDER, 200));
                int filled = Math.round((float) ns.getFraction() * (width - 8));
                if (filled > 0) {
                    context.fillGradient(x + 4, sliderY + 1, x + 4 + filled, sliderY + 3,
                            RenderUtil.withAlpha(Palette.ACCENT_FROM, a),
                            RenderUtil.withAlpha(Palette.ACCENT_TO, a));
                }
                int handleX = x + 4 + Math.round((float) ns.getFraction() * (width - 12));
                RenderUtil.roundRect(context, handleX, sliderY - 1, 4, 6, 2,
                        RenderUtil.withAlpha(0xFFFFFF, a));

            } else if (setting instanceof ModeSetting ms) {
                String label = RenderUtil.truncate(ms.getName(), width - 16);
                RenderUtil.text(context, label, x + 4, y + 2,
                        RenderUtil.withAlpha(Palette.TEXT_DIM, a), false);
                String mode = "< " + ms.get() + " >";
                int modeWidth = RenderUtil.width(mode);
                RenderUtil.text(context, mode, x + (width - modeWidth) / 2, y + 11,
                        RenderUtil.withAlpha(Palette.ACCENT_FROM, a), false);
            }
        }

        boolean mouseClicked(double mouseX, double mouseY, int button) {
            int ix = Math.round(x);
            int iy = Math.round(y);
            int panelHeight = PANEL_HEADER + visibleContent() + 8;

            // Header click
            if (RenderUtil.inside(mouseX, mouseY, ix, iy, PANEL_WIDTH, PANEL_HEADER)) {
                if (button == 0) {
                    dragging = true;
                    dragOffsetX = (float) (mouseX - x);
                    dragOffsetY = (float) (mouseY - y);
                    RenderUtil.spawnRipple((int) mouseX, (int) mouseY, category.tint(), 60);
                    return true;
                }
                if (button == 1) {
                    expanded = !expanded;
                    RenderUtil.spawnRipple(ix + PANEL_WIDTH / 2, iy + PANEL_HEADER / 2,
                            category.tint(), 40);
                    return true;
                }
            }

            // Module click
            if (expanded && mouseX >= ix && mouseX < ix + PANEL_WIDTH
                    && mouseY >= iy + PANEL_HEADER && mouseY < iy + panelHeight) {
                int moduleY = iy + PANEL_HEADER - Math.round(scroll);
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
                            return true;
                        }
                    }
                    moduleY += MODULE_HEIGHT;
                    if (expandedModule == module) {
                        moduleY += module.getSettings().size() * SETTING_HEIGHT + 8;
                    }
                }

                // Setting click
                if (expandedModule != null) {
                    moduleY = iy + PANEL_HEADER - Math.round(scroll);
                    for (Module module : modules) {
                        moduleY += MODULE_HEIGHT;
                        if (expandedModule == module) {
                            int settingY = moduleY + 3;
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
                if (mouseX >= x + width - 26) {
                    bs.toggle();
                }
            } else if (setting instanceof NumberSetting ns) {
                if (mouseY >= y + 11 && mouseY < y + 16) {
                    float fraction = (float) ((mouseX - (x + 4)) / (width - 8.0F));
                    fraction = Math.max(0.0F, Math.min(1.0F, fraction));
                    double span = ns.getMax() - ns.getMin();
                    ns.set(ns.getMin() + fraction * span);
                }
            } else if (setting instanceof ModeSetting ms) {
                ms.cycle(button == 0 ? 1 : -1);
            }
        }

        void mouseReleased(double mouseX, double mouseY, int button) {
            dragging = false;
        }

        boolean mouseDragged(double mouseX, double mouseY, double deltaX, double deltaY) {
            if (dragging) {
                targetX = (float) (mouseX - dragOffsetX);
                targetY = (float) (mouseY - dragOffsetY);
                return true;
            }
            return false;
        }

        boolean mouseScrolled(double mouseX, double mouseY, double amount) {
            int ix = Math.round(x);
            int iy = Math.round(y);
            int panelHeight = PANEL_HEADER + visibleContent() + 8;

            if (!RenderUtil.inside(mouseX, mouseY, ix, iy, PANEL_WIDTH, panelHeight)) return false;
            int totalContent = contentHeight();
            int visible = visibleContent();
            if (totalContent <= visible) return false;
            float maxScroll = totalContent - visible;
            targetScroll = Math.max(0.0F, Math.min(maxScroll, targetScroll - (float) amount * 20.0F));
            return true;
        }
    }
}