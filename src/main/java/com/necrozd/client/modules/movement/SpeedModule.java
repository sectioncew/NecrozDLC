package com.necrozd.client.modules.movement;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.Vec3d;

public final class SpeedModule extends Module {

    private final ModeSetting mode = add(new ModeSetting(
            "mode", "Mode", "Режим",
            "Speed boost method.",
            "Метод ускорения.",
            0, "Vanilla", "BHop", "Strafe", "Low Hop"));

    private final NumberSetting speed = add(new NumberSetting(
            "speed", "Speed", "Скорость",
            "Speed multiplier.",
            "Множитель скорости.",
            1.5, 0.5, 5.0, 0.1, false, "x"));

    private final BooleanSetting autoJump = add(new BooleanSetting(
            "auto_jump", "Auto Jump", "Автопрыжок",
            "Automatically jump for BHop mode.",
            "Автоматически прыгать для режима BHop.", true));

    private final BooleanSetting inAir = add(new BooleanSetting(
            "in_air", "In Air", "В воздухе",
            "Apply speed boost while airborne.",
            "Применять ускорение в воздухе.", true));

    private final BooleanSetting inWater = add(new BooleanSetting(
            "in_water", "In Water", "В воде",
            "Apply speed boost while in water.",
            "Применять ускорение в воде.", false));

    private final BooleanSetting autoSprint = add(new BooleanSetting(
            "auto_sprint", "Auto Sprint", "Автоспринт",
            "Automatically enable sprinting.",
            "Автоматически включать спринт.", true));

    private int jumpTicks = 0;

    public SpeedModule() {
        super("speed", "Speed", "Скорость",
                "Advanced movement speed boost.",
                "Продвинутое ускорение движения.",
                ModuleCategory.MOVEMENT, false);
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        ClientPlayerEntity player = client.player;

        if (!inWater.get() && player.isTouchingWater()) return;
        if (!inAir.get() && !player.isOnGround()) return;

        if (autoSprint.get()) {
            double forward = client.options.forwardKey.isPressed() ? 1.0 : 0.0;
            if (forward > 0 && !player.isSprinting() && !player.isSneaking()) {
                player.setSprinting(true);
            }
        }

        String modeValue = mode.get();
        double speedValue = speed.get();

        switch (modeValue) {
            case "Vanilla" -> applyVanillaSpeed(player, speedValue);
            case "BHop" -> applyBHop(player, speedValue);
            case "Strafe" -> applyStrafe(player, speedValue, client);
            case "Low Hop" -> applyLowHop(player, speedValue);
        }
    }

    private void applyVanillaSpeed(ClientPlayerEntity player, double speedValue) {
        Vec3d velocity = player.getVelocity();
        double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        double targetSpeed = 0.2873 * speedValue;

        if (player.hasStatusEffect(StatusEffects.SPEED)) {
            int amp = player.getStatusEffect(StatusEffects.SPEED).getAmplifier() + 1;
            targetSpeed *= 1.0 + 0.2 * amp;
        }

        if (horizontalSpeed < targetSpeed && horizontalSpeed > 0.001) {
            double scale = targetSpeed / horizontalSpeed;
            player.setVelocity(velocity.x * scale, velocity.y, velocity.z * scale);
        }
    }

    private void applyBHop(ClientPlayerEntity player, double speedValue) {
        if (player.isOnGround() && autoJump.get()) {
            jumpTicks++;
            if (jumpTicks >= 3) {
                player.jump();
                jumpTicks = 0;
            }
        }
        applyVanillaSpeed(player, speedValue * 1.1);
    }

    private void applyStrafe(ClientPlayerEntity player, double speedValue, MinecraftClient client) {
        double forward = client.options.forwardKey.isPressed() ? 1.0 : 0.0;
        double strafe = (client.options.leftKey.isPressed() ? 1.0 : 0.0)
                - (client.options.rightKey.isPressed() ? 1.0 : 0.0);

        if (forward == 0 && strafe == 0) return;

        float yaw = player.getYaw();
        double radians = Math.toRadians(yaw);

        double spd = 0.2873 * speedValue;
        double mx = -Math.sin(radians) * spd;
        double mz = Math.cos(radians) * spd;

        if (strafe != 0) {
            double strafeRadians = Math.toRadians(yaw + (strafe > 0 ? -90 : 90));
            mx += -Math.sin(strafeRadians) * spd * 0.5;
            mz += Math.cos(strafeRadians) * spd * 0.5;
        }

        Vec3d velocity = player.getVelocity();
        player.setVelocity(mx, velocity.y, mz);
    }

    private void applyLowHop(ClientPlayerEntity player, double speedValue) {
        if (player.isOnGround() && autoJump.get()) {
            player.jump();
            player.setVelocity(player.getVelocity().x, 0.2, player.getVelocity().z);
        }

        if (!player.isOnGround()) {
            Vec3d velocity = player.getVelocity();
            if (velocity.y > 0.1) {
                player.setVelocity(velocity.x, velocity.y * 0.7, velocity.z);
            }
        }

        applyVanillaSpeed(player, speedValue);
    }

    @Override
    protected void onDisable() {
        jumpTicks = 0;
    }

    public String getDisplayInfo() {
        return mode.get();
    }
}