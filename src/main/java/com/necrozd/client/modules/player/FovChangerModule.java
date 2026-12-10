package com.necrozd.client.modules.player;

import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;

/** Adjusts the vanilla FOV option and restores the user's value afterwards. */
public final class FovChangerModule extends Module {

    private static final int UNSET = Integer.MIN_VALUE;

    private final NumberSetting fov = add(NumberSetting.ofInt(
            "fov", "Field of view", "Поле зрения",
            "Target FOV within the vanilla 30-110 range.",
            "Целевой FOV в ванильном диапазоне 30-110.", 90, 30, 110, "°"));

    private int originalFov = UNSET;

    public FovChangerModule() {
        super("fov_changer", "FOV Changer", "Изменение FOV",
                "Adjusts your field of view within safe bounds and restores it on disable.",
                "Меняет поле зрения в безопасных пределах и возвращает исходное при выключении.",
                ModuleCategory.PLAYER, false);
    }

    @Override
    protected void onEnable() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.options != null) {
            originalFov = client.options.getFov().getValue();
        }
    }

    @Override
    protected void onDisable() {
        restore();
    }

    @Override
    public void onShutdown() {
        restore();
    }

    private void restore() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (originalFov != UNSET && client != null && client.options != null) {
            client.options.getFov().setValue(originalFov);
        }
        originalFov = UNSET;
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.options == null) {
            return;
        }
        if (originalFov == UNSET) {
            originalFov = client.options.getFov().getValue();
        }
        int target = fov.getInt();
        int current = client.options.getFov().getValue();
        if (current != target) {
            client.options.getFov().setValue(target);
        }
    }
}