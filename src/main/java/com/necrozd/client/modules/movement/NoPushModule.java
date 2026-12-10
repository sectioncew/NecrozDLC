package com.necrozd.client.modules.movement;

import com.necrozd.client.core.BooleanSetting;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleCategory;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/**
 * NoPush: cancels unwanted knockback from entities, water flow and block collision.
 *
 * LIMITATIONS:
 * - Only works in singleplayer or on vanilla/fabric/quilt servers (auto-disables on others).
 * - Does NOT cancel attack knockback or explosion knockback (those are server-authoritative).
 * - Does NOT bypass anti-cheat velocity checks.
 */
public final class NoPushModule extends Module {

    public static volatile boolean cancelEntityPush = false;
    public static volatile boolean cancelFluidPush = false;
    public static volatile boolean cancelBlockPush = false;

    private final BooleanSetting entities = add(new BooleanSetting(
            "entities", "Cancel entity push", "Блокировать от сущностей",
            "Prevent being pushed by other players and mobs.",
            "Не даёт сущностям толкать игрока.", true));

    private final BooleanSetting fluids = add(new BooleanSetting(
            "fluids", "Cancel fluid push", "Блокировать от воды/лавы",
            "Prevent water and lava currents from moving the player.",
            "Не даёт воде и лаве сносить игрока.", true));

    private final BooleanSetting blocks = add(new BooleanSetting(
            "blocks", "Cancel block push", "Блокировать от блоков",
            "Prevent being pushed out of block collisions (soul sand, pistons).",
            "Не даёт блокам выталкивать игрока (песок душ, поршни).", false));

    public NoPushModule() {
        super("no_push", "No Push", "Анти-толчки",
                "Cancels entity, fluid and block pushback. Singleplayer/vanilla servers only.",
                "Отключает отталкивание от сущностей, воды и блоков. Только singleplayer/vanilla.",
                ModuleCategory.MOVEMENT, false);
    }

    @Override
    protected void onEnable() {
        if (!isAllowedEnvironment()) {
            setEnabled(false);
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.player != null) {
                client.player.sendMessage(
                        Text.literal("§c[NECROZDLC] NoPush disabled: server not allowed"), false);
            }
            return;
        }
        sync();
    }

    @Override
    protected void onDisable() {
        cancelEntityPush = false;
        cancelFluidPush = false;
        cancelBlockPush = false;
    }

    private void sync() {
        cancelEntityPush = entities.get();
        cancelFluidPush = fluids.get();
        cancelBlockPush = blocks.get();
    }

    private boolean isAllowedEnvironment() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return false;
        }
        if (client.isInSingleplayer()) {
            return true;
        }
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