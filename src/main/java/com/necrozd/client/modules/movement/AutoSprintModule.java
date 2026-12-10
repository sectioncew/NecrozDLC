package com.necrozd.client.modules.movement;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/** Requests ordinary vanilla sprint. No custom packets, no server-check bypass. */
public final class AutoSprintModule extends Module {

    private final BooleanSetting pauseOnUse = add(new BooleanSetting("pause_on_use",
            "Pause on Use", "Пауза при использовании",
            "Stops sprinting while using an item (eating, drinking, blocking).",
            "Останавливает спринт при использовании предмета (еда, питьё, блок).", true));

    public AutoSprintModule() {
        super("auto_sprint", "Auto Sprint", "Автоспринт",
                "Automatically sprints while moving forward.",
                "Автоматически спринтит при движении вперёд.",
                ModuleCategory.MOVEMENT, false);
    }

    @Override
    public void onTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null) {
            return;
        }

        boolean forwardKey = client.options.forwardKey.isPressed();
        boolean sneaking = player.isSneaking();
        boolean usingItem = pauseOnUse.get() && player.isUsingItem();
        boolean inWater = player.isTouchingWater();

        if (forwardKey && !sneaking && !usingItem && !inWater && !player.isSprinting()) {
            player.setSprinting(true);
        }
    }
}