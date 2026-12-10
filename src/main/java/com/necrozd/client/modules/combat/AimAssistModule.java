package com.necrozd.client.modules.combat;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.Random;

/**
 * Smoothly rotates the player's view towards the nearest valid target.
 *
 * LIMITATIONS:
 * - Singleplayer and vanilla/fabric/quilt servers only.
 * - Does not bypass server-side rotation checks.
 * - Only rotates within configured FOV cone.
 */
public final class AimAssistModule extends Module {

    private final NumberSetting range = add(NumberSetting.ofDouble(
            "range", "Range", "Дистанция",
            "Maximum distance to target in blocks.",
            "Максимальная дистанция до цели в блоках.",
            4.5, 1.0, 8.0, 0.1, "m"));

    private final NumberSetting fov = add(NumberSetting.ofDouble(
            "fov", "FOV", "Угол обзора",
            "Maximum angle from crosshair to start aiming.",
            "Максимальный угол от прицела для начала наведения.",
            60.0, 10.0, 180.0, 5.0, "°"));

    private final NumberSetting speed = add(NumberSetting.ofDouble(
            "speed", "Speed", "Скорость",
            "Rotation speed (higher = snappier, lower = smoother).",
            "Скорость поворота (больше = резче, меньше = плавнее).",
            8.0, 1.0, 30.0, 0.5, ""));

    private final BooleanSetting players = add(new BooleanSetting(
            "players", "Target players", "Целиться в игроков",
            "Include player entities as targets.",
            "Включать игроков в список целей.", false));

    private final BooleanSetting monsters = add(new BooleanSetting(
            "monsters", "Target monsters", "Целиться в монстров",
            "Include hostile mobs as targets.",
            "Включать враждебных мобов в список целей.", true));

    private final BooleanSetting visibility = add(new BooleanSetting(
            "visibility", "Require line of sight", "Требовать видимость",
            "Only aim at targets with clear line of sight.",
            "Целиться только в цели с чистой видимостью.", true));

    private final BooleanSetting randomness = add(new BooleanSetting(
            "randomness", "Human-like jitter", "Человеческая дрожь",
            "Add small random offset to look less bot-like.",
            "Добавлять небольшую случайную дрожь для менее ботового вида.", true));

    private final Random random = new Random();

    public AimAssistModule() {
        super("aim_assist", "Aim Assist", "Аим ассист",
                "Smoothly rotates view towards valid targets. Singleplayer/vanilla only.",
                "Плавно поворачивает взгляд к валидным целям. Только singleplayer/vanilla.",
                ModuleCategory.COMBAT, false);
    }

    @Override
    protected void onEnable() {
        if (!isAllowedEnvironment()) {
            setEnabled(false);
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.player != null) {
                client.player.sendMessage(
                        Text.literal("§c[NECROZDLC] Aim Assist disabled: server not allowed"), false);
            }
        }
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (!isAllowedEnvironment()) {
            setEnabled(false);
            client.player.sendMessage(
                    Text.literal("§c[NECROZDLC] Aim Assist disabled: server not allowed"), false);
            return;
        }

        Entity target = findBestTarget(client);
        if (target == null) return;

        // Calculate desired yaw and pitch to target's eye position.
        double dx = target.getX() - client.player.getX();
        double dy = (target.getY() + target.getHeight() * 0.85D)
                - (client.player.getY() + client.player.getStandingEyeHeight());
        double dz = target.getZ() - client.player.getZ();
        double horizontalDist = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontalDist));

        // Smooth rotation.
        float currentYaw = client.player.getYaw();
        float currentPitch = client.player.getPitch();
        float yawDiff = MathHelper.wrapDegrees(targetYaw - currentYaw);
        float pitchDiff = targetPitch - currentPitch;

        float yawSpeed = (float) (speed.get() * 0.5F);
        float pitchSpeed = (float) (speed.get() * 0.3F);

        if (randomness.get()) {
            yawSpeed += (random.nextFloat() - 0.5F) * 2.0F;
            pitchSpeed += (random.nextFloat() - 0.5F) * 1.5F;
        }

        float newYaw = currentYaw + clamp(yawDiff, -yawSpeed, yawSpeed);
        float newPitch = currentPitch + clamp(pitchDiff, -pitchSpeed, pitchSpeed);
        newPitch = MathHelper.clamp(newPitch, -90.0F, 90.0F);

        client.player.setYaw(newYaw);
        client.player.setPitch(newPitch);
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private Entity findBestTarget(MinecraftClient client) {
        Entity best = null;
        double bestScore = Double.MAX_VALUE;
        double maxRange = range.get();
        double maxFov = fov.get();

        for (Entity entity : client.world.getEntities()) {
            if (entity == null) continue;
            if (entity == client.player) continue;
            if (!(entity instanceof LivingEntity)) continue;
            if (!entity.isAlive()) continue;

            double dist = client.player.distanceTo(entity);
            if (dist > maxRange) continue;

            if (!isValidTarget(entity)) continue;

            // Check FOV cone.
            double dx = entity.getX() - client.player.getX();
            double dz = entity.getZ() - client.player.getZ();
            double angleToEntity = Math.toDegrees(Math.atan2(dz, dx)) - 90.0D;
            double yawDiff = Math.abs(MathHelper.wrapDegrees((float) (angleToEntity - client.player.getYaw())));
            if (yawDiff > maxFov) continue;

            // Line of sight check.
            if (visibility.get() && !client.player.canSee(entity)) continue;

            // Score: prefer closer targets with smaller angle.
            double score = dist + yawDiff * 0.1D;
            if (score < bestScore) {
                bestScore = score;
                best = entity;
            }
        }
        return best;
    }

    private boolean isValidTarget(Entity entity) {
        if (entity instanceof PlayerEntity) return players.get();
        if (entity instanceof HostileEntity) return monsters.get();
        return false;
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