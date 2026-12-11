package com.necrozd.client.modules.combat;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import java.util.Random;

public final class TriggerBotModule extends Module {

    private final NumberSetting cps = add(new NumberSetting(
            "cps", "CPS", "Ударов/сек",
            "Max clicks per second.", "Макс. ударов в секунду.",
            12.0, 1.0, 20.0, 0.5, false, ""));

    private final NumberSetting range = add(new NumberSetting(
            "range", "Range", "Дистанция",
            "Max attack distance.", "Макс. дистанция атаки.",
            4.0, 1.0, 6.0, 0.1, false, "m"));

    private final BooleanSetting players = add(new BooleanSetting(
            "players", "Attack Players", "Игроки",
            "Attack players.", "Атаковать игроков.", false));

    private final BooleanSetting monsters = add(new BooleanSetting(
            "monsters", "Attack Monsters", "Монстры",
            "Attack hostile mobs.", "Атаковать монстров.", true));

    private final BooleanSetting animals = add(new BooleanSetting(
            "animals", "Attack Animals", "Животные",
            "Attack passive mobs.", "Атаковать животных.", false));

    private final BooleanSetting requireCooldown = add(new BooleanSetting(
            "cooldown", "Respect Cooldown", "Учитывать кулдаун",
            "Only attack when cooldown ready.", "Атаковать только при готовом кулдауне.", true));

    private final BooleanSetting randomDelay = add(new BooleanSetting(
            "random_delay", "Random Delay", "Случайная задержка",
            "Add human-like timing.", "Человеческий тайминг.", true));

    private final Random random = new Random();
    private long lastAttackTime = 0;

    public TriggerBotModule() {
        super("trigger_bot", "Trigger Bot", "Триггер Бот",
                "Auto-attack when looking at target.", "Авто-атака при взгляде на цель.",
                ModuleCategory.COMBAT, false);
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null || client.interactionManager == null) return;

        if (!(client.crosshairTarget instanceof EntityHitResult hit)) return;
        Entity target = hit.getEntity();
        if (!(target instanceof LivingEntity living)) return;
        if (!living.isAlive()) return;

        // NoFriendDamage — игнорируем друзей и стафф
        if (NoFriendDamageModule.isProtected(target)) return;

        double dist = client.player.distanceTo(target);
        if (dist > range.get()) return;
        if (!isValidTarget(target)) return;

        if (requireCooldown.get() && client.player.getAttackCooldownProgress(0.0F) < 0.95F) return;

        long now = System.currentTimeMillis();
        long minDelay;
        if (randomDelay.get()) {
            double baseCps = cps.get();
            minDelay = (long) (1000.0 / baseCps);
            minDelay += (long) (random.nextGaussian() * 30.0);
            minDelay = Math.max(50L, minDelay);
        } else {
            minDelay = (long) (1000.0 / cps.get());
        }
        if (now - lastAttackTime < minDelay) return;

        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        lastAttackTime = now;
    }

    private boolean isValidTarget(Entity entity) {
        if (entity instanceof PlayerEntity) return players.get();
        if (entity instanceof HostileEntity) return monsters.get();
        if (entity instanceof PassiveEntity) return animals.get();
        return false;
    }
}