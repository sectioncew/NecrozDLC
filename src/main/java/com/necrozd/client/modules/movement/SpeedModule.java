package com.necrozd.client.modules.movement;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

/**
 * Increases horizontal movement speed using vanilla-compatible velocity boosting.
 *
 * LIMITATIONS:
 * - Singleplayer and vanilla/fabric/quilt servers only.
 * - Uses only vanilla movement mechanics (no custom packets).
 * - Server-side speed checks on anticheat servers will flag this.
 */
public final class SpeedModule extends Module {

    private final ModeSetting mode = add(new ModeSetting(
            "mode", "Mode", "Режим",
            "Speed boost method: Vanilla sprint multiplier or custom multiplier.",
            "Метод ускорения: ванильный спринт или кастомный множитель.",
            0, "Vanilla", "Custom", "Strafe"));

    private final NumberSetting multiplier = add(NumberSetting.ofDouble(
            "multiplier", "Multiplier", "Множитель",
            "Custom speed multiplier (1.0 = vanilla, 1.3 = 30% faster).",
            "Кастомный множитель скорости (1.0 = ваниль, 1.3 = на 30% быстрее).",
            1.3, 1.0, 3.0, 0.05, "x"));

    private final BooleanSetting autoSprint = add(new BooleanSetting(
            "auto_sprint", "Auto sprint", "Автоспринт",
            "Forces sprint state while moving forward.",
            "Принудительно включает спринт при движении вперёд.", true));

    private final BooleanSetting inAir = add(new BooleanSetting(
            "in_air", "Work in air", "Работать в воздухе",
            "Apply speed boost while jumping or falling.",
            "Применять ускорение в прыжках и падении.", true));

    public SpeedModule() {
        super("speed", "Speed", "Скорость",
                "Increases horizontal movement speed using vanilla mechanics.",
                "Увеличивает горизонтальную скорость через ванильные механики.",
                ModuleCategory.MOVEMENT, false);
    }

    @Override
    protected void onEnable() {
        if (!isAllowedEnvironment()) {
            setEnabled(false);
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.player != null) {
                client.player.sendMessage(
                        Text.literal("§c[NECROZDLC] Speed disabled: server not allowed"), false);
            }
        }
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        ClientPlayerEntity player = client.player;

        if (!isAllowedEnvironment()) {
            setEnabled(false);
            player.sendMessage(
                    Text.literal("§c[NECROZDLC] Speed disabled: server not allowed"), false);
            return;
        }

        // Only boost when moving.
        double forward = client.options.forwardKey.isPressed() ? 1.0D : 0.0D;
        double strafe = (client.options.leftKey.isPressed() ? 1.0D : 0.0D)
                - (client.options.rightKey.isPressed() ? 1.0D : 0.0D);
        if (forward == 0.0D && strafe == 0.0D) return;
        if (!inAir.get() && !player.isOnGround()) return;

        // Auto sprint.
        if (autoSprint.get() && forward > 0.0D && !player.isSprinting()
                && !player.isSneaking() && player.getHungerManager().getFoodLevel() > 6) {
            player.setSprinting(true);
        }

        Vec3d velocity = player.getVelocity();
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);

        switch (mode.get()) {
            case "Custom" -> {
                double targetSpeed = 0.2873D * multiplier.get();
                if (player.hasStatusEffect(StatusEffects.SPEED)) {
                    int amp = player.getStatusEffect(StatusEffects.SPEED).getAmplifier() + 1;
                    targetSpeed *= 1.0D + 0.2D * amp;
                }
                if (horizontalSpeed < targetSpeed) {
                    // Scale horizontal velocity to target.
                    double scale = targetSpeed / Math.max(0.0001D, horizontalSpeed);
                    player.setVelocity(velocity.x * scale, velocity.y, velocity.z * scale);
                }
            }
            case "Strafe" -> {
                // Strafe mode: allow diagonal movement without slowdown.
                double yaw = Math.toRadians(player.getYaw());
                double speed = 0.2873D * multiplier.get();
                if (player.hasStatusEffect(StatusEffects.SPEED)) {
                    int amp = player.getStatusEffect(StatusEffects.SPEED).getAmplifier() + 1;
                    speed *= 1.0D + 0.2D * amp;
                }
                if (forward != 0.0D || strafe != 0.0D) {
                    double angle = Math.atan2(strafe, forward);
                    double sin = Math.sin(yaw + angle);
                    double cos = Math.cos(yaw + angle);
                    player.setVelocity(-sin * speed, velocity.y, cos * speed);
                }
            }
            default -> {
                // Vanilla: just sprint.
            }
        }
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