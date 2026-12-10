package com.necrozd.client;

import com.necrozd.client.command.CommandManager;
import com.necrozd.client.command.Commands;
import com.necrozd.client.core.ClientPreferences;
import com.necrozd.client.core.ConfigManager;
import com.necrozd.client.core.ModuleManager;
import com.necrozd.client.gui.ClickGuiScreen;
import com.necrozd.client.gui.HudEditorScreen;
import com.necrozd.client.gui.NecrozBaseScreen;
import com.necrozd.client.gui.NecrozTitleScreen;
import com.necrozd.client.modules.combat.AimAssistModule;
import com.necrozd.client.modules.combat.NeuroAuraModule;
import com.necrozd.client.modules.combat.TriggerBotModule;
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
            if (client.currentScreen != null && client.currentScreen.getClass() == TitleScreen.class) {
                client.setScreen(new NecrozTitleScreen());
            }
            while (guiKey.wasPressed()) {
                if (client.currentScreen instanceof NecrozBaseScreen) {
                    client.setScreen(null);
                } else {
                    client.setScreen(new ClickGuiScreen());
                }
            }
            while (hudKey.wasPressed()) {
                if (client.currentScreen instanceof HudEditorScreen) {
                    client.setScreen(null);
                } else if (client.player != null) {
                    client.setScreen(new HudEditorScreen());
                }
            }
            MODULES.tickAll(client);
            ConfigManager.flush(false);
            ClientPreferences.get().flush(false);
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            PerfSampler.INSTANCE.onFrame();
            MinecraftClient client = MinecraftClient.getInstance();
            if (!(client.currentScreen instanceof HudEditorScreen)) {
                MODULES.renderAll(context, tickCounter);
            }
            if (!(client.currentScreen instanceof NecrozBaseScreen)) {
                Notifications.render(context, context.getScaledWindowWidth(), context.getScaledWindowHeight());
            }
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
        MODULES.register(new HudModule());
        MODULES.register(new AutoSprintModule());
        MODULES.register(new AirStuckModule());
        MODULES.register(new SpeedModule());
        MODULES.register(new FlyModule());
        MODULES.register(new VelocityModule());
        MODULES.register(new NoPushModule());
        MODULES.register(new FovChangerModule());
        MODULES.register(new AutoToolModule());
        MODULES.register(new ChestStealerModule());
        MODULES.register(new FastPlaceModule());
        MODULES.register(new FullbrightModule());
        MODULES.register(new NoHurtCamModule());
        MODULES.register(new EspModule());
        MODULES.register(new FreecamModule());
        MODULES.register(new NeuroAuraModule());
        MODULES.register(new AimAssistModule());
        MODULES.register(new TriggerBotModule());
        MODULES.register(new OptimizationModule());
        MODULES.register(new com.necrozd.client.modules.hud.ArrayListModule());
    }
}