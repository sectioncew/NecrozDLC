package com.necrozd.client;

import com.necrozd.client.command.CommandManager;
import com.necrozd.client.command.Commands;
import com.necrozd.client.core.ClientPreferences;
import com.necrozd.client.core.ConfigManager;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.ModuleManager;
import com.necrozd.client.gui.ClickGuiScreen;
import com.necrozd.client.gui.NecrozTitleScreen;
import com.necrozd.client.gui.theme.ThemeManager;
import com.necrozd.client.modules.combat.AimAssistModule;
import com.necrozd.client.modules.combat.KillAura;
import com.necrozd.client.modules.combat.NeuroAuraModule;
import com.necrozd.client.modules.combat.TriggerBotModule;
import com.necrozd.client.modules.hud.ArrayListModule;
import com.necrozd.client.modules.hud.HudModule;
import com.necrozd.client.modules.misc.OptimizationModule;
import com.necrozd.client.modules.movement.AirStuckModule;
import com.necrozd.client.modules.movement.AutoSprintModule;
import com.necrozd.client.modules.movement.FlyModule;
import com.necrozd.client.modules.movement.NoPushModule;
import com.necrozd.client.modules.movement.SpeedModule;
import com.necrozd.client.modules.movement.VelocityModule;
import com.necrozd.client.modules.player.AutoToolModule;
import com.necrozd.client.modules.player.ChestStealerModule;
import com.necrozd.client.modules.player.FastPlaceModule;
import com.necrozd.client.modules.player.FovChangerModule;
import com.necrozd.client.modules.player.FreecamModule;
import com.necrozd.client.modules.render.EspModule;
import com.necrozd.client.modules.render.EspRenderer;
import com.necrozd.client.modules.render.FullbrightModule;
import com.necrozd.client.modules.render.NoHurtCamModule;
import com.necrozd.client.security.IntegrityVerifier;
import com.necrozd.client.social.SocialManager;
import com.necrozd.client.util.Notifications;
import com.necrozd.client.util.PerfSampler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NecrozDLCClient implements ClientModInitializer {

    public static final String MOD_ID = "necrozd";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final ModuleManager MODULES = new ModuleManager();

    private static volatile String cachedVersion;
    private static KeyBinding guiKey;
    private static KeyBinding hudKey;

    public static String getVersion() {
        String cached = cachedVersion;
        if (cached != null) return cached;
        String resolved = FabricLoader.getInstance()
                .getModContainer(MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse(null);
        if (resolved != null) {
            cachedVersion = resolved;
            return resolved;
        }
        return "unknown";
    }

    @Override
    public void onInitializeClient() {
        String version = getVersion();

        registerBuiltInModules();

        ConfigManager.load(MODULES);
        ClientPreferences.get().load();
        SocialManager.load();
        ThemeManager.load();

        IntegrityVerifier.initialize();

        Commands.registerAll();

        EspRenderer.register();

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !CommandManager.handle(message));

        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.necrozd.gui", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.necrozd"));

        hudKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.necrozd.hud", InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_ALT, "key.categories.necrozd"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.currentScreen != null
                    && client.currentScreen.getClass() == TitleScreen.class) {
                client.setScreen(new NecrozTitleScreen());
            }

            while (guiKey.wasPressed()) {
                if (client.currentScreen instanceof ClickGuiScreen) {
                    client.setScreen(null);
                } else {
                    client.setScreen(new ClickGuiScreen());
                }
            }

            while (hudKey.wasPressed()) {
                Module hud = MODULES.byId("hud");
                if (hud != null) {
                    hud.setEnabled(!hud.isEnabled());
                }
            }

            MODULES.tickAll(client);

            ConfigManager.flush(false);
            ClientPreferences.get().flush(false);
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            PerfSampler.INSTANCE.onFrame();
            MinecraftClient client = MinecraftClient.getInstance();

            if (!(client.currentScreen instanceof ClickGuiScreen)) {
                MODULES.renderAll(context, tickCounter);
            }

            Notifications.render(context,
                    context.getScaledWindowWidth(),
                    context.getScaledWindowHeight());
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            MODULES.shutdownAll();
            ConfigManager.flush(true);
            ClientPreferences.get().flush(true);
        });

        LOGGER.info("NECROZDLC {} initialized, {} module(s), {} enabled, authenticity {}",
                version, MODULES.size(), MODULES.enabledCount(), IntegrityVerifier.status());
    }

    private void registerBuiltInModules() {
        // HUD
        MODULES.register(new com.necrozd.client.modules.hud.HudModule());
        MODULES.register(new com.necrozd.client.modules.hud.ArrayListModule());

        // Combat
        MODULES.register(new com.necrozd.client.modules.combat.NoFriendDamageModule());
        MODULES.register(new com.necrozd.client.modules.combat.KillAura());
        MODULES.register(new com.necrozd.client.modules.combat.NeuroAuraModule());
        MODULES.register(new com.necrozd.client.modules.combat.AimAssistModule());
        MODULES.register(new com.necrozd.client.modules.combat.TriggerBotModule());

        // Movement
        MODULES.register(new com.necrozd.client.modules.movement.AutoSprintModule());
        MODULES.register(new com.necrozd.client.modules.movement.AirStuckModule());
        MODULES.register(new com.necrozd.client.modules.movement.SpeedModule());
        MODULES.register(new com.necrozd.client.modules.movement.FlyModule());
        MODULES.register(new com.necrozd.client.modules.movement.VelocityModule());
        MODULES.register(new com.necrozd.client.modules.movement.NoPushModule());

        // Player
        MODULES.register(new com.necrozd.client.modules.player.FovChangerModule());
        MODULES.register(new com.necrozd.client.modules.player.AutoToolModule());
        MODULES.register(new com.necrozd.client.modules.player.ChestStealerModule());
        MODULES.register(new com.necrozd.client.modules.player.FastPlaceModule());
        MODULES.register(new com.necrozd.client.modules.player.FreecamModule());

        // Render
        MODULES.register(new com.necrozd.client.modules.render.FullbrightModule());
        MODULES.register(new com.necrozd.client.modules.render.NoHurtCamModule());
        MODULES.register(new com.necrozd.client.modules.render.EspModule());

        // Misc
        MODULES.register(new com.necrozd.client.modules.misc.OptimizationModule());
    }
}