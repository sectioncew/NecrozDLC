package com.necrozd.client.core;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.util.HudDraw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ModuleManager {

    /** Published screen-space box of a HUD widget, refreshed every rendered frame. */
    public static final class HudBox {
        public boolean valid;
        public int baseX;
        public int baseY;
        public int baseWidth;
        public int baseHeight;
        public int x;
        public int y;
        public int width;
        public int height;
        public float scale = 1.0F;
    }

    private final Map<String, Module> modules = new LinkedHashMap<>();
    private final Set<String> displayNames = new HashSet<>();
    private final Map<String, HudBox> hudBoxes = new HashMap<>();

    private volatile List<Module> allView = List.of();
    private volatile List<Module> tickView = List.of();
    private volatile List<Module> renderView = List.of();

    private volatile long revision;
    private long snapshotRevision = -1L;

    private volatile Runnable persistenceHook = () -> {
    };

    public void setPersistenceHook(Runnable hook) {
        this.persistenceHook = hook == null ? () -> {
        } : hook;
    }

    public boolean register(Module module) {
        if (module == null) {
            return false;
        }
        String id = module.getId();
        if (modules.containsKey(id)) {
            NecrozDLCClient.LOGGER.warn("[necrozd] duplicate module id '{}', registration rejected", id);
            return false;
        }
        String nameKey = module.getEnglishName().toLowerCase(Locale.ROOT);
        if (!displayNames.add(nameKey)) {
            NecrozDLCClient.LOGGER.warn("[necrozd] duplicate module name '{}', registration rejected",
                    module.getEnglishName());
            return false;
        }
        module.setChangeListener(this::onModuleChanged);
        modules.put(id, module);
        allView = List.copyOf(modules.values());
        revision++;
        return true;
    }

    private void onModuleChanged() {
        revision++;
        persistenceHook.run();
    }

    public Module byId(String id) {
        return modules.get(Module.toId(id));
    }

    public List<Module> all() {
        return allView;
    }

    public List<Module> byCategory(ModuleCategory category) {
        List<Module> result = new ArrayList<>();
        for (Module module : allView) {
            if (module.getCategory() == category) {
                result.add(module);
            }
        }
        return result;
    }

    public int size() {
        return modules.size();
    }

    public int enabledCount() {
        int count = 0;
        for (Module module : allView) {
            if (module.isEnabled()) {
                count++;
            }
        }
        return count;
    }

    /** Null until the widget has rendered at least once. */
    public HudBox hudBox(String moduleId) {
        HudBox box = hudBoxes.get(Module.toId(moduleId));
        return box != null && box.valid ? box : null;
    }

    private void ensureSnapshots() {
        long current = revision;
        if (current == snapshotRevision) {
            return;
        }
        List<Module> ticking = new ArrayList<>();
        List<Module> rendering = new ArrayList<>();
        for (Module module : modules.values()) {
            if (!module.isEnabled()) {
                continue;
            }
            ticking.add(module);
            if (module.isHud()) {
                rendering.add(module);
            }
        }
        tickView = List.copyOf(ticking);
        renderView = List.copyOf(rendering);
        snapshotRevision = current;
    }

    public void tickAll(MinecraftClient client) {
        if (client == null) {
            return;
        }
        ensureSnapshots();
        for (Module module : tickView) {
            try {
                module.onTick(client);
            } catch (Exception e) {
                isolate(module, "tick", e);
            }
        }
    }

    public void renderAll(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.options.hudHidden) {
            return;
        }
        ensureSnapshots();
        ClientPreferences preferences = ClientPreferences.get();
        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();
        for (Module module : renderView) {
            try {
                renderWidget(context, tickCounter, module, preferences, screenWidth, screenHeight);
            } catch (Exception e) {
                isolate(module, "render", e);
            }
        }
    }

    /**
     * Scales a widget around its own anchor using last frame's measured box, then republishes
     * the final screen-space bounds for the HUD editor. Converges after one frame.
     */
    private void renderWidget(DrawContext context, RenderTickCounter tickCounter, Module module,
                              ClientPreferences preferences, int screenWidth, int screenHeight) {
        HudBox box = hudBoxes.computeIfAbsent(module.getId(), key -> new HudBox());
        float scale = box.scale;
        boolean transformed = box.valid && scale != 1.0F;

        int offsetX = 0;
        int offsetY = 0;
        if (transformed) {
            int scaledWidth = Math.round(box.baseWidth * scale);
            int scaledHeight = Math.round(box.baseHeight * scale);
            if (box.baseX + scaledWidth > screenWidth - 2) {
                offsetX = (screenWidth - 2) - (box.baseX + scaledWidth);
            }
            if (box.baseY + scaledHeight > screenHeight - 2) {
                offsetY = (screenHeight - 2) - (box.baseY + scaledHeight);
            }
            if (box.baseX + offsetX < 2) {
                offsetX = 2 - box.baseX;
            }
            if (box.baseY + offsetY < 2) {
                offsetY = 2 - box.baseY;
            }
        }

        MatrixStack matrices = context.getMatrices();
        if (transformed) {
            matrices.push();
            matrices.translate(box.baseX + offsetX, box.baseY + offsetY, 0.0D);
            matrices.scale(scale, scale, 1.0F);
            matrices.translate(-box.baseX, -box.baseY, 0.0D);
        }
        HudDraw.armWidgetCapture();
        try {
            module.onRender(context, tickCounter);
        } finally {
            HudDraw.disarmWidgetCapture();
            if (transformed) {
                matrices.pop();
            }
        }

        if (HudDraw.hasCapturedWidget()) {
            box.baseX = HudDraw.capturedX();
            box.baseY = HudDraw.capturedY();
            box.baseWidth = HudDraw.capturedWidth();
            box.baseHeight = HudDraw.capturedHeight();
            box.x = box.baseX + offsetX;
            box.y = box.baseY + offsetY;
            box.width = Math.round(box.baseWidth * scale);
            box.height = Math.round(box.baseHeight * scale);
            box.valid = true;
            // The module created its preference entry during render, so defaults are preserved.
            box.scale = (float) preferences.widget(module.getId(), 0.01D, 0.01D).scale();
        } else {
            box.valid = false;
        }
    }

    public void shutdownAll() {
        for (Module module : allView) {
            try {
                module.onShutdown();
            } catch (Exception e) {
                NecrozDLCClient.LOGGER.error("[necrozd] module '{}' failed during shutdown", module.getId(), e);
            }
        }
    }

    private void isolate(Module module, String phase, Exception error) {
        NecrozDLCClient.LOGGER.error("[necrozd] module '{}' failed during {} and was disabled",
                module.getId(), phase, error);
        try {
            module.setEnabled(false);
        } catch (Exception nested) {
            NecrozDLCClient.LOGGER.error("[necrozd] module '{}' could not be disabled cleanly",
                    module.getId(), nested);
        }
    }
}