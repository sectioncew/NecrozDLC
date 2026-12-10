package com.necrozd.client.modules.hud;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ClientPreferences;
import com.necrozd.client.core.Lang;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import com.necrozd.client.gui.Mark;
import com.necrozd.client.gui.Palette;
import com.necrozd.client.gui.RenderUtil;
import com.necrozd.client.util.HudDraw;
import com.necrozd.client.util.PerfSampler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class HudModule extends Module {

    public static final String KEY = "hud";
    private static final long REFRESH_MS = 250L;

    public static final class Box {
        public boolean valid;
        public int baseX;
        public int baseY;
        public int baseWidth;
        public int baseHeight;
        public int x;
        public int y;
        public int width;
        public int height;
    }

    private static HudModule instance;

    private final Map<String, Box> boxes = new HashMap<>();
    private final Map<String, BooleanSetting> toggles = new LinkedHashMap<>();

    private final BooleanSetting shadow = add(new BooleanSetting("shadow", "Text shadow", "Тень текста",
            "Vanilla text shadow for all widgets.", "Ванильная тень текста для всех виджетов.", true));
    private final NumberSetting opacity = add(NumberSetting.ofInt("opacity", "Background", "Фон",
            "Widget background opacity.", "Непрозрачность фона виджетов.", 82, 0, 100, "%"));
    private final BooleanSetting markGlow = add(new BooleanSetting("mark_glow", "Mark glow", "Свечение знака",
            "Soft glow around the watermark sign.", "Мягкое свечение вокруг знака.", true));

    private final BooleanSetting potionsAmplifier = add(new BooleanSetting("potions_amp", "Effect level", "Уровень эффекта",
            "Show amplifier in potion rows.", "Показывать уровень эффекта.", true));
    private final BooleanSetting targetHeld = add(new BooleanSetting("target_held", "Held item", "Предмет в руке",
            "Show target main-hand item.", "Показывать предмет цели.", true));
    private final BooleanSetting keysMouse = add(new BooleanSetting("keys_mouse", "Mouse buttons", "Кнопки мыши",
            "Show LMB/RMB in keystrokes.", "Показывать ЛКМ/ПКМ.", true));
    private final BooleanSetting keysJump = add(new BooleanSetting("keys_jump", "Jump", "Прыжок",
            "Show space in keystrokes.", "Показывать пробел.", true));
    private final BooleanSetting perfLow = add(new BooleanSetting("perf_low", "1% low", "1% low",
            "Show worst-percentile FPS.", "Показывать худший процентиль FPS.", true));
    private final BooleanSetting perfHeap = add(new BooleanSetting("perf_heap", "Heap", "Память",
            "Show Java heap usage.", "Показывать память JVM.", true));
    private final BooleanSetting coordDimension = add(new BooleanSetting("coord_dim", "Dimension", "Измерение",
            "Show dimension name.", "Показывать измерение.", true));
    private final BooleanSetting coordFacing = add(new BooleanSetting("coord_facing", "Facing", "Направление",
            "Show facing direction.", "Показывать направление.", true));

    private long lastRefresh;
    private String coordPosition = "";
    private String coordDimensionText = "";
    private String coordFacingText = "";
    private int coordLastX = Integer.MIN_VALUE;
    private int coordLastZ = Integer.MIN_VALUE;
    private String coordLastDim = "";
    private String coordLastFacing = "";
    private final List<String[]> potionRows = new ArrayList<>();
    private final List<String[]> armorRows = new ArrayList<>();
    private String targetName = "";
    private String targetHealth = "";
    private String targetArmor = "";
    private String targetHeldText = "";
    private float targetRatio;
    private int targetEntityId = -1;

    private float lastCooldown;
    private int comboCount;
    private long lastHitTime;
    private String comboText = "";

    public HudModule() {
        super(KEY, "HUD", "ХУД",
                "All on-screen widgets in one place.",
                "Все экранные виджеты в одном месте.",
                ModuleCategory.HUD, true);
        instance = this;
        toggle("w_watermark", "Watermark", "Ватермарка", true);
        toggle("w_coordinates", "Coordinates", "Координаты", false);
        toggle("w_performance", "Performance", "Мониторинг", false);
        toggle("w_potions", "Potions", "Эффекты", false);
        toggle("w_target", "Target", "Цель", false);
        toggle("w_armor", "Armor", "Броня", false);
        toggle("w_keystrokes", "Keystrokes", "Клавиши", false);
        toggle("w_cooldown", "Cooldown", "Кулдаун", false);
        toggle("w_distance", "Distance", "Дистанция", false);
        toggle("w_combo", "Combo", "Комбо", false);
        toggle("w_ping", "Ping", "Пинг", false);
    }

    private void toggle(String id, String en, String ru, boolean def) {
        toggles.put(id, add(new BooleanSetting(id, en, ru,
                "Shows the " + en.toLowerCase(java.util.Locale.ROOT) + " widget.",
                "Показывает виджет: " + ru.toLowerCase(java.util.Locale.ROOT) + ".", def)));
    }

    public static HudModule get() {
        return instance;
    }

    public List<String> widgetIds() {
        return new ArrayList<>(toggles.keySet());
    }

    public boolean widgetEnabled(String id) {
        BooleanSetting setting = toggles.get(id);
        return setting != null && setting.get();
    }

    public void setWidgetEnabled(String id, boolean value) {
        BooleanSetting setting = toggles.get(id);
        if (setting != null) {
            setting.set(value);
        }
    }

    public static String widgetName(String id) {
        return switch (id) {
            case "w_watermark" -> Lang.get("Watermark", "Ватермарка");
            case "w_coordinates" -> Lang.get("Coordinates", "Координаты");
            case "w_performance" -> Lang.get("Performance", "Мониторинг");
            case "w_potions" -> Lang.get("Potions", "Эффекты");
            case "w_target" -> Lang.get("Target", "Цель");
            case "w_armor" -> Lang.get("Armor", "Броня");
            case "w_keystrokes" -> Lang.get("Keystrokes", "Клавиши");
            case "w_cooldown" -> Lang.get("Cooldown", "Кулдаун");
            case "w_distance" -> Lang.get("Distance", "Дистанция");
            case "w_combo" -> Lang.get("Combo", "Комбо");
            case "w_ping" -> Lang.get("Ping", "Пинг");
            default -> id;
        };
    }

    public Box box(String widgetId) {
        Box box = boxes.get(widgetId);
        return box != null && box.valid ? box : null;
    }

    @Override
    public void onRender(DrawContext context, RenderTickCounter tickCounter) {
        long now = Util.getMeasuringTimeMs();
        if (now - lastRefresh >= REFRESH_MS) {
            lastRefresh = now;
            refreshCaches(MinecraftClient.getInstance());
        }
        if (widgetEnabled("w_watermark")) {
            renderMark(context);
        }
        if (widgetEnabled("w_coordinates")) {
            renderPanel(context, "w_coordinates", 0.006D, 0.80D, () -> drawCoordinates(context));
        }
        if (widgetEnabled("w_performance")) {
            renderPanel(context, "w_performance", 0.006D, 0.10D, () -> drawPerformance(context));
        }
        if (widgetEnabled("w_potions")) {
            renderPanel(context, "w_potions", 0.86D, 0.06D, () -> drawPotions(context));
        }
        if (widgetEnabled("w_target")) {
            renderPanel(context, "w_target", 0.40D, 0.58D, () -> drawTarget(context));
        }
        if (widgetEnabled("w_armor")) {
            renderPanel(context, "w_armor", 0.86D, 0.35D, () -> drawArmor(context));
        }
        if (widgetEnabled("w_keystrokes")) {
            renderPanel(context, "w_keystrokes", 0.006D, 0.52D, () -> drawKeystrokes(context));
        }
        if (widgetEnabled("w_cooldown")) {
            renderPanel(context, "w_cooldown", 0.86D, 0.70D, () -> drawCooldown(context));
        }
        if (widgetEnabled("w_distance")) {
            renderPanel(context, "w_distance", 0.86D, 0.75D, () -> drawDistance(context));
        }
        if (widgetEnabled("w_combo")) {
            renderPanel(context, "w_combo", 0.40D, 0.68D, () -> drawCombo(context));
        }
        if (widgetEnabled("w_ping")) {
            renderPanel(context, "w_ping", 0.006D, 0.20D, () -> drawPing(context));
        }
    }

    private boolean applyTransform(DrawContext context, Box box, float scale, int screenWidth, int screenHeight) {
        if (!box.valid || scale == 1.0F) {
            return false;
        }
        int scaledWidth = Math.round(box.baseWidth * scale);
        int scaledHeight = Math.round(box.baseHeight * scale);
        int offsetX = 0;
        int offsetY = 0;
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
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(box.baseX + offsetX, box.baseY + offsetY, 0.0D);
        matrices.scale(scale, scale, 1.0F);
        matrices.translate(-box.baseX, -box.baseY, 0.0D);
        box.x = box.baseX + offsetX;
        box.y = box.baseY + offsetY;
        box.width = scaledWidth;
        box.height = scaledHeight;
        return true;
    }

    private void renderMark(DrawContext context) {
        ClientPreferences preferences = ClientPreferences.get();
        ClientPreferences.Widget widget = preferences.widget("w_watermark", 0.006D, 0.010D);
        Box box = boxes.computeIfAbsent("w_watermark", key -> new Box());
        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();

        int size = 14;
        if (!box.valid) {
            box.baseWidth = size;
            box.baseHeight = size;
            box.baseX = HudDraw.anchorX(widget.x, size, screenWidth);
            box.baseY = HudDraw.anchorY(widget.y, size, screenHeight);
            box.x = box.baseX;
            box.y = box.baseY;
            box.width = size;
            box.height = size;
            box.valid = true;
        }
        float scale = (float) widget.scale;
        boolean transformed = applyTransform(context, box, scale, screenWidth, screenHeight);
        try {
            int drawSize = transformed ? box.baseWidth : size;
            if (markGlow.get()) {
                Mark.drawGlow(context, box.baseX - 2, box.baseY - 2, drawSize + 4, Palette.accent(0.5F));
            }
            Mark.draw(context, box.baseX, box.baseY, drawSize,
                    Palette.SILVER, Palette.accent(0.7F), Math.round(255 * opacity.getInt() / 100.0F));
        } finally {
            if (transformed) {
                context.getMatrices().pop();
            }
        }
    }

    private void renderPanel(DrawContext context, String id, double defX, double defY, Runnable draw) {
        ClientPreferences preferences = ClientPreferences.get();
        ClientPreferences.Widget widget = preferences.widget(id, defX, defY);
        Box box = boxes.computeIfAbsent(id, key -> new Box());
        float scale = (float) widget.scale;
        int screenWidth = context.getScaledWindowWidth();
        int screenHeight = context.getScaledWindowHeight();
        boolean transformed = applyTransform(context, box, scale, screenWidth, screenHeight);

        HudDraw.armWidgetCapture();
        try {
            draw.run();
        } finally {
            HudDraw.disarmWidgetCapture();
            if (transformed) {
                context.getMatrices().pop();
            }
        }
        if (HudDraw.hasCapturedWidget()) {
            box.baseX = HudDraw.capturedX();
            box.baseY = HudDraw.capturedY();
            box.baseWidth = HudDraw.capturedWidth();
            box.baseHeight = HudDraw.capturedHeight();
            if (!transformed) {
                box.x = box.baseX;
                box.y = box.baseY;
                box.width = box.baseWidth;
                box.height = box.baseHeight;
            }
            box.valid = true;
        } else {
            box.valid = false;
        }
    }

    private void refreshCaches(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            potionRows.clear();
            armorRows.clear();
            return;
        }
        BlockPos pos = client.player.getBlockPos();
        if (pos.getX() != coordLastX || pos.getZ() != coordLastZ) {
            coordLastX = pos.getX();
            coordLastZ = pos.getZ();
            coordPosition = "X " + pos.getX() + "   Y " + pos.getY() + "   Z " + pos.getZ();
        }
        String dimension = client.world.getRegistryKey().getValue().getPath();
        if (!dimension.equals(coordLastDim)) {
            coordLastDim = dimension;
            coordDimensionText = dimension;
        }
        String facing = client.player.getHorizontalFacing().asString();
        if (!facing.equals(coordLastFacing)) {
            coordLastFacing = facing;
            coordFacingText = facing;
        }

        potionRows.clear();
        List<StatusEffectInstance> effects = new ArrayList<>(client.player.getStatusEffects());
        effects.sort(Comparator.comparingInt(StatusEffectInstance::getDuration));
        for (StatusEffectInstance effect : effects) {
            String name = effect.getEffectType().value().getName().getString();
            if (potionsAmplifier.get() && effect.getAmplifier() > 0) {
                name = name + " " + (effect.getAmplifier() + 1);
            }
            int seconds = Math.max(0, effect.getDuration() / 20);
            String time = (seconds / 60) + ":" + String.format(java.util.Locale.ROOT, "%02d", seconds % 60);
            potionRows.add(new String[]{name, time,
                    Integer.toString(effect.getEffectType().value().getColor() | 0xFF000000)});
        }

        armorRows.clear();
        List<ItemStack> pieces = new ArrayList<>(4);
        for (ItemStack stack : client.player.getArmorItems()) {
            pieces.add(stack);
        }
        String[] labels = {"Boots", "Legs", "Chest", "Helm"};
        for (int i = pieces.size() - 1; i >= 0; i--) {
            ItemStack stack = pieces.get(i);
            String label = labels[Math.min(i, labels.length - 1)];
            if (stack.isEmpty()) {
                armorRows.add(new String[]{label, "-", "0", "0.0"});
                continue;
            }
            int max = stack.getMaxDamage();
            if (max <= 0) {
                armorRows.add(new String[]{label, "~", "1", "1.0"});
                continue;
            }
            int left = Math.max(0, max - stack.getDamage());
            float ratio = left / (float) max;
            armorRows.add(new String[]{label, Integer.toString(left),
                    ratio > 0.5F ? "2" : (ratio > 0.2F ? "1" : "0"), Float.toString(ratio)});
        }

        float currentCooldown = client.player.getAttackCooldownProgress(0.0F);
        if (lastCooldown > 0.8F && currentCooldown < 0.3F) {
            if (client.crosshairTarget instanceof EntityHitResult hit) {
                Entity target = hit.getEntity();
                if (target instanceof LivingEntity) {
                    int targetId = target.getId();
                    if (targetId == targetEntityId || comboCount == 0) {
                        comboCount++;
                        lastHitTime = System.currentTimeMillis();
                        targetEntityId = targetId;
                    } else {
                        comboCount = 1;
                        lastHitTime = System.currentTimeMillis();
                        targetEntityId = targetId;
                    }
                }
            }
        }
        lastCooldown = currentCooldown;
        if (System.currentTimeMillis() - lastHitTime > 3000L && comboCount > 0) {
            comboCount = 0;
            targetEntityId = -1;
            comboText = "";
        } else if (comboCount > 0) {
            comboText = Integer.toString(comboCount);
        }
    }

    private int plateAlpha() {
        return opacity.getInt();
    }

    private void drawWatermark(DrawContext context) {
        ClientPreferences preferences = ClientPreferences.get();
        ClientPreferences.Widget widget = preferences.widget("watermark", 0.006D, 0.010D);
        int width = 140;
        int height = 22;
        int x = HudDraw.anchorX(widget.x, width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(widget.y, height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);
        RenderUtil.hairline(context, x + 2, y + height - 2, width - 4,
                Palette.ACCENT_FROM, Palette.ACCENT_B);

        Mark.draw(context, x + 6, y + 7, 8, Palette.SILVER, Palette.ACCENT_FROM, 255);

        RenderUtil.text(context, "NECROZDLC", x + 18, y + 5, Palette.TEXT, false);
        String version = "v" + NecrozDLCClient.getVersion();
        int verWidth = RenderUtil.width(version);
        RenderUtil.text(context, version, x + width - verWidth - 6, y + 7, Palette.TEXT_FAINT, false);
    }

    private void drawPerformance(DrawContext context) {
        ClientPreferences preferences = ClientPreferences.get();
        PerfSampler perf = PerfSampler.INSTANCE;
        int width = 110;
        int rows = 1 + (perfLow.get() ? 1 : 0) + (perfHeap.get() ? 1 : 0);
        int height = 14 + rows * 10;
        int x = HudDraw.anchorX(preferences.widget("w_performance", 0.006D, 0.10D).x,
                width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(preferences.widget("w_performance", 0.006D, 0.10D).y,
                height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);
        RenderUtil.text(context, "PERFORMANCE", x + 6, y + 3, Palette.ACCENT_FROM, false);
        context.fillGradient(x + 6, y + 12, x + width - 6, y + 13,
                RenderUtil.alpha(Palette.BORDER_HI, 160),
                RenderUtil.alpha(Palette.BORDER_HI, 40));

        int rowY = y + 15;
        drawInfoRow(context, x, rowY, width, "FPS", perf.fpsText(), perf.fpsColor());
        rowY += 10;
        if (perfLow.get()) {
            drawInfoRow(context, x, rowY, width, "1% LOW", perf.lowText(), Palette.TEXT);
            rowY += 10;
        }
        if (perfHeap.get()) {
            drawInfoRow(context, x, rowY, width, "HEAP", perf.heapText(), perf.heapColor());
            rowY += 10;
            int barX = x + 6;
            int barY = rowY - 3;
            int barW = width - 12;
            int barH = 3;
            context.fill(barX, barY, barX + barW, barY + barH,
                    RenderUtil.alpha(Palette.GRAPHITE, 220));
            int filled = Math.max(0, Math.min(barW,
                    Math.round((float) (perf.heapPercent() / 100.0D) * barW)));
            if (filled > 0) {
                context.fill(barX, barY, barX + filled, barY + barH, perf.heapColor());
            }
        }
    }

    private void drawCoordinates(DrawContext context) {
        ClientPreferences preferences = ClientPreferences.get();
        int width = Math.max(120, RenderUtil.width(coordPosition) + 14);
        if (coordDimension.get()) {
            width = Math.max(width, RenderUtil.width(coordDimensionText) + 14);
        }
        int rows = 1 + (coordDimension.get() ? 1 : 0) + (coordFacing.get() ? 1 : 0);
        int height = 14 + rows * 10;
        int x = HudDraw.anchorX(preferences.widget("w_coordinates", 0.006D, 0.80D).x,
                width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(preferences.widget("w_coordinates", 0.006D, 0.80D).y,
                height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);
        RenderUtil.text(context, "POSITION", x + 6, y + 3, Palette.ACCENT_FROM, false);
        context.fillGradient(x + 6, y + 12, x + width - 6, y + 13,
                RenderUtil.alpha(Palette.BORDER_HI, 160),
                RenderUtil.alpha(Palette.BORDER_HI, 40));

        int rowY = y + 15;
        RenderUtil.text(context, coordPosition, x + 6, rowY, Palette.TEXT, false);
        rowY += 10;
        if (coordDimension.get()) {
            RenderUtil.text(context, coordDimensionText, x + 6, rowY, Palette.SILVER, false);
            rowY += 10;
        }
        if (coordFacing.get()) {
            RenderUtil.text(context, coordFacingText, x + 6, rowY, Palette.TEXT_DIM, false);
        }
    }

    private void drawArmor(DrawContext context) {
        if (armorRows.isEmpty()) return;
        ClientPreferences preferences = ClientPreferences.get();
        int width = 110;
        int height = 14 + armorRows.size() * 12;
        int x = HudDraw.anchorX(preferences.widget("w_armor", 0.86D, 0.35D).x,
                width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(preferences.widget("w_armor", 0.86D, 0.35D).y,
                height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);
        RenderUtil.text(context, "ARMOR", x + 6, y + 3, Palette.ACCENT_FROM, false);
        context.fillGradient(x + 6, y + 12, x + width - 6, y + 13,
                RenderUtil.alpha(Palette.BORDER_HI, 160),
                RenderUtil.alpha(Palette.BORDER_HI, 40));

        int rowY = y + 15;
        for (String[] entry : armorRows) {
            int color = switch (entry[2]) {
                case "2" -> Palette.GOOD;
                case "1" -> Palette.WARN;
                default -> Palette.BAD;
            };
            float ratio;
            try {
                ratio = Float.parseFloat(entry[3]);
            } catch (NumberFormatException e) {
                ratio = 0.0F;
            }
            RenderUtil.text(context, entry[0], x + 6, rowY, Palette.TEXT_DIM, false);
            RenderUtil.text(context, entry[1], x + width - 6 - RenderUtil.width(entry[1]),
                    rowY, color, false);
            int barX = x + 46;
            int barY = rowY + 3;
            int barW = 40;
            int barH = 3;
            context.fill(barX, barY, barX + barW, barY + barH,
                    RenderUtil.alpha(Palette.GRAPHITE, 220));
            int filled = Math.max(0, Math.min(barW, Math.round(ratio * barW)));
            if (filled > 0) {
                context.fill(barX, barY, barX + filled, barY + barH, color);
            }
            rowY += 12;
        }
    }

    private void drawKeystrokes(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options == null) {
            return;
        }
        int box = 18;
        int gap = 3;
        int width = 6 + box * 3 + gap * 2;
        boolean jump = keysJump.get();
        boolean mouse = keysMouse.get();
        int height = 18 + box * 2 + gap + (jump ? box / 2 + gap : 0) + (mouse ? box / 2 + gap : 0);
        ClientPreferences preferences = ClientPreferences.get();
        int x = HudDraw.anchorX(preferences.widget("w_keystrokes", 0.006D, 0.52D).x,
                width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(preferences.widget("w_keystrokes", 0.006D, 0.52D).y,
                height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);

        int left = x + 3;
        int middle = left + box + gap;
        int right = middle + box + gap;
        int rowOne = y + 4;
        int rowTwo = rowOne + box + gap;

        drawKey(context, middle, rowOne, box, box, "W", client.options.forwardKey.isPressed());
        drawKey(context, left, rowTwo, box, box, "A", client.options.leftKey.isPressed());
        drawKey(context, middle, rowTwo, box, box, "S", client.options.backKey.isPressed());
        drawKey(context, right, rowTwo, box, box, "D", client.options.rightKey.isPressed());

        int cursorY = rowTwo + box + gap;
        if (jump) {
            drawKey(context, left, cursorY, box * 3 + gap * 2, box / 2, "SPACE",
                    client.options.jumpKey.isPressed());
            cursorY += box / 2 + gap;
        }
        if (mouse) {
            int half = (box * 3 + gap * 2 - gap) / 2;
            drawKey(context, left, cursorY, half, box / 2, "LMB",
                    client.options.attackKey.isPressed());
            drawKey(context, left + half + gap, cursorY, half, box / 2, "RMB",
                    client.options.useKey.isPressed());
        }
    }

    private void drawKey(DrawContext context, int x, int y, int width, int height,
                         String label, boolean pressed) {
        int bg = pressed
                ? RenderUtil.alpha(Palette.ACCENT_FROM, 220)
                : RenderUtil.alpha(Palette.GRAPHITE, 200);
        int textColor = pressed ? 0xFFFFFFFF : Palette.TEXT_DIM;
        context.fill(x, y, x + width, y + height, bg);
        context.fill(x, y, x + width, y + 1,
                RenderUtil.alpha(Palette.BORDER_HI, pressed ? 200 : 120));
        context.fill(x, y + height - 1, x + width, y + height,
                RenderUtil.alpha(Palette.BORDER_HI, pressed ? 200 : 120));
        context.fill(x, y, x + 1, y + height,
                RenderUtil.alpha(Palette.BORDER_HI, pressed ? 200 : 120));
        context.fill(x + width - 1, y, x + width, y + height,
                RenderUtil.alpha(Palette.BORDER_HI, pressed ? 200 : 120));
        int textWidth = RenderUtil.width(label);
        RenderUtil.text(context, label, x + (width - textWidth) / 2,
                y + (height - 8) / 2, textColor, false);
    }

    private void drawPotions(DrawContext context) {
        if (potionRows.isEmpty()) return;
        ClientPreferences preferences = ClientPreferences.get();
        int width = Math.min(150, Math.max(90,
                potionRows.stream().mapToInt(r -> RenderUtil.width(r[0]) + RenderUtil.width(r[1]) + 24).max().orElse(90)));
        int height = 14 + potionRows.size() * 10;
        int x = HudDraw.anchorX(preferences.widget("w_potions", 0.86D, 0.06D).x,
                width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(preferences.widget("w_potions", 0.86D, 0.06D).y,
                height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);
        RenderUtil.text(context, "EFFECTS", x + 6, y + 3, Palette.ACCENT_FROM, false);
        context.fillGradient(x + 6, y + 12, x + width - 6, y + 13,
                RenderUtil.alpha(Palette.BORDER_HI, 160),
                RenderUtil.alpha(Palette.BORDER_HI, 40));

        int rowY = y + 15;
        for (String[] entry : potionRows) {
            int color;
            try {
                color = Integer.parseInt(entry[2]);
            } catch (NumberFormatException e) {
                color = Palette.SILVER;
            }
            context.fill(x + 6, rowY + 2, x + 8, rowY + 7, color);
            RenderUtil.text(context, entry[0], x + 12, rowY, Palette.TEXT, false);
            RenderUtil.text(context, entry[1], x + width - 6 - RenderUtil.width(entry[1]),
                    rowY, Palette.TEXT_DIM, false);
            rowY += 10;
        }
    }

    private void drawTarget(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(client.crosshairTarget instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity living)) {
            return;
        }
        if (living.getId() != targetEntityId) {
            targetEntityId = living.getId();
            targetName = living.getName().getString();
            float health = living.getHealth();
            float max = Math.max(1.0F, living.getMaxHealth());
            targetRatio = Math.max(0.0F, Math.min(1.0F, health / max));
            targetHealth = String.format(java.util.Locale.ROOT, "%.1f / %.0f", health, max);
            int armor = living.getArmor();
            targetArmor = armor > 0 ? ("Armor " + armor) : Lang.get("Armor none", "Без брони");
            targetHeldText = living.getMainHandStack().isEmpty()
                    ? Lang.get("Empty", "Пусто")
                    : living.getMainHandStack().getName().getString();
        }

        ClientPreferences preferences = ClientPreferences.get();
        boolean shade = shadow.get();
        int width = 140;
        int height = targetHeld.get() ? 56 : 44;
        int x = HudDraw.anchorX(preferences.widget("w_target", 0.40D, 0.58D).x,
                width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(preferences.widget("w_target", 0.40D, 0.58D).y,
                height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);

        String name = RenderUtil.truncate(targetName, width - 12);
        RenderUtil.text(context, name, x + 6, y + 3, Palette.ACCENT_FROM, shade);

        int barColor = targetRatio > 0.6F ? Palette.GOOD
                : (targetRatio > 0.3F ? Palette.WARN : Palette.BAD);

        int barX = x + 6;
        int barY = y + 14;
        int barW = width - 12;
        int barH = 4;
        context.fill(barX, barY, barX + barW, barY + barH,
                RenderUtil.alpha(Palette.GRAPHITE, 220));
        int filled = Math.max(0, Math.min(barW, Math.round(targetRatio * barW)));
        if (filled > 0) {
            context.fill(barX, barY, barX + filled, barY + barH, barColor);
        }

        RenderUtil.text(context, targetHealth, x + 6, y + 21, Palette.TEXT, shade);
        RenderUtil.text(context, targetArmor, x + width - 6 - RenderUtil.width(targetArmor),
                y + 21, Palette.TEXT_DIM, shade);

        if (targetHeld.get()) {
            RenderUtil.hairline(context, x + 6, y + 32, width - 12,
                    RenderUtil.alpha(Palette.BORDER_HI, 120),
                    RenderUtil.alpha(Palette.BORDER_HI, 40));
            String held = RenderUtil.truncate(targetHeldText, width - 12);
            RenderUtil.text(context, held, x + 6, y + 36, Palette.TEXT_DIM, shade);
        }
    }

    private void drawCooldown(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }
        ClientPreferences preferences = ClientPreferences.get();
        float cooldown = client.player.getAttackCooldownProgress(0.0F);
        int width = 60;
        int height = 18;
        int x = HudDraw.anchorX(preferences.widget("w_cooldown", 0.86D, 0.70D).x,
                width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(preferences.widget("w_cooldown", 0.86D, 0.70D).y,
                height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);
        RenderUtil.text(context, "ATK", x + 6, y + 5, Palette.TEXT_DIM, shadow.get());

        int color = cooldown >= 0.9F ? Palette.GOOD : Palette.WARN;

        int barX = x + 22;
        int barY = y + 7;
        int barW = width - 28;
        int barH = 4;
        context.fill(barX, barY, barX + barW, barY + barH,
                RenderUtil.alpha(Palette.GRAPHITE, 220));
        int filled = Math.max(0, Math.min(barW, Math.round(cooldown * barW)));
        if (filled > 0) {
            context.fill(barX, barY, barX + filled, barY + barH, color);
        }
    }

    private void drawDistance(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!(client.crosshairTarget instanceof EntityHitResult hit)) {
            return;
        }
        if (client.player == null) {
            return;
        }
        float distance = client.player.distanceTo(hit.getEntity());
        String text = String.format(java.util.Locale.ROOT, "%.1fm", distance);
        int width = Math.max(50, RenderUtil.width(text) + 16);
        int height = 16;
        ClientPreferences preferences = ClientPreferences.get();
        int x = HudDraw.anchorX(preferences.widget("w_distance", 0.86D, 0.75D).x,
                width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(preferences.widget("w_distance", 0.86D, 0.75D).y,
                height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);
        RenderUtil.text(context, text, x + 8, y + 4, Palette.TEXT, shadow.get());
    }

    private void drawCombo(DrawContext context) {
        if (comboCount == 0) {
            return;
        }
        ClientPreferences preferences = ClientPreferences.get();
        String text = comboText + " HIT" + (comboCount > 1 ? "S" : "");
        int width = Math.max(60, RenderUtil.width(text) + 20);
        int height = 20;
        int x = HudDraw.anchorX(preferences.widget("w_combo", 0.40D, 0.68D).x,
                width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(preferences.widget("w_combo", 0.40D, 0.68D).y,
                height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);
        RenderUtil.hairline(context, x + 2, y + height - 2, width - 4,
                Palette.ACCENT_FROM, Palette.ACCENT_B);

        int textWidth = RenderUtil.width(text);
        RenderUtil.text(context, text, x + (width - textWidth) / 2, y + 6,
                Palette.ACCENT_FROM, false);
    }

    private void drawPing(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getNetworkHandler() == null || client.player == null) {
            return;
        }
        PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        if (entry == null) {
            return;
        }
        int ping = entry.getLatency();
        String text = ping + "ms";
        int width = Math.max(60, RenderUtil.width(text) + 20);
        int height = 16;
        ClientPreferences preferences = ClientPreferences.get();
        int x = HudDraw.anchorX(preferences.widget("w_ping", 0.006D, 0.20D).x,
                width, context.getScaledWindowWidth());
        int y = HudDraw.anchorY(preferences.widget("w_ping", 0.006D, 0.20D).y,
                height, context.getScaledWindowHeight());

        RenderUtil.glass(context, x, y, width, height, 4);

        int color = ping < 80 ? Palette.GOOD : (ping < 150 ? Palette.WARN : Palette.BAD);
        context.fill(x + 4, y + 4, x + 6, y + 12, color);
        RenderUtil.text(context, text, x + 10, y + 4, Palette.TEXT, false);
    }

    private void drawInfoRow(DrawContext context, int x, int y, int width,
                             String label, String value, int valueColor) {
        RenderUtil.text(context, label, x + 6, y, Palette.TEXT_FAINT, false);
        RenderUtil.text(context, value, x + width - 6 - RenderUtil.width(value),
                y, valueColor, false);
    }
}