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
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import java.util.Random;

/**
 * Automatically attacks the entity the player is looking at.
 *
 * LIMITATIONS:
 * - Singleplayer and vanilla/fabric/quilt servers only.
 * - Respects the vanilla attack cooldown to avoid obvious bot behavior.
 * - Adds random delay variation for human-like timing.
 */
public final class TriggerBotModule extends Module {

    private final NumberSetting cps = add(NumberSetting.ofDouble(
            "cps", "CPS", "Ударов/сек",
            "Maximum clicks per second (capped by vanilla cooldown).",
            "Максимум кликов в секунду (ограничено ванильным кулдауном).",
            12.0, 1.0, 20.0, 0.5, ""));

    private final NumberSetting range = add(NumberSetting.ofDouble(
            "range", "Range", "Дистанция",
            "Maximum attack distance in blocks.",
            "Максимальная дистанция атаки в блоках.",
            4.0, 1.0, 6.0, 0.1, "m"));

    private final BooleanSetting players = add(new BooleanSetting(
            "players", "Attack players", "Атаковать игроков",
            "Attack player entities.",
            "Атаковать игроков.", false));

    private final BooleanSetting monsters = add(new BooleanSetting(
            "monsters", "Attack monsters", "Атаковать монстров",
            "Attack hostile mobs.",
            "Атаковать враждебных мобов.", true));

    private final BooleanSetting animals = add(new BooleanSetting(
            "animals", "Attack animals", "Атаковать животных",
            "Attack passive mobs.",
            "Атаковать мирных мобов.", false));

    private final BooleanSetting requireCooldown = add(new BooleanSetting(
            "cooldown", "Respect cooldown", "Учитывать кулдаун",
            "Only attack when vanilla attack cooldown is ready.",
            "Атаковать только когда готов ванильный кулдаун.", true));

    private final BooleanSetting randomDelay = add(new BooleanSetting(
            "random_delay", "Random delay", "Случайная задержка",
            "Add random 50-150ms delay for human-like timing.",
            "Добавлять случайную задержку 50-150мс для человеческого тайминга.", true));

    private final Random random = new Random();
    private long lastAttackTime = 0L;

    public TriggerBotModule() {
        super("trigger_bot", "Trigger Bot", "Триггер-бот",
                "Automatically attacks the entity you are looking at.",
                "Автоматически атакует сущность, на которую вы смотрите.",
                ModuleCategory.COMBAT, false);
    }

    @Override
    protected void onEnable() {
        if (!isAllowedEnvironment()) {
            setEnabled(false);
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.player != null) {
                client.player.sendMessage(
                        Text.literal("§c[NECROZDLC] Trigger Bot disabled: server not allowed"), false);
            }
            return;
        }
        lastAttackTime = 0L;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || client.world == null || client.interactionManager == null) return;

        if (!isAllowedEnvironment()) {
            setEnabled(false);
            client.player.sendMessage(
                    Text.literal("§c[NECROZDLC] Trigger Bot disabled: server not allowed"), false);
            return;
        }

        if (!(client.crosshairTarget instanceof EntityHitResult hit)) return;
        Entity target = hit.getEntity();
        if (!(target instanceof LivingEntity living)) return;
        if (!living.isAlive()) return;

        double dist = client.player.distanceTo(target);
        if (dist > range.get()) return;

        if (!isValidTarget(target)) return;

        if (requireCooldown.get() && client.player.getAttackCooldownProgress(0.0F) < 0.95F) return;

        // Random delay.
        long now = System.currentTimeMillis();
        long minDelay;
        if (randomDelay.get()) {
            double baseCps = cps.get();
            minDelay = (long) (1000.0D / baseCps);
            minDelay += (long) (random.nextGaussian() * 30.0D);
            minDelay = Math.max(50L, minDelay);
        } else {
            minDelay = (long) (1000.0D / cps.get());
        }
        if (now - lastAttackTime < minDelay) return;

        // Attack.
        client.interactionManager.attackEntity(client.player, target);
        client.player.swingHand(Hand.MAIN_HAND);
        lastAttackTime = now;
    }

    private boolean isValidTarget(Entity entity) {
        if (entity instanceof PlayerEntity) return players.get();
        if (entity instanceof HostileEntity) return monsters.get();
        if (entity instanceof net.minecraft.entity.passive.PassiveEntity) return animals.get();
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