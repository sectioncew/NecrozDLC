package com.necrozd.client.modules.movement;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.ModeSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

/**
 * Allows the player to fly in survival/adventure mode.
 *
 * LIMITATIONS:
 * - Singleplayer and vanilla/fabric/quilt servers only.
 * - Does not send custom packets; server will eventually resync position.
 * - Anticheat servers will flag this immediately.
 */
public final class FlyModule extends Module {

    public static volatile boolean flyEnabled = false;

    private final ModeSetting mode = add(new ModeSetting(
            "mode", "Mode", "Режим",
            "Flight style: Creative (vanilla) or Vanilla (abilities).",
            "Стиль полёта: Creative (ванильный) или Vanilla (abilities).",
            0, "Creative", "Vanilla"));

    private final NumberSetting speed = add(NumberSetting.ofDouble(
            "speed", "Speed", "Скорость",
            "Flight speed multiplier.",
            "Множитель скорости полёта.",
            1.0, 0.1, 5.0, 0.1, "x"));

    private final BooleanSetting antiKick = add(new BooleanSetting(
            "anti_kick", "Anti-kick", "Анти-кик",
            "Periodically drops the player slightly to avoid AFK kick.",
            "Периодически опускает игрока, чтобы избежать AFK-кика.", true));

    private long lastAntiKickTime = 0L;

    public FlyModule() {
        super("fly", "Fly", "Полёт",
                "Allows flying in survival/adventure mode. Singleplayer only.",
                "Позволяет летать в выживании/приключениях. Только singleplayer.",
                ModuleCategory.MOVEMENT, false);
    }

    @Override
    protected void onEnable() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || !client.isInSingleplayer()) {
            setEnabled(false);
            if (client != null && client.player != null) {
                client.player.sendMessage(
                        Text.literal("§c[NECROZDLC] Fly: singleplayer only"), false);
            }
            return;
        }
        flyEnabled = true;
    }

    @Override
    protected void onDisable() {
        flyEnabled = false;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.player != null) {
            client.player.getAbilities().flying = false;
            client.player.getAbilities().setFlySpeed(0.05F);
            client.player.sendAbilitiesUpdate();
        }
    }

    @Override
    public void onShutdown() {
        flyEnabled = false;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || !client.isInSingleplayer()) {
            setEnabled(false);
            return;
        }
        ClientPlayerEntity player = client.player;

        float flySpeed = (float) (0.05F * speed.get());
        player.getAbilities().setFlySpeed(flySpeed);
        player.getAbilities().flying = true;
        player.sendAbilitiesUpdate();

        // Anti-kick: every 20 ticks, drop slightly.
        if (antiKick.get()) {
            long now = System.currentTimeMillis();
            if (now - lastAntiKickTime > 1000L) {
                Vec3d vel = player.getVelocity();
                player.setVelocity(vel.x, -0.04D, vel.z);
                lastAntiKickTime = now;
            }
        }
    }
}