package com.necrozd.client.gui;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.ClientPreferences;
import com.necrozd.client.core.Lang;
import com.necrozd.client.util.HudDraw;
import com.necrozd.client.util.Notifications;
import com.necrozd.client.modules.hud.HudModule;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

/** Live HUD editor over the unified HUD module: drag, resize, snap, reset. */
public final class HudEditorScreen extends NecrozBaseScreen {

    private static final int PANEL_WIDTH = 116;
    private static final int ROW_HEIGHT = 13;
    private static final int SNAP = 4;

    private String draggingId;
    private double dragStartMouseX;
    private double dragStartMouseY;
    private int dragStartBaseX;
    private int dragStartBaseY;

    private String hoverId;
    private int panelX;
    private int panelY;
    private int panelHeight;
    private int gridButtonX;
    private int resetButtonX;
    private int doneButtonX;
    private int barY;

    public HudEditorScreen() {
        super("NECROZDLC HUD Studio");
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x8C05050A);

        ClientPreferences preferences = ClientPreferences.get();
        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();

        if (preferences.isSnapGrid()) {
            int gridColor = Palette.alpha(Palette.accent(0.5F), 22);
            for (int x = 0; x < screenWidth; x += 16) {
                context.fill(x, 0, x + 1, screenHeight, gridColor);
            }
            for (int y = 0; y < screenHeight; y += 16) {
                context.fill(0, y, screenWidth, y + 1, gridColor);
            }
        }

        if (client != null) {
            NecrozDLCClient.MODULES.renderAll(context, client.getRenderTickCounter());
        }

        HudModule hud = HudModule.get();
        hoverId = null;
        if (hud != null) {
            for (String id : hud.widgetIds()) {
                if (!hud.widgetEnabled(id)) {
                    continue;
                }
                HudModule.Box box = hud.box(id);
                if (box == null) {
                    continue;
                }
                boolean hovered = RenderUtil.inside(mouseX, mouseY, box.x, box.y, box.width, box.height);
                boolean active = hovered || id.equals(draggingId);
                if (hovered && hoverId == null) {
                    hoverId = id;
                }
                drawFrame(context, id, box, active);
            }
        }

        float factor = scale();
        context.getMatrices().push();
        context.getMatrices().scale(factor, factor, 1.0F);
        renderScaled(context, mouseX / factor, mouseY / factor, delta);
        context.getMatrices().pop();

        Notifications.render(context, width, height);
    }

    private void drawFrame(DrawContext context, String id, HudModule.Box box, boolean active) {
        int color = active ? Palette.SILVER : Palette.alpha(Palette.accent(0.6F), 120);
        HudDraw.outline(context, box.x - 1, box.y - 1, box.width + 2, box.height + 2, color);
        if (!active) {
            return;
        }
        ClientPreferences preferences = ClientPreferences.get();
        float scale = (float) preferences.widget(id, 0.01D, 0.01D).scale;
        String label = HudModule.widgetName(id) + "  " + Math.round(scale * 100.0F) + "%";
        int labelWidth = HudDraw.textWidth(label) + 8;
        int labelY = box.y - 12;
        if (labelY < 1) {
            labelY = box.y + box.height + 2;
        }
        int labelX = Math.max(1, Math.min(box.x, context.getScaledWindowWidth() - labelWidth - 1));
        RenderUtil.roundRect(context, labelX, labelY, labelWidth, 11, 3, Palette.PLATE);
        HudDraw.text(context, label, labelX + 4, labelY + 2, Palette.SILVER, false);
    }

    @Override
    protected void renderScaled(DrawContext context, double mouseX, double mouseY, float delta) {
        int viewWidth = viewWidth();
        int viewHeight = viewHeight();
        HudModule hud = HudModule.get();

        barY = 4;
        RenderUtil.roundRect(context, 6, barY, viewWidth - 12, 18, 6, Palette.PLATE);
        RenderUtil.roundBorder(context, 6, barY, viewWidth - 12, 18, 6, Palette.BORDER_HI);
        Mark.draw(context, 10, barY + 3, 12, Palette.SILVER, Palette.accent(0.7F), 255);
        HudDraw.text(context, "HUD STUDIO", 28, barY + 5, Palette.SILVER, false);

        doneButtonX = viewWidth - 46;
        resetButtonX = doneButtonX - 44;
        gridButtonX = resetButtonX - 44;
        smallButton(context, gridButtonX, barY + 3, 40, 12,
                Lang.get("Grid G", "Сетка G"), mouseX, mouseY, ClientPreferences.get().isSnapGrid());
        smallButton(context, resetButtonX, barY + 3, 40, 12,
                Lang.get("Reset R", "Сброс R"), mouseX, mouseY, false);
        smallButton(context, doneButtonX, barY + 3, 40, 12,
                Lang.get("Done", "Готово"), mouseX, mouseY, true);

        panelX = 6;
        panelY = barY + 24;
        int rows = (hud == null ? 0 : hud.widgetIds().size()) + 1;
        panelHeight = 16 + rows * ROW_HEIGHT;
        RenderUtil.roundRect(context, panelX, panelY, PANEL_WIDTH, panelHeight, 6, Palette.PLATE);
        RenderUtil.roundBorder(context, panelX, panelY, PANEL_WIDTH, panelHeight, 6, Palette.BORDER);
        HudDraw.text(context, Lang.get("WIDGETS", "ВИДЖЕТЫ"), panelX + 7, panelY + 4, Palette.SILVER, false);

        int rowY = panelY + 15;
        if (hud != null) {
            boolean masterHover = RenderUtil.inside(mouseX, mouseY, panelX + 3, rowY, PANEL_WIDTH - 6, ROW_HEIGHT - 1);
            if (masterHover) {
                context.fill(panelX + 3, rowY, panelX + PANEL_WIDTH - 3, rowY + ROW_HEIGHT - 1,
                        Palette.alpha(Palette.accent(0.5F), 30));
            }
            HudDraw.text(context, Lang.get("HUD module", "Модуль HUD"), panelX + 7, rowY + 2,
                    hud.isEnabled() ? Palette.TEXT : Palette.TEXT_DIM, false);
            RenderUtil.roundRect(context, panelX + PANEL_WIDTH - 24, rowY + 2, 18, 9, 4,
                    hud.isEnabled() ? Palette.accent(0.5F) : Palette.GRAPHITE);
            rowY += ROW_HEIGHT;

            for (String id : hud.widgetIds()) {
                boolean hovered = RenderUtil.inside(mouseX, mouseY, panelX + 3, rowY, PANEL_WIDTH - 6, ROW_HEIGHT - 1);
                if (hovered) {
                    context.fill(panelX + 3, rowY, panelX + PANEL_WIDTH - 3, rowY + ROW_HEIGHT - 1,
                            Palette.alpha(Palette.accent(0.5F), 30));
                }
                boolean enabled = hud.widgetEnabled(id);
                HudDraw.text(context, RenderUtil.truncate(HudModule.widgetName(id), PANEL_WIDTH - 34),
                        panelX + 7, rowY + 2, enabled ? Palette.TEXT : Palette.TEXT_DIM, false);
                RenderUtil.roundRect(context, panelX + PANEL_WIDTH - 24, rowY + 2, 18, 9, 4,
                        enabled ? Palette.accent(0.5F) : Palette.GRAPHITE);
                rowY += ROW_HEIGHT;
            }
        }

        String hint = Lang.get(
                "Drag move   Wheel size   RMB reset size   G grid   R reset   ESC exit",
                "Тащить — двигать   Колесо — размер   ПКМ — сброс   G сетка   R сброс   ESC выход");
        HudDraw.text(context, RenderUtil.truncate(hint, viewWidth - 16), 8, viewHeight - 11,
                Palette.TEXT_FAINT, false);
    }

    private void smallButton(DrawContext context, int x, int y, int w, int h, String label,
                             double mouseX, double mouseY, boolean active) {
        boolean hovered = RenderUtil.inside(mouseX, mouseY, x, y, w, h);
        RenderUtil.roundRect(context, x, y, w, h, 4,
                hovered ? Palette.alpha(Palette.accent(0.5F), 90) : Palette.alpha(Palette.GRAPHITE, 160));
        RenderUtil.roundBorder(context, x, y, w, h, 4,
                hovered ? Palette.accent(0.6F) : Palette.BORDER);
        HudDraw.text(context, label, x + (w - HudDraw.textWidth(label)) / 2, y + 2,
                active || hovered ? Palette.TEXT : Palette.TEXT_DIM, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mx(mouseX);
        double y = my(mouseY);

        if (RenderUtil.inside(x, y, gridButtonX, barY + 3, 40, 12)) {
            ClientPreferences.get().setSnapGrid(!ClientPreferences.get().isSnapGrid());
            return true;
        }
        if (RenderUtil.inside(x, y, resetButtonX, barY + 3, 40, 12)) {
            resetLayout();
            return true;
        }
        if (RenderUtil.inside(x, y, doneButtonX, barY + 3, 40, 12)) {
            closeScreen();
            return true;
        }

        HudModule hud = HudModule.get();
        if (hud != null) {
            int rowY = panelY + 15;
            if (RenderUtil.inside(x, y, panelX + 3, rowY, PANEL_WIDTH - 6, ROW_HEIGHT - 1)) {
                hud.toggle();
                return true;
            }
            rowY += ROW_HEIGHT;
            for (String id : hud.widgetIds()) {
                if (RenderUtil.inside(x, y, panelX + 3, rowY, PANEL_WIDTH - 6, ROW_HEIGHT - 1)) {
                    hud.setWidgetEnabled(id, !hud.widgetEnabled(id));
                    return true;
                }
                rowY += ROW_HEIGHT;
            }
            if (RenderUtil.inside(x, y, panelX, panelY, PANEL_WIDTH, panelHeight)) {
                return true;
            }

            for (String id : hud.widgetIds()) {
                if (!hud.widgetEnabled(id)) {
                    continue;
                }
                HudModule.Box box = hud.box(id);
                if (box == null || !RenderUtil.inside(mouseX, mouseY, box.x, box.y, box.width, box.height)) {
                    continue;
                }
                if (button == 1) {
                    ClientPreferences.get().setScale(id, 1.0D);
                    ClientPreferences.get().flush(true);
                    Notifications.info(Lang.get("Size reset: ", "Размер сброшен: ") + HudModule.widgetName(id));
                    return true;
                }
                draggingId = id;
                dragStartMouseX = mouseX;
                dragStartMouseY = mouseY;
                dragStartBaseX = box.baseX;
                dragStartBaseY = box.baseY;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingId == null || client == null) {
            return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
        }
        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();
        if (screenWidth <= 0 || screenHeight <= 0) {
            return true;
        }
        double baseX = dragStartBaseX + (mouseX - dragStartMouseX);
        double baseY = dragStartBaseY + (mouseY - dragStartMouseY);
        if (ClientPreferences.get().isSnapGrid()) {
            baseX = Math.round(baseX / SNAP) * (double) SNAP;
            baseY = Math.round(baseY / SNAP) * (double) SNAP;
        }
        ClientPreferences.get().setPosition(draggingId, baseX / screenWidth, baseY / screenHeight);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingId != null) {
            draggingId = null;
            ClientPreferences.get().flush(true);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        return resizeAt(amount);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        return resizeAt(verticalAmount);
    }

    private boolean resizeAt(double amount) {
        if (amount == 0.0D || hoverId == null) {
            return false;
        }
        ClientPreferences preferences = ClientPreferences.get();
        ClientPreferences.Widget widget = preferences.widget(hoverId, 0.01D, 0.01D);
        double step = hasShiftDown() ? 0.01D : 0.05D;
        preferences.setScale(hoverId, widget.scale + (amount > 0 ? step : -step));
        preferences.flush(true);
        return true;
    }

    private void resetLayout() {
        ClientPreferences.get().resetLayouts();
        ClientPreferences.get().flush(true);
        Notifications.warn(Lang.get("HUD layout reset", "Раскладка HUD сброшена"));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_G) {
            ClientPreferences.get().setSnapGrid(!ClientPreferences.get().isSnapGrid());
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_R) {
            resetLayout();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_ALT) {
            closeScreen();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void closeScreen() {
        draggingId = null;
        super.closeScreen();
    }
}