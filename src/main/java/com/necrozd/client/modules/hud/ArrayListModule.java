package com.necrozd.client.modules.hud;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ClientPreferences;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.gui.RenderUtil;
import com.necrozd.client.gui.theme.ThemeManager;
import com.necrozd.client.util.HudDraw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ArrayListModule extends Module {

    private final ModeSetting position = add(new ModeSetting(
            "position", "Position", "Позиция",
            "Where to place the list", "Где размещать список",
            0, "TopRight", "TopLeft", "BottomRight", "BottomLeft"));

    private final BooleanSetting background = add(new BooleanSetting(
            "background", "Background", "Фон",
            "Draw glass background", "Рисовать стеклянный фон", false));

    private final BooleanSetting border = add(new BooleanSetting(
            "border", "Accent Border", "Акцентная граница",
            "Show accent color on side", "Показывать акцент сбоку", true));

    private final Map<String, Float> slideIn = new HashMap<>();

    public ArrayListModule() {
        super("array_list", "ArrayList", "Список модулей",
                "Animated module list", "Анимированный список модулей",
                ModuleCategory.HUD, true);
    }

    @Override
    public void onRender(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        var theme = ThemeManager.current();

        List<Module> enabled = new ArrayList<>();
        for (Module m : NecrozDLCClient.MODULES.all()) {
            if (m.isEnabled() && m != this && !m.isHud()) {
                enabled.add(m);
            }
        }
        enabled.sort(Comparator.comparingInt(m -> -RenderUtil.width(m.getName())));

        // Update slide animations
        List<String> activeIds = new ArrayList<>();
        for (Module m : enabled) {
            activeIds.add(m.getId());
            Float cur = slideIn.getOrDefault(m.getId(), 0f);
            slideIn.put(m.getId(), RenderUtil.approach(cur, 1f, RenderUtil.getDeltaSeconds(), 10f));
        }
        slideIn.entrySet().removeIf(e -> {
            if (activeIds.contains(e.getKey())) return false;
            float cur = e.getValue();
            float next = RenderUtil.approach(cur, 0f, RenderUtil.getDeltaSeconds(), 14f);
            if (next <= 0.01f) return true;
            e.setValue(next);
            return false;
        });

        int screenW = ctx.getScaledWindowWidth();
        int screenH = ctx.getScaledWindowHeight();
        ClientPreferences prefs = ClientPreferences.get();

        int lineHeight = 12;
        int totalH = enabled.size() * lineHeight + 4;
        int maxW = 100;
        for (Module m : enabled) {
            int w = RenderUtil.width(m.getName()) + 12;
            if (w > maxW) maxW = w;
        }

        String pos = position.get();
        int anchorX, anchorY;
        switch (pos) {
            case "TopLeft" -> { anchorX = 6; anchorY = 50; }
            case "BottomRight" -> { anchorX = screenW - maxW - 6; anchorY = screenH - totalH - 6; }
            case "BottomLeft" -> { anchorX = 6; anchorY = screenH - totalH - 6; }
            default -> { anchorX = screenW - maxW - 6; anchorY = 50; }
        }

        boolean rightAligned = pos.equals("TopRight") || pos.equals("BottomRight");

        if (background.get() && !enabled.isEmpty()) {
            RenderUtil.glassPanel(ctx, anchorX - 2, anchorY - 2, maxW + 4, totalH + 4, 4, 200);
        }

        int i = 0;
        int colorIndex = 0;
        for (Module m : enabled) {
            float slide = slideIn.getOrDefault(m.getId(), 0f);
            if (slide < 0.01f) { i++; colorIndex++; continue; }

            float eased = RenderUtil.easeOutCubic(slide);
            int textW = RenderUtil.width(m.getName());
            int entryW = textW + 12;
            int offsetY = (int) ((1 - eased) * (rightAligned ? entryW : -entryW));

            int ex = rightAligned ? anchorX + maxW - entryW : anchorX;
            int ey = anchorY + i * lineHeight;
            ex += offsetY;

            int alpha = (int) (eased * 255);

            // Gradient color based on theme
            float t = enabled.size() <= 1 ? 0.5f : (colorIndex / (float) (enabled.size() - 1));
            int color = theme.accent(t);

            if (border.get()) {
                int barX = rightAligned ? ex + entryW - 2 : ex;
                ctx.fill(barX, ey + 1, barX + 2, ey + lineHeight - 1,
                        RenderUtil.withAlpha(color, alpha));
            }

            int textX = rightAligned ? ex + entryW - textW - 4 : ex + 6;
            RenderUtil.text(ctx, m.getName(), textX, ey + 2,
                    RenderUtil.withAlpha(color, alpha), false);

            i++;
            colorIndex++;
        }
    }
}