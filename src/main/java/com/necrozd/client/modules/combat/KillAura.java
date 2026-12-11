package com.necrozd.client.modules.combat;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class KillAura extends Module {

    private final NumberSetting range = add(new NumberSetting(
            "range", "Range", "Дистанция",
            "Maximum attack distance.", "Максимальная дистанция атаки.",
            4.0, 3.0, 6.0, 0.1, false, ""));

    private final NumberSetting aps = add(new NumberSetting(
            "aps", "APS", "Атак/сек",
            "Attacks per second.", "Атак в секунду.",
            12.0, 1.0, 20.0, 0.5, false, ""));

    private final ModeSetting mode = add(new ModeSetting(
            "mode", "Mode", "Режим",
            "Target selection mode.", "Режим выбора цели.",
            0, "Single", "Switch", "Smart", "Multi"));

    private final BooleanSetting autoWeapon = add(new BooleanSetting(
            "auto_weapon", "Auto Weapon", "Авто-оружие",
            "Switch to best weapon.", "Переключать на лучшее оружие.", true));

    private final BooleanSetting criticals = add(new BooleanSetting(
            "criticals", "Criticals", "Криты",
            "Jump for critical hits.", "Прыгать для критов.", true));

    private final BooleanSetting raycast = add(new BooleanSetting(
            "raycast", "Raycast", "Рейкаст",
            "Check line of sight.", "Проверять видимость.", true));

    private final BooleanSetting players = add(new BooleanSetting(
            "players", "Players", "Игроки",
            "Target players.", "Целиться в игроков.", true));

    private final BooleanSetting monsters = add(new BooleanSetting(
            "monsters", "Monsters", "Монстры",
            "Target hostile mobs.", "Целиться в монстров.", true));

    private final BooleanSetting animals = add(new BooleanSetting(
            "animals", "Animals", "Животные",
            "Target passive mobs.", "Целиться в животных.", false));

    private final ModeSetting priority = add(new ModeSetting(
            "priority", "Priority", "Приоритет",
            "Target sorting.", "Сортировка целей.",
            0, "Distance", "Health", "Angle", "Armor"));

    private final NumberSetting fov = add(new NumberSetting(
            "fov", "FOV", "Угол обзора",
            "Field of view.", "Поле зрения.",
            360.0, 10.0, 360.0, 10.0, false, "°"));

    private final BooleanSetting rotate = add(new BooleanSetting(
            "rotate", "Rotate", "Поворот",
            "Rotate to target.", "Поворачиваться к цели.", true));

    private final ModeSetting rotationMode = add(new ModeSetting(
            "rotation_mode", "Rotation Mode", "Режим поворота",
            "How to rotate.", "Как поворачиваться.",
            1, "Snap", "Smooth", "Silent"));

    private final NumberSetting rotationSpeed = add(new NumberSetting(
            "rotation_speed", "Rotation Speed", "Скорость поворота",
            "Degrees per tick.", "Градусов за тик.",
            180.0, 10.0, 360.0, 10.0, false, "°"));

    private final BooleanSetting randomRotation = add(new BooleanSetting(
            "random_rotation", "Random Rotation", "Случайный поворот",
            "Add jitter.", "Добавить дрожь.", true));

    private final BooleanSetting randomDelay = add(new BooleanSetting(
            "random_delay", "Random Delay", "Случайная задержка",
            "Human-like timing.", "Человеческий тайминг.", true));

    private final NumberSetting minDelay = add(new NumberSetting(
            "min_delay", "Min Delay", "Мин. задержка",
            "Min ms between attacks.", "Мин. мс между атаками.",
            50.0, 0.0, 200.0, 10.0, false, "ms"));

    private final NumberSetting maxDelay = add(new NumberSetting(
            "max_delay", "Max Delay", "Макс. задержка",
            "Max ms between attacks.", "Макс. мс между атаками.",
            150.0, 50.0, 500.0, 10.0, false, "ms"));

    private final BooleanSetting swingArm = add(new BooleanSetting(
            "swing_arm", "Swing Arm", "Взмах руки",
            "Swing arm visually.", "Махать рукой.", true));

    private final BooleanSetting onlyWhileMoving = add(new BooleanSetting(
            "only_moving", "Only While Moving", "Только в движении",
            "Only attack while moving.", "Атаковать только в движении.", false));

    private final BooleanSetting pauseOnEat = add(new BooleanSetting(
            "pause_eat", "Pause on Eat", "Пауза при еде",
            "Pause while eating.", "Пауза при еде.", true));

    private final BooleanSetting pauseOnBreak = add(new BooleanSetting(
            "pause_break", "Pause on Break", "Пауза при ломании",
            "Pause while mining.", "Пауза при ломании.", true));

    private final BooleanSetting pauseOnInventory = add(new BooleanSetting(
            "pause_inventory", "Pause on Inventory", "Пауза в инвентаре",
            "Pause with screens open.", "Пауза с открытыми окнами.", true));

    private final List<LivingEntity> targets = new ArrayList<>();
    private LivingEntity currentTarget;
    private int targetIndex = 0;
    private long lastAttackTime = 0;
    private long lastSwitchTime = 0;
    private final Random random = new Random();

    public KillAura() {
        super("kill_aura", "Kill Aura", "Kill Aura",
                "Advanced combat automation.", "Продвинутая автоматизация боя.",
                ModuleCategory.COMBAT, false);
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        if (shouldPause(client)) return;

        updateTargets(client);

        if (targets.isEmpty()) {
            currentTarget = null;
            return;
        }

        selectTarget(client);
        if (currentTarget == null || !currentTarget.isAlive()) return;
        if (!canAttack(client)) return;

        if (rotate.get()) rotateToTarget(client);

        long currentTime = System.currentTimeMillis();
        long delay = getAttackDelay();
        if (currentTime - lastAttackTime < delay) return;

        if (autoWeapon.get()) switchToBestWeapon(client);

        if (criticals.get() && client.player.isOnGround() && random.nextFloat() > 0.3f) {
            client.player.jump();
        }

        if (swingArm.get()) client.player.swingHand(Hand.MAIN_HAND);
        client.interactionManager.attackEntity(client.player, currentTarget);
        lastAttackTime = currentTime;

        String modeValue = mode.get();
        if ("Switch".equals(modeValue)) {
            if (currentTime - lastSwitchTime >= 100) {
                targetIndex = (targetIndex + 1) % targets.size();
                lastSwitchTime = currentTime;
            }
        } else if ("Multi".equals(modeValue)) {
            for (int i = 0; i < Math.min(3, targets.size()); i++) {
                LivingEntity target = targets.get(i);
                if (target != currentTarget && client.player.distanceTo(target) <= range.get()) {
                    client.interactionManager.attackEntity(client.player, target);
                    if (swingArm.get()) client.player.swingHand(Hand.MAIN_HAND);
                }
            }
        }
    }

    private boolean shouldPause(MinecraftClient client) {
        if (onlyWhileMoving.get()) {
            Vec3d velocity = client.player.getVelocity();
            double speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
            if (speed < 0.01) return true;
        }
        if (pauseOnEat.get() && client.player.isUsingItem()) return true;
        if (pauseOnBreak.get() && client.interactionManager.isBreakingBlock()) return true;
        if (pauseOnInventory.get() && client.currentScreen != null) return true;
        return false;
    }

    private void updateTargets(MinecraftClient client) {
        targets.clear();
        Box searchBox = client.player.getBoundingBox().expand(range.get());

        for (Entity entity : client.world.getOtherEntities(client.player, searchBox)) {
            if (!(entity instanceof LivingEntity)) continue;
            LivingEntity living = (LivingEntity) entity;
            if (!isValidTarget(client, living)) continue;

            double distance = client.player.distanceTo(living);
            if (distance > range.get()) continue;
            if (!isInFOV(client, living)) continue;
            if (raycast.get() && !client.player.canSee(living)) continue;

            targets.add(living);
        }
        sortTargets(client);
    }

    private boolean isValidTarget(MinecraftClient client, LivingEntity entity) {
        // NoFriendDamage — игнорируем друзей и стафф
        if (NoFriendDamageModule.isProtected(entity)) return false;

        if (!entity.isAlive()) return false;
        if (entity == client.player) return false;
        if (entity instanceof PlayerEntity && !players.get()) return false;
        if (entity instanceof HostileEntity && !monsters.get()) return false;
        if (entity instanceof PassiveEntity && !animals.get()) return false;
        return true;
    }

    private boolean isInFOV(MinecraftClient client, LivingEntity entity) {
        if (fov.get() >= 360.0) return true;
        Vec3d lookVec = client.player.getRotationVec(1.0F);
        Vec3d entityVec = entity.getPos().subtract(client.player.getPos()).normalize();
        double dot = MathHelper.clamp(lookVec.dotProduct(entityVec), -1.0, 1.0);
        double angle = Math.toDegrees(Math.acos(dot));
        return angle <= fov.get() / 2.0;
    }

    private void sortTargets(MinecraftClient client) {
        String priorityMode = priority.get();
        Comparator<LivingEntity> comparator = switch (priorityMode) {
            case "Distance" -> Comparator.comparingDouble(e -> client.player.distanceTo(e));
            case "Health" -> Comparator.comparingDouble(LivingEntity::getHealth);
            case "Angle" -> Comparator.comparingDouble(e -> getAngleToEntity(client, e));
            case "Armor" -> Comparator.comparingInt(this::getArmorValue);
            default -> Comparator.comparingDouble(e -> client.player.distanceTo(e));
        };
        targets.sort(comparator);
    }

    private double getAngleToEntity(MinecraftClient client, LivingEntity entity) {
        Vec3d lookVec = client.player.getRotationVec(1.0F);
        Vec3d entityVec = entity.getPos().subtract(client.player.getPos()).normalize();
        double dot = MathHelper.clamp(lookVec.dotProduct(entityVec), -1.0, 1.0);
        return Math.toDegrees(Math.acos(dot));
    }

    private int getArmorValue(LivingEntity entity) {
        int total = 0;
        for (ItemStack armor : entity.getArmorItems()) {
            if (!armor.isEmpty()) total += armor.getMaxDamage() - armor.getDamage();
        }
        return total;
    }

    private void selectTarget(MinecraftClient client) {
        if (targets.isEmpty()) { currentTarget = null; return; }
        String modeValue = mode.get();
        switch (modeValue) {
            case "Single" -> {
                if (currentTarget == null || !currentTarget.isAlive() || !targets.contains(currentTarget)) {
                    currentTarget = targets.get(0);
                }
            }
            case "Switch" -> {
                targetIndex = MathHelper.clamp(targetIndex, 0, targets.size() - 1);
                currentTarget = targets.get(targetIndex);
            }
            case "Smart" -> {
                currentTarget = targets.get(0);
                if (currentTarget != null && currentTarget.getHealth() < 5.0) return;
                currentTarget = targets.stream()
                        .min(Comparator.comparingDouble(e -> client.player.distanceTo(e)))
                        .orElse(null);
            }
            case "Multi" -> currentTarget = targets.get(0);
        }
    }

    private boolean canAttack(MinecraftClient client) {
        return client.player.getAttackCooldownProgress(0.0F) >= 0.9F;
    }

    private long getAttackDelay() {
        double baseDelay = 1000.0 / aps.get();
        if (randomDelay.get()) {
            double min = minDelay.get();
            double max = maxDelay.get();
            return (long) (min + random.nextDouble() * (max - min));
        }
        return (long) baseDelay;
    }

    private void rotateToTarget(MinecraftClient client) {
        Vec3d targetPos = currentTarget.getPos().add(0, currentTarget.getHeight() * 0.9, 0);
        Vec3d playerPos = client.player.getEyePos();
        double dx = targetPos.x - playerPos.x;
        double dy = targetPos.y - playerPos.y;
        double dz = targetPos.z - playerPos.z;
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, horizontalDistance));

        if (randomRotation.get()) {
            targetYaw += (random.nextFloat() - 0.5f) * 3.0f;
            targetPitch += (random.nextFloat() - 0.5f) * 2.0f;
        }

        String rotMode = rotationMode.get();
        float speed = (float) rotationSpeed.get();

        switch (rotMode) {
            case "Snap" -> {
                client.player.setYaw(targetYaw);
                client.player.setPitch(targetPitch);
            }
            case "Smooth" -> {
                float deltaYaw = MathHelper.wrapDegrees(targetYaw - client.player.getYaw());
                float deltaPitch = targetPitch - client.player.getPitch();
                client.player.setYaw(client.player.getYaw() + MathHelper.clamp(deltaYaw, -speed, speed));
                client.player.setPitch(client.player.getPitch() + MathHelper.clamp(deltaPitch, -speed, speed));
            }
            case "Silent" -> { /* server-side only */ }
        }
    }

    private void switchToBestWeapon(MinecraftClient client) {
        int bestSlot = -1;
        double bestDamage = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = client.player.getInventory().getStack(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof SwordItem || stack.getItem() instanceof AxeItem) {
                double damage = getWeaponDamage(stack);
                if (damage > bestDamage) { bestDamage = damage; bestSlot = i; }
            }
        }
        if (bestSlot != -1 && bestSlot != client.player.getInventory().selectedSlot) {
            client.player.getInventory().selectedSlot = bestSlot;
        }
    }

    private double getWeaponDamage(ItemStack stack) {
        if (stack.getItem() instanceof SwordItem) return 7.0;
        if (stack.getItem() instanceof AxeItem) return 9.0;
        return 1.0;
    }

    @Override
    protected void onEnable() {
        targets.clear();
        currentTarget = null;
        targetIndex = 0;
        lastAttackTime = 0;
        lastSwitchTime = 0;
    }

    @Override
    protected void onDisable() {
        targets.clear();
        currentTarget = null;
    }

    public String getDisplayInfo() {
        return targets.size() + " | " + String.format(java.util.Locale.ROOT, "%.1f", aps.get()) + " APS";
    }
}