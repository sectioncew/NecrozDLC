package com.necrozd.client.modules.hud;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ClientPreferences;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import com.necrozd.client.gui.Palette;
import com.necrozd.client.gui.RenderUtil;
import com.necrozd.client.util.HudDraw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Animated ArrayList HUD — displays enabled modules with smooth slide-in/slide-out
 * animations, gradient color coding by position, and premium glass background.
 */
public final class ArrayListModule extends Module {

    private final ModeSetting sortMode = add(new ModeSetting(
            "sort", "Sort by", "Сортировка",
            "How to sort modules in the list.",
            "Как сортировать модули в списке.",
            0, "Length", "Alphabet", "Category"));

    private final ModeSetting position = add(new ModeSetting(
            "position", "Position", "Позиция",
            "Where to anchor the list.",
            "Где разместить список.",
            0, "TopRight", "TopLeft", "BottomRight", "BottomLeft"));

    private final NumberSetting textSize = add(NumberSetting.ofInt(
            "text_size", "Text size", "Размер текста",
            "Height of each entry in pixels.",
            "Высота каждой записи в пикселях.",
            12, 8, 20, ""));

    private final BooleanSetting showBackground = add(new BooleanSetting(
            "background", "Background", "Фон",
            "Draw glass panel behind the list.",
            "Рисовать glass-панель позади списка.", false));

    private final BooleanSetting gradient = add(new BooleanSetting(
            "gradient", "Rainbow gradient", "Радужный градиент",
            "Color each entry with gradient based on position.",
            "Красить каждую запись градиентом по позиции.", true));

    private final BooleanSetting showBorders = add(new BooleanSetting(
            "borders", "Side borders", "Боковые линии",
            "Draw animated gradient borders on each entry.",
            "Рисовать анимированные градиентные линии сбоку.", true));

    // Animation state for each module
    private final Map<String, Float> slideProgress = new HashMap<>();
    private final Map<String, Long> lastEnabled = new HashMap<>();

    public ArrayListModule() {
        super("array_list", "ArrayList", "Список модулей",
                "Animated list of enabled modules with smooth transitions.",
                "Анимированный список включённых модулей с плавными переходами.",
                ModuleCategory.HUD, false);
    }

    @Override
    public void onRender(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;

        List<Module> enabled = new ArrayList<>();
        for (Module m : NecrozDLCClient.MODULES.all()) {
            if (m.isEnabled() && m != this) {
                enabled.add(m);
            }
        }

        // Update slide animations
        long now = System.currentTimeMillis();
        for (Module m : enabled) {
            if (!lastEnabled.containsKey(m.getId())) {
                lastEnabled.put(m.getId(), now);
            }
            slideProgress.put(m.getId(),
                    RenderUtil.animate("al.slide." + m.getId(), 1.0F, 10.0F));
        }
        // Clean up disabled modules with slide-out animation
        List<String> toRemove = new ArrayList<>();
        for (String id : slideProgress.keySet()) {
            boolean found = false;
            for (Module m : enabled) {
                if (m.getId().equals(id)) { found = true; break; }
            }
            if (!found) {
                float v = RenderUtil.animate("al.slide." + id, 0.0F, 14.0F);
                slideProgress.put(id, v);
                if (v <= 0.01F) toRemove.add(id);
            }
        }
        for (String id : toRemove) {
            slideProgress.remove(id);
            lastEnabled.remove(id);
        }

        // Sort
        switch (sortMode.get()) {
            case "Length" -> enabled.sort(Comparator.comparingInt(
                    m -> -RenderUtil.width(m.getName())));
            case "Alphabet" -> enabled.sort(Comparator.comparing(Module::getName));
            case "Category" -> enabled.sort(Comparator.comparing(m ->
                    m.getCategory().name() + m.getName()));
        }

        // Add fading-out modules that aren't enabled but still animating
        List<Module> allToRender = new ArrayList<>(enabled);
        for (Module m : NecrozDLCClient.MODULES.all()) {
            if (!m.isEnabled() && slideProgress.containsKey(m.getId())
                    && slideProgress.get(m.getId()) > 0.01F) {
                allToRender.add(m);
            }
        }

        if (allToRender.isEmpty()) return;

        int entryHeight = textSize.getInt();
        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();

        // Compute dimensions
        int maxWidth = 0;
        for (Module m : allToRender) {
            int w = RenderUtil.width(m.getName()) + 12;
            if (w > maxWidth) maxWidth = w;
        }
        int totalHeight = allToRender.size() * entryHeight;

        // Anchor position
        int anchorX, anchorY;
        String pos = position.get();
        switch (pos) {
            case "TopLeft" -> { anchorX = 8; anchorY = 40; }
            case "BottomRight" -> { anchorX = screenWidth - maxWidth - 8;
                anchorY = screenHeight - totalHeight - 8; }
            case "BottomLeft" -> { anchorX = 8;
                anchorY = screenHeight - totalHeight - 8; }
            default -> { anchorX = screenWidth - maxWidth - 8; anchorY = 40; }
        }

        // Render
        boolean isRight = pos.equals("TopRight") || pos.equals("BottomRight");

        for (int i = 0; i < allToRender.size(); i++) {
            Module m = allToRender.get(i);
            Float slide = slideProgress.get(m.getId());
            if (slide == null || slide < 0.01F) continue;

            float eased = RenderUtil.easeOutCubic(slide);
            int textWidth = RenderUtil.width(m.getName());
            int entryWidth = textWidth + 12;

            int offsetX = Math.round((1.0F - eased) * (isRight ? entryWidth : -entryWidth));
            int x = anchorX + offsetX;
            int y = anchorY + i * entryHeight;

            int alpha = Math.round(eased * 255.0F);

            // Background panel
            if (showBackground.get()) {
                RenderUtil.glass(context, x - 2, y - 1, entryWidth + 4, entryHeight, 3);
            }

            // Text color (gradient or plain)
            int color;
            if (gradient.get()) {
                float t = allToRender.size() <= 1 ? 0.5F : i / (float) (allToRender.size() - 1);
                color = RenderUtil.accent(t);
            } else {
                color = Palette.ACCENT_FROM;
            }
            int finalColor = RenderUtil.withAlpha(color, alpha);

            // Border accent
            if (showBorders.get()) {
                int borderX = isRight ? x + entryWidth - 2 : x;
                context.fillGradient(borderX, y, borderX + 2, y + entryHeight,
                        RenderUtil.withAlpha(color, alpha),
                        RenderUtil.withAlpha(RenderUtil.accent(
                                allToRender.size() <= 1 ? 0.5F
                                        : (i + 1) / (float) allToRender.size()), alpha));
            }

            // Module name
            int textX = isRight ? x + entryWidth - textWidth - 6 : x + 6;
            RenderUtil.text(context, m.getName(), textX, y + (entryHeight - 8) / 2,
                    finalColor, false);
        }
    }
}