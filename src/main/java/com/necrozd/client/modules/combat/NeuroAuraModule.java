package com.necrozd.client.modules.combat;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class NeuroAuraModule extends Module {

    private final NumberSetting range = add(new NumberSetting(
            "range", "Range", "Дистанция",
            "Maximum attack distance.", "Максимальная дистанция атаки.",
            4.0, 3.0, 6.0, 0.1, false, ""));

    private final NumberSetting cps = add(new NumberSetting(
            "cps", "CPS", "Ударов/сек",
            "Clicks per second.", "Ударов в секунду.",
            8.0, 1.0, 20.0, 0.5, false, ""));

    private final NumberSetting accuracy = add(new NumberSetting(
            "accuracy", "Accuracy", "Точность",
            "Hit accuracy percentage.", "Процент точности.",
            92.0, 50.0, 100.0, 1.0, false, "%"));

    private final ModeSetting priority = add(new ModeSetting(
            "priority", "Priority", "Приоритет",
            "Target selection priority.", "Приоритет выбора цели.",
            0, "Distance", "Health", "Angle"));

    private final BooleanSetting players = add(new BooleanSetting(
            "players", "Target Players", "Игроки",
            "Attack players.", "Атаковать игроков.", false));

    private final BooleanSetting monsters = add(new BooleanSetting(
            "monsters", "Target Monsters", "Монстры",
            "Attack hostile mobs.", "Атаковать монстров.", true));

    private final BooleanSetting animals = add(new BooleanSetting(
            "animals", "Target Animals", "Животные",
            "Attack passive mobs.", "Атаковать животных.", false));

    private final BooleanSetting autoWeapon = add(new BooleanSetting(
            "auto_weapon", "Auto Weapon", "Авто-оружие",
            "Switch to best weapon.", "Переключать на лучшее оружие.", true));

    private final BooleanSetting randomDelay = add(new BooleanSetting(
            "random_delay", "Random Delay", "Случайная задержка",
            "Add timing jitter.", "Добавить разброс тайминга.", true));

    private final Random random = new Random();
    private long lastAttackTime;
    private long nextAttackDelay;
    private Entity currentTarget;

    public NeuroAuraModule() {
        super("neuro_aura", "Neuro Aura", "Нейро Аура",
                "Human-like combat automation.", "Автоматизация боя с человеческим поведением.",
                ModuleCategory.COMBAT, false);
    }

    @Override
    protected void onEnable() {
        if (!isAllowedEnvironment()) {
            setEnabled(false);
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.player != null) {
                client.player.sendMessage(
                        Text.literal("§c[NECROZDLC] Neuro Aura disabled: server not allowed"), false);
            }
            return;
        }
        lastAttackTime = 0;
        nextAttackDelay = 0;
        currentTarget = null;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;

        if (!isAllowedEnvironment()) {
            setEnabled(false);
            client.player.sendMessage(
                    Text.literal("§c[NECROZDLC] Neuro Aura disabled: server not allowed"), false);
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastAttackTime < nextAttackDelay) return;

        Entity target = findTarget(client);
        if (target == null) { currentTarget = null; return; }
        currentTarget = target;

        if (random.nextDouble() * 100.0 > accuracy.get()) {
            client.player.swingHand(Hand.MAIN_HAND);
            lastAttackTime = now;
            nextAttackDelay = calculateNextDelay();
            return;
        }

        if (autoWeapon.get()) switchToBestWeapon(client);

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        lastAttackTime = now;
        nextAttackDelay = calculateNextDelay();
    }

    private boolean isAllowedEnvironment() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return false;
        if (client.isInSingleplayer()) return true;
        if (client.getNetworkHandler() != null && client.getNetworkHandler().getServerInfo() != null) {
            String brand = client.getNetworkHandler().getServerInfo().version.getString();
            if (brand != null) {
                String lowerBrand = brand.toLowerCase();
                return lowerBrand.contains("vanilla") || lowerBrand.contains("fabric")
                        || lowerBrand.contains("quilt") || lowerBrand.contains("1.");
            }
        }
        return false;
    }

    private Entity findTarget(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null) return null;
        double maxRange = range.get();

        List<Entity> entities = new ArrayList<>();
        for (Entity e : client.world.getOtherEntities(player, player.getBoundingBox().expand(maxRange))) {
            if (e == null || e == player) continue;
            if (!(e instanceof LivingEntity)) continue;
            if (!e.isAlive()) continue;
            if (player.squaredDistanceTo(e) > maxRange * maxRange) continue;
            if (!isValidTarget(e)) continue;
            entities.add(e);
        }

        if (entities.isEmpty()) return null;

        Comparator<Entity> comparator = switch (priority.get()) {
            case "Distance" -> Comparator.comparingDouble(e -> e.squaredDistanceTo(player));
            case "Health" -> Comparator.comparingDouble(e -> ((LivingEntity) e).getHealth());
            case "Angle" -> Comparator.comparingDouble(e -> {
                double dx = e.getX() - player.getX();
                double dz = e.getZ() - player.getZ();
                return Math.abs(Math.atan2(dz, dx) - Math.toRadians(player.getYaw()));
            });
            default -> Comparator.comparingDouble(e -> e.squaredDistanceTo(player));
        };

        Entity best = null;
        for (Entity e : entities) {
            if (best == null || comparator.compare(e, best) < 0) best = e;
        }
        return best;
    }

    private boolean isValidTarget(Entity entity) {
        // NoFriendDamage — игнорируем друзей и стафф
        if (NoFriendDamageModule.isProtected(entity)) return false;

        if (entity instanceof PlayerEntity) return players.get();
        if (entity instanceof HostileEntity) return monsters.get();
        if (entity instanceof PassiveEntity) return animals.get();
        return false;
    }

    private long calculateNextDelay() {
        double baseCps = cps.get();
        double variation = baseCps * 0.2;
        double actualCps = baseCps + (random.nextDouble() * 2 - 1) * variation;
        actualCps = Math.max(1.0, Math.min(20.0, actualCps));
        long baseDelay = (long) (1000.0 / actualCps);
        long jitter = randomDelay.get() ? (long) ((random.nextDouble() * 2 - 1) * 50) : 0;
        return Math.max(50, baseDelay + jitter);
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
}