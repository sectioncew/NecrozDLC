package com.necrozd.client.modules.hud;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ClientPreferences;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.gui.RenderUtil;
import com.necrozd.client.gui.theme.Theme;
import com.necrozd.client.gui.theme.ThemeManager;
import com.necrozd.client.util.HudDraw;
import com.necrozd.client.util.PerfSampler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.Util;
import net.minecraft.util.hit.EntityHitResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Premium HUD в стиле Nursultan / Deluxe / Sadness.
 * Стили: Minimal (прозрачный) и OLED (чистый чёрный).
 * Виджеты: Watermark, Potions, Keybinds, Cooldowns, Target Info, Info Panel.
 */
public final class HudModule extends Module {

    private static HudModule instance;
    private final Map<String, BooleanSetting> toggles = new LinkedHashMap<>();

    private final ModeSetting style = add(new ModeSetting(
            "style", "Style", "Стиль",
            "HUD visual style", "Визуальный стиль HUD",
            0, "Minimal", "OLED"));

    private final BooleanSetting shadow = add(new BooleanSetting(
            "shadow", "Text Shadow", "Тень текста",
            "Vanilla text shadow", "Ванильная тень текста", false));

    private final BooleanSetting watermark = addToggle("w_watermark", "Watermark", "Ватермарка", true);
    private final BooleanSetting potions = addToggle("w_potions", "Potions", "Зелья", true);
    private final BooleanSetting keybinds = addToggle("w_keybinds", "Keybinds", "Бинды", true);
    private final BooleanSetting cooldowns = addToggle("w_cooldowns", "Cooldowns", "Кулдауны", true);
    private final BooleanSetting targetInfo = addToggle("w_target", "Target Info", "Инфо цели", true);
    private final BooleanSetting infoPanel = addToggle("w_info", "Info Panel", "Инфо-панель", true);

    private long lastRefresh;
    private final List<String[]> potionRows = new ArrayList<>();
    private String coordText = "";
    private String bpsText = "0.0 bps";
    private String pingText = "---ms";
    private double lastX, lastZ;
    private long lastCoordTime;

    public HudModule() {
        super("hud", "HUD", "HUD",
                "On-screen widgets", "Экранные виджеты",
                ModuleCategory.HUD, true);
        instance = this;
    }

    private BooleanSetting addToggle(String id, String en, String ru, boolean def) {
        BooleanSetting s = new BooleanSetting(id, en, ru, "Show " + en, "Показывать " + ru, def);
        toggles.put(id, add(s));
        return s;
    }

    public static HudModule get() { return instance; }

    public boolean widgetEnabled(String id) {
        BooleanSetting s = toggles.get(id);
        return s != null && s.get();
    }

    public List<String> widgetIds() {
        return new ArrayList<>(toggles.keySet());
    }

    @Override
    public void onRender(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        long now = Util.getMeasuringTimeMs();
        if (now - lastRefresh >= 250) {
            refreshCaches(client);
            lastRefresh = now;
        }

        if (watermark.get()) renderWatermark(ctx);
        if (potions.get()) renderPotions(ctx);
        if (keybinds.get()) renderKeybinds(ctx);
        if (cooldowns.get()) renderCooldowns(ctx);
        if (targetInfo.get()) renderTargetInfo(ctx);
        if (infoPanel.get()) renderInfoPanel(ctx);
    }

    private Theme theme() {
        try { return ThemeManager.current(); }
        catch (Throwable e) { return Theme.MIDNIGHT; }
    }

    private boolean isOLED() {
        return "OLED".equals(style.get());
    }

    private int accentColor() {
        return isOLED() ? 0xFFFFFFFF : theme().accentFrom;
    }

    private void renderBackground(DrawContext ctx, int x, int y, int w, int h, int radius) {
        Theme t = theme();
        if (isOLED()) {
            RenderUtil.roundRect(ctx, x, y, w, h, radius, RenderUtil.withAlpha(0x000000, 240));
            RenderUtil.roundBorder(ctx, x, y, w, h, radius, RenderUtil.withAlpha(0xFFFFFF, 30));
        } else {
            RenderUtil.roundRect(ctx, x, y, w, h, radius, RenderUtil.withAlpha(t.panelBg, 150));
            RenderUtil.roundBorder(ctx, x, y, w, h, radius, RenderUtil.withAlpha(t.border, 130));
        }
    }

    private void refreshCaches(MinecraftClient client) {
        potionRows.clear();
        List<StatusEffectInstance> effects = new ArrayList<>(client.player.getStatusEffects());
        effects.sort(Comparator.comparingInt(StatusEffectInstance::getDuration));
        for (StatusEffectInstance e : effects) {
            String name = e.getEffectType().value().getName().getString();
            if (e.getAmplifier() > 0) name += " " + (e.getAmplifier() + 1);
            int s = Math.max(0, e.getDuration() / 20);
            String time = (s / 60) + ":" + String.format(Locale.ROOT, "%02d", s % 60);
            int color = e.getEffectType().value().getColor() | 0xFF000000;
            potionRows.add(new String[]{name, time, Integer.toString(color)});
        }

        var pos = client.player.getBlockPos();
        coordText = String.format(Locale.ROOT, "%d %d %d", pos.getX(), pos.getY(), pos.getZ());

        long now = System.currentTimeMillis();
        double dx = client.player.getX() - lastX;
        double dz = client.player.getZ() - lastZ;
        double dt = (now - lastCoordTime) / 1000.0;
        if (dt > 0.05) {
            double dist = Math.sqrt(dx * dx + dz * dz);
            bpsText = String.format(Locale.ROOT, "%.1f bps", dist / dt);
            lastX = client.player.getX();
            lastZ = client.player.getZ();
            lastCoordTime = now;
        }

        PlayerListEntry entry = client.getNetworkHandler() != null
                ? client.getNetworkHandler().getPlayerListEntry(client.player.getUuid()) : null;
        pingText = entry != null ? entry.getLatency() + "ms" : "---ms";
    }

    // ===== WATERMARK =====
    private void renderWatermark(DrawContext ctx) {
        ClientPreferences prefs = ClientPreferences.get();
        Theme t = theme();

        String title = "NECROZDLC";
        String ver = "v" + NecrozDLCClient.getVersion();
        String fps = PerfSampler.INSTANCE.fpsText();

        int w = 128, h = 16;
        int x = HudDraw.anchorX(prefs.widget("w_watermark", 0.005, 0.005).x(), w, ctx.getScaledWindowWidth());
        int y = HudDraw.anchorY(prefs.widget("w_watermark", 0.005, 0.005).y(), h, ctx.getScaledWindowHeight());

        renderBackground(ctx, x, y, w, h, 4);
        ctx.fill(x + 2, y + 3, x + 4, y + h - 3, accentColor());

        RenderUtil.text(ctx, title, x + 8, y + 4, t.text, shadow.get());
        int tw = RenderUtil.width(title);
        RenderUtil.text(ctx, ver, x + 10 + tw, y + 5, t.textDim, shadow.get());

        int fw = RenderUtil.width(fps);
        RenderUtil.text(ctx, fps, x + w - fw - 6, y + 4, accentColor(), shadow.get());
    }

    // ===== POTIONS =====
    private void renderPotions(DrawContext ctx) {
        if (potionRows.isEmpty()) return;
        ClientPreferences prefs = ClientPreferences.get();
        Theme t = theme();

        int maxW = 90;
        for (String[] r : potionRows) {
            int w = RenderUtil.width(r[0]) + RenderUtil.width(r[1]) + 26;
            if (w > maxW) maxW = w;
        }
        maxW = Math.min(155, maxW);
        int h = 15 + potionRows.size() * 11;

        int x = HudDraw.anchorX(prefs.widget("w_potions", 0.87, 0.05).x(), maxW, ctx.getScaledWindowWidth());
        int y = HudDraw.anchorY(prefs.widget("w_potions", 0.87, 0.05).y(), h, ctx.getScaledWindowHeight());

        renderBackground(ctx, x, y, maxW, h, 5);
        RenderUtil.text(ctx, "POTIONS", x + 6, y + 3, accentColor(), shadow.get());
        RenderUtil.hairline(ctx, x + 6, y + 12, maxW - 12,
                RenderUtil.withAlpha(t.border, 180), RenderUtil.withAlpha(t.border, 40));

        int ry = y + 15;
        for (String[] row : potionRows) {
            int color;
            try { color = Integer.parseInt(row[2]); } catch (Exception e) { color = t.text; }
            ctx.fill(x + 6, ry + 2, x + 8, ry + 7, color);
            RenderUtil.text(ctx, row[0], x + 12, ry, t.text, shadow.get());
            int tw = RenderUtil.width(row[1]);
            RenderUtil.text(ctx, row[1], x + maxW - tw - 6, ry, t.textDim, shadow.get());
            ry += 11;
        }
    }

    // ===== KEYBINDS =====
    private void renderKeybinds(DrawContext ctx) {
        ClientPreferences prefs = ClientPreferences.get();
        Theme t = theme();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options == null) return;

        int w = 88, h = 70;
        int x = HudDraw.anchorX(prefs.widget("w_keybinds", 0.005, 0.52).x(), w, ctx.getScaledWindowWidth());
        int y = HudDraw.anchorY(prefs.widget("w_keybinds", 0.005, 0.52).y(), h, ctx.getScaledWindowHeight());

        renderBackground(ctx, x, y, w, h, 5);
        RenderUtil.text(ctx, "KEYS", x + 6, y + 3, accentColor(), shadow.get());

        int keyY = y + 16;
        drawKeyRow(ctx, x + 8, keyY, "W", client.options.forwardKey.isPressed(), w - 16);
        drawKeyRow(ctx, x + 8, keyY + 9, "A", client.options.leftKey.isPressed(), w - 16);
        drawKeyRow(ctx, x + 8, keyY + 18, "S", client.options.backKey.isPressed(), w - 16);
        drawKeyRow(ctx, x + 8, keyY + 27, "D", client.options.rightKey.isPressed(), w - 16);
        drawKeyRow(ctx, x + 8, keyY + 36, "SPACE", client.options.jumpKey.isPressed(), w - 16);
        drawKeyRow(ctx, x + 8, keyY + 45, "SHIFT", client.options.sneakKey.isPressed(), w - 16);
    }

    private void drawKeyRow(DrawContext ctx, int x, int y, String label, boolean pressed, int w) {
        Theme t = theme();
        int color = pressed ? accentColor() : t.textDim;
        String state = pressed ? "●" : "○";
        RenderUtil.text(ctx, label, x, y, t.text, shadow.get());
        RenderUtil.text(ctx, state, x + w - 8, y, color, shadow.get());
    }

    // ===== COOLDOWNS =====
    private void renderCooldowns(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPreferences prefs = ClientPreferences.get();
        Theme t = theme();

        float cooldown = client.player.getAttackCooldownProgress(0.0f);

        int w = 78, h = 16;
        int x = HudDraw.anchorX(prefs.widget("w_cooldowns", 0.87, 0.70).x(), w, ctx.getScaledWindowWidth());
        int y = HudDraw.anchorY(prefs.widget("w_cooldowns", 0.87, 0.70).y(), h, ctx.getScaledWindowHeight());

        renderBackground(ctx, x, y, w, h, 4);
        RenderUtil.text(ctx, "ATK", x + 6, y + 4, t.textDim, shadow.get());

        int color = cooldown >= 0.95f ? accentColor() : t.textDim;
        int barX = x + 26, barY = y + 6, barW = w - 32, barH = 4;
        RenderUtil.roundRect(ctx, barX, barY, barW, barH, 1, RenderUtil.withAlpha(t.border, 200));
        int filled = Math.round(cooldown * barW);
        if (filled > 0) RenderUtil.roundRect(ctx, barX, barY, filled, barH, 1, color);
    }

    // ===== TARGET INFO (HP + имя) =====
    private void renderTargetInfo(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(client.crosshairTarget instanceof EntityHitResult hit) ||
                !(hit.getEntity() instanceof LivingEntity target)) return;

        ClientPreferences prefs = ClientPreferences.get();
        Theme t = theme();

        float hp = target.getHealth();
        float max = Math.max(1, target.getMaxHealth());
        float ratio = Math.max(0, Math.min(1, hp / max));
        String hpText = String.format(Locale.ROOT, "%.1f / %.0f", hp, max);

        int w = 130, h = 34;
        int x = HudDraw.anchorX(prefs.widget("w_target", 0.5, 0.62).x(), w, ctx.getScaledWindowWidth());
        int y = HudDraw.anchorY(prefs.widget("w_target", 0.5, 0.62).y(), h, ctx.getScaledWindowHeight());

        renderBackground(ctx, x, y, w, h, 5);

        String name = RenderUtil.truncate(target.getName().getString(), w - 40);
        RenderUtil.text(ctx, name, x + 6, y + 3, t.text, shadow.get());
        int hw = RenderUtil.width(hpText);
        RenderUtil.text(ctx, hpText, x + w - hw - 6, y + 3, t.textDim, shadow.get());

        int hpColor = ratio > 0.6f ? 0xFF4ADE80 : (ratio > 0.3f ? 0xFFFACC15 : 0xFFF87171);
        int barX = x + 6, barY = y + 16, barW = w - 12, barH = 4;
        RenderUtil.roundRect(ctx, barX, barY, barW, barH, 2, RenderUtil.withAlpha(t.border, 200));
        int filled = Math.round(ratio * barW);
        if (filled > 0) RenderUtil.roundRect(ctx, barX, barY, filled, barH, 2, hpColor);

        int armor = target.getArmor();
        String armorText = armor > 0 ? ("Armor " + armor) : "No armor";
        RenderUtil.text(ctx, armorText, x + 6, y + 23, t.textFaint, shadow.get());
    }

    // ===== INFO PANEL =====
    private void renderInfoPanel(DrawContext ctx) {
        ClientPreferences prefs = ClientPreferences.get();
        Theme t = theme();

        int w = 128, h = 57;
        int x = HudDraw.anchorX(prefs.widget("w_info", 0.005, 0.80).x(), w, ctx.getScaledWindowWidth());
        int y = HudDraw.anchorY(prefs.widget("w_info", 0.005, 0.80).y(), h, ctx.getScaledWindowHeight());

        renderBackground(ctx, x, y, w, h, 5);
        RenderUtil.text(ctx, "INFO", x + 6, y + 3, accentColor(), shadow.get());
        RenderUtil.hairline(ctx, x + 6, y + 12, w - 12,
                RenderUtil.withAlpha(t.border, 180), RenderUtil.withAlpha(t.border, 40));

        int ry = y + 15;
        drawInfoLine(ctx, x, ry, w, "XYZ", coordText); ry += 11;
        drawInfoLine(ctx, x, ry, w, "BPS", bpsText); ry += 11;
        drawInfoLine(ctx, x, ry, w, "TPS", "20.0"); ry += 11;
        drawInfoLine(ctx, x, ry, w, "Ping", pingText);
    }

    private void drawInfoLine(DrawContext ctx, int x, int y, int w, String label, String value) {
        Theme t = theme();
        RenderUtil.text(ctx, label, x + 6, y, t.textDim, shadow.get());
        int vw = RenderUtil.width(value);
        RenderUtil.text(ctx, value, x + w - vw - 6, y, t.text, shadow.get());
    }
}