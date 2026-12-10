package com.necrozd.client.modules.player;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import com.necrozd.client.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.lang.reflect.Field;

/**
 * Reduces the vanilla item placement delay.
 *
 * LIMITATIONS:
 * - Singleplayer only.
 * - Uses reflection to modify MinecraftClient.itemUseCooldown (private field).
 * - Does not send fake packets; only reduces the client-side cooldown.
 */
public final class FastPlaceModule extends Module {

    private final NumberSetting cooldown = add(NumberSetting.ofInt(
            "cooldown", "Cooldown (ticks)", "Кулдаун (тиков)",
            "Placement delay in ticks (vanilla default is 4).",
            "Задержка размещения в тиках (ваниль = 4).",
            0, 0, 4, " ticks"));

    private final BooleanSetting blocks = add(new BooleanSetting(
            "blocks", "Affect blocks", "Применять к блокам",
            "Apply fast placement to block items.",
            "Применять быстрый плейсмент к блокам.", true));

    private final BooleanSetting items = add(new BooleanSetting(
            "items", "Affect items", "Применять к предметам",
            "Apply fast placement to all items (eggs, potions, etc.).",
            "Применять быстрый плейсмент ко всем предметам.", false));

    public FastPlaceModule() {
        super("fast_place", "Fast Place", "Быстрый плейсмент",
                "Reduces item placement delay. Singleplayer only.",
                "Снижает задержку размещения предметов. Только singleplayer.",
                ModuleCategory.PLAYER, false);
    }

    @Override
    protected void onEnable() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || !client.isInSingleplayer()) {
            setEnabled(false);
            if (client != null && client.player != null) {
                client.player.sendMessage(
                        Text.literal("§c[NECROZDLC] Fast Place: singleplayer only"), false);
            }
        }
    }

    @Override
    public void onTick(MinecraftClient client) {
        if (client.player == null || !client.isInSingleplayer()) {
            setEnabled(false);
            return;
        }
        int targetCooldown = cooldown.getInt();
        try {
            // Use reflection to access the private itemUseCooldown field.
            Field field = findCooldownField(client);
            if (field == null) {
                return;
            }
            field.setAccessible(true);
            int current = field.getInt(client);
            if (current > targetCooldown) {
                field.setInt(client, targetCooldown);
            }
        } catch (IllegalAccessException ignored) {
            // Silently ignore reflection failures.
        }
    }

    private Field findCooldownField(MinecraftClient client) {
        // Try common field names across Yarn mappings.
        String[] candidates = {"itemUseCooldown"};
        for (String name : candidates) {
            try {
                return MinecraftClient.class.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // Try next candidate.
            }
        }
        // Fallback: search by type (int field set during use).
        for (Field f : MinecraftClient.class.getDeclaredFields()) {
            if (f.getType() == int.class) {
                String fname = f.getName().toLowerCase();
                if (fname.contains("item") && fname.contains("use")) {
                    return f;
                }
            }
        }
        return null;
    }
}