package com.necrozd.client.gui;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import com.necrozd.client.core.Setting;
import com.necrozd.client.gui.theme.Theme;
import com.necrozd.client.gui.theme.ThemeManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {

    public enum Layout { CLASSIC, CS }
    public enum OpenDirection { TOP, BOTTOM, LEFT, RIGHT }

    private final List<Panel> panels = new ArrayList<>();
    private Layout layout = Layout.CLASSIC;
    private OpenDirection openDir = OpenDirection.TOP;
    private long openTime;
    private float openProgress = 0;
    private float bgAlpha = 0;
    private String searchQuery = "";
    private boolean searchFocused = false;
    private Panel draggedPanel = null;
    private String hoveredModuleId = null;
    private String hoveredSettingId = null;
    private long hoverStartTime = 0;

    // Окно GUI (не fullscreen!)
    private int guiX, guiY, guiW, guiH;

    public ClickGuiScreen() {
        super(Text.literal("NECROZDLC ClickGUI"));
    }

    @Override
    protected void init() {
        super.init();
        panels.clear();

        // Окно по центру, ~70% экрана
        guiW = Math.min(720, width - 80);
        guiH = Math.min(480, height - 80);
        guiX = (width - guiW) / 2;
        guiY = (height - guiH) / 2;

        if (layout == Layout.CLASSIC) initClassicLayout();
        else initCSLayout();

        this.openTime = Util.getMeasuringTimeMs();
        this.openProgress = 0;
        this.bgAlpha = 0;
    }

    private void initClassicLayout() {
        int x = guiX + 15;
        int y = guiY + 50;
        int panelWidth = 135;
        int columnCount = 0;
        int maxPerColumn = Math.max(1, (guiH - 80) / 240);

        for (ModuleCategory category : ModuleCategory.values()) {
            List<Module> modules = NecrozDLCClient.MODULES.byCategory(category);
            if (modules.isEmpty()) continue;
            if (columnCount >= maxPerColumn) {
                x += panelWidth + 14;
                y = guiY + 50;
                columnCount = 0;
            }
            Panel panel = new Panel(category, x, y, panelWidth, modules);
            panel.introDelay = panels.size() * 50;
            panels.add(panel);
            y += Math.min(220, Panel.HEADER + modules.size() * Panel.ROW + 10) + 14;
            columnCount++;
        }
    }

    private void initCSLayout() {
        int contentX = guiX + 120;
        int contentY = guiY + 50;
        int contentW = guiW - 135;
        for (ModuleCategory category : ModuleCategory.values()) {
            List<Module> mods = NecrozDLCClient.MODULES.byCategory(category);
            if (mods.isEmpty()) continue;
            panels.add(new Panel(category, contentX, contentY, contentW, mods));
        }
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = Util.getMeasuringTimeMs();
        long elapsed = now - openTime;
        float rawOpen = Math.min(1.0f, elapsed / 350.0f);
        openProgress = RenderUtil.easeOutCubic(rawOpen);
        bgAlpha = RenderUtil.approach(bgAlpha, 1.0F, delta, 6.0F);

        // Лёгкий blur фона (не fullscreen!)
        int bgA = Math.round(120 * openProgress * bgAlpha);
        ctx.fill(0, 0, width, height, RenderUtil.withAlpha(0x000000, bgA));

        // Анимация по направлению
        int offsetX = 0, offsetY = 0;
        float slide = 1.0f - openProgress;
        switch (openDir) {
            case TOP -> offsetY = (int) (-30 * slide);
            case BOTTOM -> offsetY = (int) (30 * slide);
            case LEFT -> offsetX = (int) (-40 * slide);
            case RIGHT -> offsetX = (int) (40 * slide);
        }

        ctx.getMatrices().push();
        ctx.getMatrices().translate(offsetX, offsetY, 0);

        var theme = ThemeManager.current();

        // Основная панель GUI (окно, не fullscreen)
        RenderUtil.glassPanel(ctx, guiX, guiY, guiW, guiH, 12, Math.round(235 * openProgress));

        // Заголовок окна
        renderWindowHeader(ctx, mx, my);

        if (layout == Layout.CS) {
            renderCSSidebar(ctx, mx, my);
        }

        // Панели модулей
        for (Panel p : panels) {
            p.render(ctx, mx - offsetX, my - offsetY, delta, elapsed, openProgress);
        }

        ctx.getMatrices().pop();

        RenderUtil.renderRipples(ctx);
        renderTooltip(ctx, mx, my);
    }

    private void renderWindowHeader(DrawContext ctx, int mx, int my) {
        var theme = ThemeManager.current();
        int headerH = 36;

        // Градиентная полоска сверху
        RenderUtil.hairline(ctx, guiX + 12, guiY + headerH - 1, guiW - 24,
                RenderUtil.withAlpha(theme.accentFrom, 220),
                RenderUtil.withAlpha(theme.accentTo, 220));

        // Логотип
        RenderUtil.text(ctx, "NECROZDLC", guiX + 14, guiY + 12, theme.text, false);
        String ver = "v" + NecrozDLCClient.getVersion();
        int tw = RenderUtil.width("NECROZDLC");
        RenderUtil.text(ctx, ver, guiX + 16 + tw, guiY + 13, theme.textDim, false);

        // Поиск по центру
        int searchW = 220;
        int searchX = guiX + (guiW - searchW) / 2;
        int searchY = guiY + 8;
        boolean searchHover = RenderUtil.inside(mx, my, searchX, searchY, searchW, 22);

        RenderUtil.roundRect(ctx, searchX, searchY, searchW, 22, 6,
                RenderUtil.withAlpha(theme.panelBg, 230));
        int borderCol = searchFocused || searchHover ? theme.accentFrom : theme.border;
        RenderUtil.roundBorder(ctx, searchX, searchY, searchW, 22, 6,
                RenderUtil.withAlpha(borderCol, 220));

        String display = searchFocused || !searchQuery.isEmpty()
                ? (searchQuery + (searchFocused && (System.currentTimeMillis() / 500 % 2 == 0) ? "▏" : ""))
                : "Search...";
        int col = searchFocused || !searchQuery.isEmpty() ? theme.text : theme.textFaint;
        RenderUtil.text(ctx, display, searchX + 8, searchY + 6, col);

        // Тема справа
        String themeName = theme.name;
        int tnw = RenderUtil.width(themeName);
        RenderUtil.text(ctx, themeName, guiX + guiW - tnw - 14, guiY + 12, theme.accentFrom, false);

        // Статистика
        String stats = NecrozDLCClient.MODULES.enabledCount() + "/" + NecrozDLCClient.MODULES.size();
        RenderUtil.text(ctx, stats, guiX + guiW - tnw - RenderUtil.width(stats) - 28, guiY + 12, theme.textDim, false);
    }

    private void renderCSSidebar(DrawContext ctx, int mx, int my) {
        var theme = ThemeManager.current();
        int sidebarX = guiX + 8;
        int sidebarY = guiY + 44;
        int sidebarW = 105;
        int sidebarH = guiH - 52;

        RenderUtil.roundRect(ctx, sidebarX, sidebarY, sidebarW, sidebarH, 8,
                RenderUtil.withAlpha(theme.panelBg, 200));

        int catY = sidebarY + 8;
        for (ModuleCategory cat : ModuleCategory.values()) {
            if (NecrozDLCClient.MODULES.byCategory(cat).isEmpty()) continue;
            boolean hover = RenderUtil.inside(mx, my, sidebarX + 4, catY, sidebarW - 8, 22);
            if (hover) {
                RenderUtil.roundRect(ctx, sidebarX + 4, catY, sidebarW - 8, 22, 5,
                        RenderUtil.withAlpha(theme.accentFrom, 50));
            }
            RenderUtil.text(ctx, cat.label(), sidebarX + 10, catY + 6, theme.text);
            catY += 26;
        }
    }

    private void renderTooltip(DrawContext ctx, int mx, int my) {
        if (hoveredModuleId == null && hoveredSettingId == null) {
            hoverStartTime = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (hoverStartTime == 0) hoverStartTime = now;
        if (now - hoverStartTime < 400) return;

        float fadeIn = Math.min(1.0f, (now - hoverStartTime - 400) / 150.0f);
        var theme = ThemeManager.current();

        String title = "";
        String desc = "";
        if (hoveredModuleId != null) {
            Module m = NecrozDLCClient.MODULES.byId(hoveredModuleId);
            if (m != null) { title = m.getName(); desc = m.getDescription(); }
        } else if (hoveredSettingId != null) {
            String[] parts = hoveredSettingId.split("::");
            if (parts.length == 2) {
                Module m = NecrozDLCClient.MODULES.byId(parts[0]);
                if (m != null) {
                    Setting s = m.getSetting(parts[1]);
                    if (s != null) { title = s.getName(); desc = s.getDescription(); }
                }
            }
        }
        if (title.isEmpty()) return;

        int titleW = RenderUtil.width(title);
        int descW = desc.isEmpty() ? 0 : RenderUtil.width(desc);
        int w = Math.max(titleW, descW) + 16;
        int h = desc.isEmpty() ? 20 : 34;
        int x = mx + 12, y = my + 12;
        if (x + w > width - 5) x = mx - w - 12;
        if (y + h > height - 5) y = my - h - 12;

        int alpha = (int) (fadeIn * 240);
        RenderUtil.roundRect(ctx, x, y, w, h, 6, RenderUtil.withAlpha(theme.panelBg, alpha));
        RenderUtil.roundBorder(ctx, x, y, w, h, 6, RenderUtil.withAlpha(theme.border, alpha));
        RenderUtil.text(ctx, title, x + 8, y + 4, RenderUtil.withAlpha(theme.text, alpha));
        if (!desc.isEmpty()) {
            RenderUtil.text(ctx, RenderUtil.truncate(desc, w - 16), x + 8, y + 18,
                    RenderUtil.withAlpha(theme.textDim, alpha));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // Поиск
        int searchW = 220;
        int searchX = guiX + (guiW - searchW) / 2;
        if (RenderUtil.inside(mx, my, searchX, guiY + 8, searchW, 22)) {
            searchFocused = true;
            return true;
        } else {
            searchFocused = false;
        }

        // Клик по теме — переключение
        var theme = ThemeManager.current();
        int tnw = RenderUtil.width(theme.name);
        if (RenderUtil.inside(mx, my, guiX + guiW - tnw - 14, guiY + 8, tnw + 8, 20)) {
            cycleTheme(button == 0 ? 1 : -1);
            return true;
        }

        // Панели
        for (int i = panels.size() - 1; i >= 0; i--) {
            Panel p = panels.get(i);
            if (p.mouseClicked(mx, my, button)) {
                draggedPanel = p.dragging ? p : null;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void cycleTheme(int dir) {
        Theme[] themes = Theme.values();
        int idx = 0;
        for (int i = 0; i < themes.length; i++) {
            if (themes[i] == ThemeManager.current()) { idx = i; break; }
        }
        idx = ((idx + dir) % themes.length + themes.length) % themes.length;
        ThemeManager.set(themes[idx]);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        for (Panel p : panels) p.mouseReleased();
        draggedPanel = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (draggedPanel != null && draggedPanel.mouseDragged(mx, my)) return true;
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hx, double vy) {
        for (int i = panels.size() - 1; i >= 0; i--) {
            if (panels.get(i).mouseScrolled(mx, my, vy)) return true;
        }
        return super.mouseScrolled(mx, my, hx, vy);
    }

    @Override
    public boolean charTyped(char ch, int mods) {
        if (searchFocused) {
            searchQuery += ch;
            applySearch();
            return true;
        }
        return super.charTyped(ch, mods);
    }

    @Override
    public boolean keyPressed(int code, int scan, int mods) {
        if (searchFocused) {
            if (code == 259 && !searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                applySearch();
                return true;
            }
            if (code == 256) { searchFocused = false; return true; }
        }
        return super.keyPressed(code, scan, mods);
    }

    private void applySearch() {
        String q = searchQuery.toLowerCase();
        for (Panel p : panels) p.applyFilter(q);
    }

    public void setHoveredModule(String id) {
        if ((id == null && hoveredModuleId != null) || (id != null && !id.equals(hoveredModuleId))) {
            hoveredModuleId = id; hoverStartTime = 0;
        }
    }

    public void setHoveredSetting(String id) {
        if ((id == null && hoveredSettingId != null) || (id != null && !id.equals(hoveredSettingId))) {
            hoveredSettingId = id; hoverStartTime = 0;
        }
    }

    @Override
    public boolean shouldPause() { return false; }

    public void setLayout(Layout l) { this.layout = l; init(); }
    public void setOpenDirection(OpenDirection d) { this.openDir = d; }

    // ===== PANEL =====
    private class Panel {
        static final int HEADER = 22;
        static final int ROW = 24;  // Увеличено расстояние между модулями
        static final int SETTING_ROW = 20;

        final ModuleCategory category;
        final List<Module> allModules;
        final List<Module> visibleModules;
        float x, y, targetX, targetY;
        final int width;
        boolean dragging = false;
        float dragOffsetX, dragOffsetY;
        float scroll = 0, targetScroll = 0;
        float expandProgress = 1.0F;
        boolean expanded = true;
        Module expandedModule = null;
        float expandedModuleProgress = 0;
        float headerHover = 0;
        long introDelay;
        long lastUpdateMs;

        Panel(ModuleCategory category, float x, float y, int width, List<Module> mods) {
            this.category = category;
            this.x = this.targetX = x;
            this.y = this.targetY = y;
            this.width = width;
            this.allModules = new ArrayList<>(mods);
            this.visibleModules = new ArrayList<>(mods);
            this.lastUpdateMs = Util.getMeasuringTimeMs();
        }

        int contentHeight() {
            int h = 0;
            for (Module m : visibleModules) {
                h += ROW;
                if (expandedModule == m && !m.getSettings().isEmpty()) {
                    h += m.getSettings().size() * SETTING_ROW + 8;
                }
            }
            return h;
        }

        int visibleContent() {
            return Math.min(contentHeight(), 220);
        }

        void render(DrawContext ctx, int mx, int my, float dt, long sinceOpen, float globalAlpha) {
            long now = Util.getMeasuringTimeMs();
            float frameDt = Math.min(0.05f, (now - lastUpdateMs) / 1000.0f);
            lastUpdateMs = now;

            float introStart = sinceOpen - introDelay;
            float introRaw = MathHelper.clamp(introStart / 400.0F, 0.0F, 1.0F);
            float introEased = RenderUtil.easeOutCubic(introRaw);

            x = RenderUtil.approach(x, targetX, frameDt, 16.0F);
            y = RenderUtil.approach(y, targetY, frameDt, 16.0F);
            scroll = RenderUtil.approach(scroll, targetScroll, frameDt, 14.0F);
            expandProgress = RenderUtil.approach(expandProgress, expanded ? 1.0F : 0.0F, frameDt, 12.0F);

            int ix = Math.round(x);
            int iy = Math.round(y + (1.0F - introEased) * 25.0F);
            int panelH = HEADER + (expanded ? visibleContent() : 0) + 6;

            boolean headerHovered = RenderUtil.inside(mx, my, ix, iy, width, HEADER) || dragging;
            headerHover = RenderUtil.approach(headerHover, headerHovered ? 1.0F : 0.0F, frameDt, 10.0F);

            int alpha = (int) (255 * globalAlpha * introEased);
            if (alpha < 4) return;

            var theme = ThemeManager.current();

            // Панель с прозрачностью
            RenderUtil.glassPanel(ctx, ix, iy, width, panelH, 8, Math.round(alpha * 0.85f));

            // Заголовок с tint категории
            int tint = category.tint();
            int headerTop = RenderUtil.lerpColor(tint, theme.panelBg, 0.5F);
            int headerBot = RenderUtil.lerpColor(tint, theme.panelBg, 0.7F);
            RenderUtil.roundGradient(ctx, ix + 1, iy + 1, width - 2, HEADER - 2, 7,
                    RenderUtil.withAlpha(headerTop, (int) (180 * globalAlpha * introEased)),
                    RenderUtil.withAlpha(headerBot, (int) (60 * globalAlpha * introEased)));

            if (headerHover > 0.01F) {
                ctx.fill(ix + 1, iy + 1, ix + width - 1, iy + HEADER - 1,
                        RenderUtil.withAlpha(tint, (int) (40 * headerHover * globalAlpha)));
            }

            RenderUtil.text(ctx, category.label(), ix + 10, iy + 6,
                    RenderUtil.withAlpha(theme.text, alpha));

            String count = Integer.toString(visibleModules.size());
            int cw = RenderUtil.width(count);
            RenderUtil.roundRect(ctx, ix + width - cw - 14, iy + 5, cw + 8, 12, 3,
                    RenderUtil.withAlpha(0x000000, (int) (100 * globalAlpha * introEased)));
            RenderUtil.text(ctx, count, ix + width - cw - 10, iy + 7,
                    RenderUtil.withAlpha(theme.text, (int) (220 * globalAlpha * introEased)));

            if (!expanded || expandProgress < 0.05F) return;

            int contentY = iy + HEADER;
            int contentH = visibleContent();
            RenderUtil.scissor(ctx, ix + 1, contentY, width - 2, contentH);

            int moduleY = contentY - Math.round(scroll);
            int moduleIndex = 0;
            for (Module m : visibleModules) {
                float stagger = moduleIndex * 0.04F;
                float p = MathHelper.clamp((expandProgress - stagger) / (1.0F - stagger), 0, 1);
                if (moduleY >= contentY - ROW && moduleY < contentY + contentH && p > 0.01F) {
                    renderModule(ctx, m, ix + 4, moduleY, width - 8, mx, my,
                            globalAlpha * introEased * p, frameDt);
                }
                moduleY += ROW;
                if (expandedModule == m && !m.getSettings().isEmpty()) {
                    moduleY += m.getSettings().size() * SETTING_ROW + 8;
                }
                moduleIndex++;
            }

            RenderUtil.endScissor(ctx);

            int total = contentHeight();
            if (total > contentH) {
                float ratio = scroll / (total - contentH);
                int barH = Math.max(16, Math.round((float) contentH / total * contentH));
                int barY = contentY + Math.round(ratio * (contentH - barH));
                RenderUtil.roundRect(ctx, ix + width - 4, barY, 2, barH, 1,
                        RenderUtil.withAlpha(theme.accentFrom, (int) (180 * globalAlpha * introEased)));
            }
        }

        private void renderModule(DrawContext ctx, Module m, int x, int y, int w,
                                  int mx, int my, float alpha, float dt) {
            boolean hover = RenderUtil.inside(mx, my, x, y, w, ROW);
            float hoverT = RenderUtil.animate("mod.h." + m.getId(), hover ? 1f : 0f, 12f);
            float enableT = RenderUtil.animate("mod.e." + m.getId(), m.isEnabled() ? 1f : 0f, 10f);
            var theme = ThemeManager.current();
            int a = (int) (255 * alpha);

            // Hover фон с прозрачностью
            if (hoverT > 0.01f) {
                RenderUtil.roundRect(ctx, x, y + 2, w, ROW - 4, 5,
                        RenderUtil.withAlpha(theme.accentFrom, (int) (35 * hoverT * alpha)));
            }

            // Индикатор включения — цветом темы
            if (enableT > 0.01f) {
                int barColor = RenderUtil.withAlpha(theme.enabledBar, (int) (255 * enableT * alpha));
                RenderUtil.glowBar(ctx, x, y + 5, ROW - 10, barColor, enableT * alpha);
            }

            int textCol = RenderUtil.lerpColor(theme.textDim, theme.text, enableT);
            RenderUtil.text(ctx, m.getName(), x + 10, y + 8,
                    RenderUtil.withAlpha(textCol, a));

            if (!m.getSettings().isEmpty()) {
                String ind = (expandedModule == m) ? "−" : "+";
                RenderUtil.text(ctx, ind, x + w - 12, y + 8,
                        RenderUtil.withAlpha(theme.textFaint, a));
            }

            if (hover) {
                ClickGuiScreen.this.setHoveredModule(m.getId());
                ClickGuiScreen.this.setHoveredSetting(null);
            }

            if (expandedModule == m && !m.getSettings().isEmpty()) {
                expandedModuleProgress = RenderUtil.animate("mod.exp." + m.getId(), 1f, 10f);
                int sx = x + 6, sy = y + ROW + 3, sw = w - 12;
                int sh = m.getSettings().size() * SETTING_ROW + 4;

                RenderUtil.roundRect(ctx, sx, sy, sw, Math.round(sh * expandedModuleProgress), 5,
                        RenderUtil.withAlpha(0x000000, (int) (70 * expandedModuleProgress * alpha)));

                if (expandedModuleProgress > 0.1f) {
                    int setY = sy + 2;
                    int i = 0;
                    for (Setting s : m.getSettings()) {
                        float stagger = i * 0.03f;
                        float p = Math.max(0, Math.min(1, (expandedModuleProgress - stagger) / (1 - stagger)));
                        if (p > 0.01f) {
                            int sa = (int) (255 * p * alpha);
                            renderSetting(ctx, s, sx + 4, setY + (int) ((1 - p) * 6), sw - 8, mx, my, sa);
                        }
                        setY += SETTING_ROW;
                        i++;
                    }
                }
            } else {
                RenderUtil.animate("mod.exp." + m.getId(), 0f, 14f);
            }
        }

        private void renderSetting(DrawContext ctx, Setting s, int x, int y, int w,
                                   int mx, int my, int alpha) {
            boolean hover = RenderUtil.inside(mx, my, x, y, w, SETTING_ROW - 2);
            var theme = ThemeManager.current();

            if (hover) {
                ClickGuiScreen.this.setHoveredModule(null);
                ClickGuiScreen.this.setHoveredSetting(
                        expandedModule != null ? expandedModule.getId() + "::" + s.getId() : null);
            }

            if (s instanceof BooleanSetting bs) {
                String label = RenderUtil.truncate(bs.getName(), w - 32);
                RenderUtil.text(ctx, label, x + 4, y + 5, RenderUtil.withAlpha(theme.textDim, alpha));

                float t = RenderUtil.animate("bs." + s.getId(), bs.get() ? 1f : 0f, 14f);
                int pillX = x + w - 26, pillY = y + 5;
                int pillBg = RenderUtil.lerpColor(theme.border, theme.accentFrom, t);
                RenderUtil.roundRect(ctx, pillX, pillY, 22, 10, 5, RenderUtil.withAlpha(pillBg, alpha));
                int knobX = pillX + 1 + Math.round(12 * t);
                RenderUtil.roundRect(ctx, knobX, pillY + 1, 8, 8, 4,
                        RenderUtil.withAlpha(0xFFFFFF, alpha));

            } else if (s instanceof NumberSetting ns) {
                String label = RenderUtil.truncate(ns.getName(), w - 50);
                RenderUtil.text(ctx, label, x + 4, y + 2, RenderUtil.withAlpha(theme.textDim, alpha));
                String val = ns.format();
                int vw = RenderUtil.width(val);
                RenderUtil.text(ctx, val, x + w - vw - 4, y + 2, RenderUtil.withAlpha(theme.text, alpha));

                int sliderY = y + 12, sliderW = w - 8;
                RenderUtil.roundRect(ctx, x + 4, sliderY, sliderW, 3, 1, RenderUtil.withAlpha(theme.border, alpha));
                int filled = Math.round((float) ns.getFraction() * sliderW);
                if (filled > 0) {
                    ctx.fillGradient(x + 4, sliderY, x + 4 + filled, sliderY + 3,
                            RenderUtil.withAlpha(theme.accentFrom, alpha),
                            RenderUtil.withAlpha(theme.accentTo, alpha));
                }
                int handleX = x + 4 + Math.round((float) ns.getFraction() * (sliderW - 6));
                RenderUtil.roundRect(ctx, handleX, sliderY - 2, 6, 7, 3,
                        RenderUtil.withAlpha(0xFFFFFF, alpha));

            } else if (s instanceof ModeSetting ms) {
                String label = RenderUtil.truncate(ms.getName(), w - 20);
                RenderUtil.text(ctx, label, x + 4, y + 2, RenderUtil.withAlpha(theme.textDim, alpha));
                String mode = "< " + ms.get() + " >";
                int mw = RenderUtil.width(mode);
                RenderUtil.text(ctx, mode, x + (w - mw) / 2, y + 10,
                        RenderUtil.withAlpha(theme.accentFrom, alpha));
            }
        }

        boolean mouseClicked(double mx, double my, int button) {
            int ix = Math.round(x), iy = Math.round(y);
            int panelH = HEADER + (expanded ? visibleContent() : 0) + 6;

            if (RenderUtil.inside(mx, my, ix, iy, width, HEADER)) {
                if (button == 0) {
                    dragging = true;
                    dragOffsetX = (float) (mx - x);
                    dragOffsetY = (float) (my - y);
                    RenderUtil.spawnRipple((int) mx, (int) my, category.tint(), 60);
                    return true;
                } else if (button == 1) {
                    expanded = !expanded;
                    if (!expanded) expandedModule = null;
                    return true;
                }
            }

            if (expanded && mx >= ix && mx < ix + width && my >= iy + HEADER && my < iy + panelH) {
                int moduleY = iy + HEADER - Math.round(scroll);
                for (Module m : visibleModules) {
                    if (my >= moduleY && my < moduleY + ROW) {
                        if (button == 0) {
                            m.setEnabled(!m.isEnabled());
                            RenderUtil.spawnRipple((int) mx, (int) my,
                                    m.isEnabled() ? ThemeManager.current().accentFrom : ThemeManager.current().textDim, 30);
                            return true;
                        } else if (button == 1 && !m.getSettings().isEmpty()) {
                            expandedModule = (expandedModule == m) ? null : m;
                            expandedModuleProgress = 0;
                            return true;
                        }
                    }
                    moduleY += ROW;
                    if (expandedModule == m && !m.getSettings().isEmpty()) {
                        moduleY += m.getSettings().size() * SETTING_ROW + 8;
                    }
                }

                if (expandedModule != null) {
                    int moduleY2 = iy + HEADER - Math.round(scroll);
                    for (Module m : visibleModules) {
                        moduleY2 += ROW;
                        if (m == expandedModule) {
                            int sy = moduleY2 + 5;
                            for (Setting s : expandedModule.getSettings()) {
                                if (my >= sy && my < sy + SETTING_ROW) {
                                    handleSettingClick(s, ix + 12, sy, width - 24, mx, my, button);
                                    return true;
                                }
                                sy += SETTING_ROW;
                            }
                            break;
                        }
                    }
                }
            }
            return false;
        }

        private void handleSettingClick(Setting s, int x, int y, int w,
                                        double mx, double my, int button) {
            if (s instanceof BooleanSetting bs) {
                if (mx >= x + w - 26) {
                    bs.toggle();
                    RenderUtil.spawnRipple((int) mx, (int) my, ThemeManager.current().accentFrom, 20);
                }
            } else if (s instanceof NumberSetting ns) {
                if (my >= y + 11 && my < y + 16) {
                    float frac = (float) ((mx - (x + 4)) / (w - 8.0f));
                    frac = MathHelper.clamp(frac, 0.0F, 1.0F);
                    ns.setFraction(frac);
                }
            } else if (s instanceof ModeSetting ms) {
                ms.cycle(button == 0 ? 1 : -1);
                RenderUtil.spawnRipple((int) mx, (int) my, ThemeManager.current().accentFrom, 20);
            }
        }

        void mouseReleased() { dragging = false; }

        boolean mouseDragged(double mx, double my) {
            if (dragging) {
                targetX = (float) (mx - dragOffsetX);
                targetY = (float) (my - dragOffsetY);
                return true;
            }
            return false;
        }

        boolean mouseScrolled(double mx, double my, double amount) {
            int ix = Math.round(x), iy = Math.round(y);
            int panelH = HEADER + (expanded ? visibleContent() : 0) + 6;
            if (!RenderUtil.inside(mx, my, ix, iy, width, panelH)) return false;
            int total = contentHeight();
            int visible = visibleContent();
            if (total <= visible) return false;
            float max = total - visible;
            targetScroll = MathHelper.clamp(targetScroll - (float) amount * 20f, 0.0F, max);
            return true;
        }

        void applyFilter(String query) {
            visibleModules.clear();
            if (query == null || query.isEmpty()) {
                visibleModules.addAll(allModules);
            } else {
                for (Module m : allModules) {
                    if (m.getName().toLowerCase().contains(query) || m.getId().toLowerCase().contains(query)) {
                        visibleModules.add(m);
                    }
                }
            }
        }
    }
}