package com.necrozd.client.modules.movement;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/**
 * Reduces or cancels knockback from attacks and explosions.
 *
 * LIMITATIONS:
 * - Singleplayer and vanilla/fabric/quilt servers only.
 * - Only modifies client-side velocity; server-authoritative knockback will still apply.
 * - Does not bypass anticheat velocity checks.
 */
public final class VelocityModule extends Module {

    public static volatile boolean velocityEnabled = false;
    public static volatile double horizontalPercent = 0.0D;
    public static volatile double verticalPercent = 0.0D;
    public static volatile boolean cancelExplosions = false;

    private final NumberSetting horizontal = add(NumberSetting.ofInt(
            "horizontal", "Horizontal", "Горизонталь",
            "Horizontal knockback percentage (0% = full cancel, 100% = vanilla).",
            "Процент горизонтального отбрасывания (0% = полное отмена, 100% = ваниль).",
            0, 0, 100, "%"));

    private final NumberSetting vertical = add(NumberSetting.ofInt(
            "vertical", "Vertical", "Вертикаль",
            "Vertical knockback percentage (0% = full cancel, 100% = vanilla).",
            "Процент вертикального отбрасывания (0% = полное отмена, 100% = ваниль).",
            0, 0, 100, "%"));

    private final BooleanSetting explosions = add(new BooleanSetting(
            "explosions", "Cancel explosions", "Отмена взрывов",
            "Also cancel velocity from explosions.",
            "Также отменять отбрасывание от взрывов.", true));

    public VelocityModule() {
        super("velocity", "Velocity", "Отдача",
                "Reduces or cancels knockback from attacks and explosions.",
                "Уменьшает или отменяет отбрасывание от атак и взрывов.",
                ModuleCategory.MOVEMENT, false);
    }

    @Override
    protected void onEnable() {
        if (!isAllowedEnvironment()) {
            setEnabled(false);
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.player != null) {
                client.player.sendMessage(
                        Text.literal("§c[NECROZDLC] Velocity disabled: server not allowed"), false);
            }
            return;
        }
        sync();
    }

    @Override
    protected void onDisable() {
        velocityEnabled = false;
    }

    @Override
    public void onShutdown() {
        velocityEnabled = false;
    }

    private void sync() {
        velocityEnabled = true;
        horizontalPercent = horizontal.getInt() / 100.0D;
        verticalPercent = vertical.getInt() / 100.0D;
        cancelExplosions = explosions.get();
    }

    private boolean isAllowedEnvironment() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return false;
        if (client.isInSingleplayer()) return true;
        if (client.getNetworkHandler() != null && client.getNetworkHandler().getServerInfo() != null) {
            String brand = client.getNetworkHandler().getServerInfo().version.getString();
            if (brand != null) {
                String b = brand.toLowerCase();
                return b.contains("vanilla") || b.contains("fabric")
                        || b.contains("quilt") || b.contains("1.");
            }
        }
        return false;
    }
}