package com.necrozd.client.gui;

import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draggable category panel: glass body, gradient header with vector icon, clipped scroll. */
public final class Panel {

    public static final int WIDTH = 112;
    public static final int HEADER = 18;
    private static final int MAX_CONTENT = 178;
    private static final int ROW_GAP = 2;

    private final ModuleCategory category;
    private final Map<Module, ModuleButton> cache = new HashMap<>();
    private final List<ModuleButton> visible = new ArrayList<>();
    private List<Module> source = List.of();

    public float x;
    public float y;
    public float introShift;

    private float targetX;
    private float targetY;
    private float scroll;
    private float targetScroll;
    private float open = 1.0F;
    private boolean collapsed;

    private boolean dragging;
    private double grabX;
    private double grabY;
    private double pressX;
    private double pressY;
    private boolean moved;

    private int contentHeight;
    private int visibleHeight;
    private float hover;

    public Panel(ModuleCategory category, float x, float y) {
        this.category = category;
        this.x = x;
        this.y = y;
        this.targetX = x;
        this.targetY = y;
    }

    public ModuleCategory category() {
        return category;
    }

    public String storageKey() {
        return "panel_" + category.name().toLowerCase(java.util.Locale.ROOT);
    }

    public boolean isEmpty() {
        return visible.isEmpty();
    }

    public void setModules(List<Module> modules) {
        if (source.equals(modules)) {
            return;
        }
        source = List.copyOf(modules);
        visible.clear();
        for (Module module : source) {
            visible.add(cache.computeIfAbsent(module, ModuleButton::new));
        }
        targetScroll = 0.0F;
    }

    public void snapTo(float x, float y) {
        targetX = x;
        targetY = y;
        this.x = x;
        this.y = y;
    }

    public int totalHeight() {
        return HEADER + visibleHeight;
    }

    private void measure() {
        int total = 0;
        for (ModuleButton button : visible) {
            total += button.height() + ROW_GAP;
        }
        contentHeight = Math.max(0, total - ROW_GAP);
        visibleHeight = Math.round(Math.min(contentHeight, MAX_CONTENT) * open);
        float maxScroll = Math.max(0, contentHeight - MAX_CONTENT);
        targetScroll = Math.max(0.0F, Math.min(maxScroll, targetScroll));
    }

    public void render(DrawContext context, double mouseX, double mouseY, float delta,
                       int screenWidth, int screenHeight) {
        x = RenderUtil.approach(x, targetX, delta, 22.0F);
        y = RenderUtil.approach(y, targetY, delta, 22.0F);
        scroll = RenderUtil.approach(scroll, targetScroll, delta, 20.0F);
        open = RenderUtil.approach(open, collapsed ? 0.0F : 1.0F, delta, 16.0F);
        measure();

        int px = Math.round(x);
        int py = Math.round(y + introShift);
        int height = Math.max(HEADER, totalHeight());

        boolean headerHover = RenderUtil.inside(mouseX, mouseY, px, py, WIDTH, HEADER);
        hover = RenderUtil.approach(hover, headerHover || dragging ? 1.0F : 0.0F, delta, 14.0F);

        RenderUtil.roundRect(context, px, py, WIDTH, height, 6, RenderUtil.PANEL_BG);
        RenderUtil.roundBorder(context, px, py, WIDTH, height, 6,
                RenderUtil.lerpColor(RenderUtil.BORDER, RenderUtil.accent(0.5F), hover * 0.7F));

        int headerTop = RenderUtil.lerpColor(RenderUtil.PANEL_HEADER, category.tint(), 0.22F);
        RenderUtil.roundGradient(context, px + 1, py + 1, WIDTH - 2, HEADER - 2, 5,
                RenderUtil.withAlpha(headerTop, 235), RenderUtil.withAlpha(headerTop, 60));
        context.fill(px + 2, py + HEADER - 1, px + WIDTH - 2, py + HEADER,
                RenderUtil.withAlpha(RenderUtil.accent(0.5F), 70));

        drawIcon(context, category, px + 7, py + 5, RenderUtil.lerpColor(category.tint(), 0xFFFFFFFF, 0.25F));
        RenderUtil.text(context, RenderUtil.truncate(category.label(), WIDTH - 46), px + 18, py + 5,
                RenderUtil.TEXT, false);

        String count = Integer.toString(visible.size());
        RenderUtil.text(context, count, px + WIDTH - 8 - RenderUtil.width(count), py + 5,
                RenderUtil.TEXT_DIM, false);
        int chevronX = px + WIDTH - 18;
        int chevronY = py + 8;
        if (collapsed) {
            context.fill(chevronX, chevronY, chevronX + 1, chevronY + 1, RenderUtil.TEXT_DIM);
            context.fill(chevronX + 1, chevronY + 1, chevronX + 2, chevronY + 2, RenderUtil.TEXT_DIM);
            context.fill(chevronX + 2, chevronY, chevronX + 3, chevronY + 1, RenderUtil.TEXT_DIM);
        } else {
            context.fill(chevronX, chevronY, chevronX + 1, chevronY + 1, RenderUtil.TEXT_DIM);
            context.fill(chevronX + 2, chevronY, chevronX + 3, chevronY + 1, RenderUtil.TEXT_DIM);
            context.fill(chevronX + 1, chevronY + 1, chevronX + 2, chevronY + 2, RenderUtil.TEXT_DIM);
        }

        if (visibleHeight <= 0) {
            return;
        }
        int contentY = py + HEADER;
        RenderUtil.scissor(context, px, contentY, WIDTH, visibleHeight);
        int rowY = contentY - Math.round(scroll);
        for (ModuleButton button : visible) {
            button.render(context, px + 4, rowY, WIDTH - 8, mouseX, mouseY, delta);
            rowY += button.height() + ROW_GAP;
        }
        RenderUtil.endScissor(context);

        if (contentHeight > MAX_CONTENT) {
            int trackHeight = visibleHeight - 4;
            int thumbHeight = Math.max(10, Math.round(MAX_CONTENT / (float) contentHeight * trackHeight));
            int travel = Math.max(1, trackHeight - thumbHeight);
            int offset = Math.round(scroll / Math.max(1.0F, contentHeight - MAX_CONTENT) * travel);
            RenderUtil.roundRect(context, px + WIDTH - 4, contentY + 2, 2, trackHeight, 1,
                    RenderUtil.withAlpha(RenderUtil.BORDER, 180));
            RenderUtil.roundRect(context, px + WIDTH - 4, contentY + 2 + offset, 2, thumbHeight, 1,
                    RenderUtil.accent(0.6F));
        }
    }

    private static void drawIcon(DrawContext context, ModuleCategory category, int x, int y, int color) {
        switch (category) {
            case COMBAT -> {
                for (int i = 0; i < 7; i++) {
                    context.fill(x + i, y + i, x + i + 1, y + i + 1, color);
                    context.fill(x + 6 - i, y + i, x + 7 - i, y + i + 1, color);
                }
            }
            case MOVEMENT -> {
                context.fill(x + 1, y + 3, x + 5, y + 4, color);
                context.fill(x + 4, y + 1, x + 5, y + 3, color);
                context.fill(x + 4, y + 4, x + 5, y + 6, color);
                context.fill(x + 5, y + 2, x + 6, y + 5, color);
                context.fill(x + 6, y + 3, x + 7, y + 4, color);
            }
            case RENDER -> {
                context.fill(x + 1, y + 3, x + 7, y + 4, color);
                context.fill(x + 2, y + 2, x + 6, y + 3, color);
                context.fill(x + 2, y + 4, x + 6, y + 5, color);
                context.fill(x + 3, y + 3, x + 5, y + 4, 0xFF0B0B10);
            }
            case PLAYER -> {
                context.fill(x + 3, y + 1, x + 5, y + 3, color);
                context.fill(x + 1, y + 4, x + 7, y + 6, color);
            }
            case HUD -> {
                context.fill(x + 1, y + 1, x + 3, y + 3, color);
                context.fill(x + 5, y + 1, x + 7, y + 3, color);
                context.fill(x + 1, y + 5, x + 3, y + 7, color);
                context.fill(x + 5, y + 5, x + 7, y + 7, color);
            }
            default -> {
                context.fill(x + 3, y + 3, x + 5, y + 5, color);
                context.fill(x + 3, y + 1, x + 5, y + 2, color);
                context.fill(x + 3, y + 6, x + 5, y + 7, color);
                context.fill(x + 1, y + 3, x + 2, y + 5, color);
                context.fill(x + 6, y + 3, x + 7, y + 5, color);
            }
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button,
                                int screenWidth, int screenHeight) {
        int px = Math.round(x);
        int py = Math.round(y + introShift);
        if (!RenderUtil.inside(mouseX, mouseY, px, py, WIDTH, Math.max(HEADER, totalHeight()))) {
            return false;
        }
        if (RenderUtil.inside(mouseX, mouseY, px, py, WIDTH, HEADER)) {
            if (button == 0) {
                dragging = true;
                moved = false;
                grabX = mouseX - targetX;
                grabY = mouseY - targetY;
                pressX = mouseX;
                pressY = mouseY;
            } else if (button == 1) {
                collapsed = !collapsed;
            }
            return true;
        }
        int contentY = py + HEADER;
        if (visibleHeight > 0 && RenderUtil.inside(mouseX, mouseY, px, contentY, WIDTH, visibleHeight)) {
            for (ModuleButton moduleButton : visible) {
                if (moduleButton.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
            }
        }
        return true;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int screenWidth, int screenHeight) {
        if (dragging) {
            if (Math.abs(mouseX - pressX) > 2.0D || Math.abs(mouseY - pressY) > 2.0D) {
                moved = true;
            }
            targetX = Math.max(2, Math.min(screenWidth - WIDTH - 2, (float) (mouseX - grabX)));
            targetY = Math.max(2, Math.min(screenHeight - HEADER - 2, (float) (mouseY - grabY)));
            return true;
        }
        for (ModuleButton button : visible) {
            if (button.mouseDragged(mouseX, mouseY)) {
                return true;
            }
        }
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY) {
        boolean handled = false;
        if (dragging) {
            dragging = false;
            if (!moved) {
                collapsed = !collapsed;
            }
            handled = true;
        }
        for (ModuleButton button : visible) {
            handled |= button.mouseReleased();
        }
        return handled;
    }

    public boolean isDragging() {
        return dragging;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        int px = Math.round(x);
        int py = Math.round(y + introShift);
        if (!RenderUtil.inside(mouseX, mouseY, px, py, WIDTH, Math.max(HEADER, totalHeight()))) {
            return false;
        }
        float maxScroll = Math.max(0, contentHeight - MAX_CONTENT);
        if (maxScroll <= 0.0F) {
            return false;
        }
        targetScroll = Math.max(0.0F, Math.min(maxScroll, targetScroll - (float) amount * 18.0F));
        return true;
    }

    public void collapseAllSettings() {
        for (ModuleButton button : visible) {
            button.collapse();
        }
    }
}
