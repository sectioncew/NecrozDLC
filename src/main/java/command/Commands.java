package com.necrozd.client.command;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.ClientPreferences;
import com.necrozd.client.core.ConfigManager;
import com.necrozd.client.core.Lang;
import com.necrozd.client.core.Module;
import com.necrozd.client.core.Setting;
import com.necrozd.client.gui.ClickGuiScreen;
import com.necrozd.client.gui.HudEditorScreen;
import com.necrozd.client.social.SocialManager;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Registers all built-in '.' chat commands.
 *
 * The ".profile" command is defined separately in ProfileCommands to keep this
 * file focused on the core set.
 */
public final class Commands {

    private Commands() {
    }

    public static void registerAll() {
        // ===== Help =====
        CommandManager.register(new Command(
                "help", "help [command]",
                "Shows all available commands or details about one command.",
                "Показывает все доступные команды или подробности о конкретной.",
                "?", "commands") {
            @Override
            public void execute(String[] args) {
                if (args != null && args.length > 0) {
                    String name = args[0].toLowerCase(Locale.ROOT);
                    for (Command cmd : CommandManager.all()) {
                        if (cmd.name().equalsIgnoreCase(name) || cmd.aliases().contains(name)) {
                            CommandManager.info("§e" + cmd.name() + "§r — " + cmd.usage());
                            CommandManager.info(cmd.descriptionEn());
                            CommandManager.info("§7" + cmd.descriptionRu());
                            return;
                        }
                    }
                    CommandManager.error("Unknown command: " + name);
                    return;
                }
                List<String> names = new ArrayList<>();
                for (Command cmd : CommandManager.all()) {
                    names.add(cmd.name());
                }
                CommandManager.info(Lang.get("Available commands:", "Доступные команды:")
                        + " " + String.join(", ", names));
            }
        });

        // ===== GUI =====
        CommandManager.register(new Command(
                "gui", "gui",
                "Opens the ClickGUI.", "Открывает ClickGUI.") {
            @Override
            public void execute(String[] args) {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client != null) {
                    client.setScreen(new ClickGuiScreen());
                }
            }
        });

        // ===== HUD Editor =====
        CommandManager.register(new Command(
                "hud", "hud",
                "Opens the HUD editor.", "Открывает редактор HUD.",
                "hudeditor") {
            @Override
            public void execute(String[] args) {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client != null && client.player != null) {
                    client.setScreen(new HudEditorScreen());
                } else {
                    CommandManager.warn("HUD editor requires a loaded world.");
                }
            }
        });

        // ===== Toggle module =====
        CommandManager.register(new Command(
                "toggle", "toggle <module>",
                "Toggles a module by its ID or name.",
                "Переключает модуль по его ID или имени.",
                "t") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.warn("Usage: .toggle <module>");
                    return;
                }
                Module module = resolveModule(args[0]);
                if (module == null) {
                    CommandManager.error("Module not found: " + args[0]);
                    return;
                }
                module.toggle();
                CommandManager.ok(module.getName() + ": "
                        + (module.isEnabled() ? "§aON" : "§cOFF"));
            }
        });

        // ===== Reset module settings =====
        CommandManager.register(new Command(
                "reset", "reset <module>",
                "Resets all settings of a module to their defaults.",
                "Сбрасывает все настройки модуля к значениям по умолчанию.") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.warn("Usage: .reset <module>");
                    return;
                }
                Module module = resolveModule(args[0]);
                if (module == null) {
                    CommandManager.error("Module not found: " + args[0]);
                    return;
                }
                int count = 0;
                for (Setting s : module.getSettings()) {
                    s.reset();
                    count++;

                }
                ConfigManager.markDirty();
                CommandManager.ok(module.getName() + ": " + count + " settings reset.");
            }
        });

        // ===== Save/Load config =====
        CommandManager.register(new Command(
                "config", "config <save|load>",
                "Saves or loads the main configuration file.",
                "Сохраняет или загружает главный файл конфигурации.",
                "cfg") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.warn("Usage: .config <save|load>");
                    return;
                }
                String action = args[0].toLowerCase(Locale.ROOT);
                switch (action) {
                    case "save" -> {
                        ConfigManager.flush(true);
                        CommandManager.ok(Lang.get("Config saved.", "Конфиг сохранён."));
                    }
                    case "load" -> {
                        ConfigManager.load(NecrozDLCClient.MODULES);
                        CommandManager.ok(Lang.get("Config loaded.", "Конфиг загружен."));
                    }
                    default -> CommandManager.warn("Unknown action: " + action
                            + ". Use save or load.");
                }
            }
        });

        // ===== Friend management =====
        CommandManager.register(new Command(
                "friend", "friend <add|del|list> [name]",
                "Manages your friends list (highlighted in Target/ESP).",
                "Управляет списком друзей (подсвечиваются в Target/ESP).",
                "f") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.warn("Usage: .friend <add|del|list> [name]");
                    return;
                }
                String action = args[0].toLowerCase(Locale.ROOT);
                switch (action) {
                    case "add" -> {
                        if (args.length < 2) {
                            CommandManager.warn("Usage: .friend add <name>");
                            return;
                        }
                        if (SocialManager.addFriend(args[1])) {
                            CommandManager.ok("+ " + args[1]);
                        } else {
                            CommandManager.error("Already a friend or invalid name.");
                        }
                    }
                    case "del", "remove" -> {
                        if (args.length < 2) {
                            CommandManager.warn("Usage: .friend del <name>");
                            return;
                        }
                        if (SocialManager.removeFriend(args[1])) {
                            CommandManager.ok("- " + args[1]);
                        } else {
                            CommandManager.error("Not a friend.");
                        }
                    }
                    case "list", "ls" -> {
                        List<String> friends = SocialManager.friends();
                        if (friends.isEmpty()) {
                            CommandManager.info(Lang.get("No friends.", "Нет друзей."));
                        } else {
                            CommandManager.info(Lang.get("Friends:", "Друзья:")
                                    + " " + String.join(", ", friends));
                        }
                    }
                    default -> CommandManager.warn("Unknown action: " + action);
                }
            }
        });

        // ===== Tag management =====
        CommandManager.register(new Command(
                "tag", "tag <set|del|list> [name]",
                "Manages custom entity tags (displayed above nameplates).",
                "Управляет кастомными метками (отображаются над ником).") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.warn("Usage: .tag <set|del|list> [name] [value]");
                    return;
                }
                String action = args[0].toLowerCase(Locale.ROOT);
                switch (action) {
                    case "set" -> {
                        if (args.length < 3) {
                            CommandManager.warn("Usage: .tag set <name> <value>");
                            return;
                        }
                        SocialManager.setTag(args[1], args[2]);
                        CommandManager.ok(args[1] + " → " + args[2]);
                    }
                    case "del", "remove" -> {
                        if (args.length < 2) {
                            CommandManager.warn("Usage: .tag del <name>");
                            return;
                        }
                        SocialManager.removeTag(args[1]);
                        CommandManager.ok("- " + args[1]);
                    }
                    case "list", "ls" -> {
                        CommandManager.info(Lang.get("Tags:", "Метки:") + " "
                                + SocialManager.tagsSummary());
                    }
                    default -> CommandManager.warn("Unknown action: " + action);
                }
            }
        });

        // ===== Theme switching =====
        CommandManager.register(new Command(
                "theme", "theme [name]",
                "Switches the active theme or lists available themes.",
                "Переключает активную тему или показывает список.",
                "skin") {
            @Override
            public void execute(String[] args) {
                ClientPreferences prefs = ClientPreferences.get();
                if (args == null || args.length < 1) {
                    CommandManager.info(Lang.get("Current theme:", "Текущая тема:")
                            + " " + prefs.theme().name().toLowerCase(Locale.ROOT));
                    return;
                }
                String target = args[0].toUpperCase(Locale.ROOT);
                try {
                    com.necrozd.client.gui.Theme theme =
                            com.necrozd.client.gui.Theme.valueOf(target);
                    prefs.setTheme(theme);
                    prefs.flush(true);
                    CommandManager.ok(Lang.get("Theme set to:", "Тема установлена:")
                            + " " + theme.name().toLowerCase(Locale.ROOT));
                } catch (IllegalArgumentException e) {
                    CommandManager.error("Unknown theme: " + target);
                }
            }
        });

        // ===== Language switching =====
        CommandManager.register(new Command(
                "lang", "lang <en|ru>",
                "Switches the UI language.",
                "Переключает язык интерфейса.",
                "language") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.info(Lang.get("Current:", "Текущий:")
                            + " " + (Lang.isRussian() ? "ru" : "en"));
                    return;
                }
                String lang = args[0].toLowerCase(Locale.ROOT);
                boolean russian = lang.equals("ru") || lang.equals("рус");
                ClientPreferences.get().setRussian(russian);
                ClientPreferences.get().flush(true);
                CommandManager.ok("Language: " + (russian ? "Русский" : "English"));
            }
        });

        // ===== GUI scale =====
        CommandManager.register(new Command(
                "scale", "scale [widget] [value]",
                "Sets the scale for a widget (e.g. 'scale hud 1.2').",
                "Устанавливает масштаб для виджета (напр. 'scale hud 1.2').") {
            @Override
            public void execute(String[] args) {
                ClientPreferences prefs = ClientPreferences.get();
                if (args == null || args.length < 2) {
                    CommandManager.warn("Usage: .scale <widget> <value>");
                    return;
                }
                String widgetId = args[0];
                try {
                    double value = Double.parseDouble(args[1]);
                    value = Math.max(0.5D, Math.min(2.5D, value));
                    prefs.setScale(widgetId, value);
                    prefs.flush(true);
                    CommandManager.ok("Scale for " + widgetId + ": " + value);
                } catch (NumberFormatException e) {
                    CommandManager.error("Invalid number: " + args[1]);
                }
            }
        });
        // ===== Version info =====
        CommandManager.register(new Command(
                "version", "version",
                "Shows the mod version and build authenticity.",
                "Показывает версию мода и подлинность сборки.",
                "ver", "about") {
            @Override
            public void execute(String[] args) {
                CommandManager.info("§bNECROZDLC§r v" + NecrozDLCClient.getVersion());
                CommandManager.info(Lang.get("Modules:", "Модулей:") + " "
                        + NecrozDLCClient.MODULES.size() + " ("
                        + NecrozDLCClient.MODULES.enabledCount() + " enabled)");
                CommandManager.info(Lang.get("Authenticity:", "Подлинность:")
                        + " " + com.necrozd.client.security.IntegrityVerifier.status());
            }
        });

        // ===== External: profile commands =====
        ProfileCommands.register();
    }

    /**
     * Resolves a module by its ID (preferred) or by name (case-insensitive,
     * with spaces replaced by underscores).
     *
     * @return the matching module, or {@code null} if not found.
     */
    private static Module resolveModule(String query) {
        if (query == null || query.isEmpty()) {
            return null;
        }
        // Exact ID match.
        Module byId = NecrozDLCClient.MODULES.byId(query);
        if (byId != null) {
            return byId;
        }
        // Case-insensitive name match.
        String target = query.toLowerCase(Locale.ROOT).replace(' ', '_');
        for (Module module : NecrozDLCClient.MODULES.all()) {
            if (module.getId().equalsIgnoreCase(query)) {
                return module;
            }
            if (module.getName().toLowerCase(Locale.ROOT).replace(' ', '_').equals(target)) {
                return module;
            }
            if (module.getEnglishName().toLowerCase(Locale.ROOT).replace(' ', '_').equals(target)) {
                return module;
            }
        }
        return null;
    }
}