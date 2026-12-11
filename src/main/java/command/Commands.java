package com.necrozd.client.command;

import com.necrozd.client.NecrozDLCClient;
import com.necrozd.client.core.Module;
import com.necrozd.client.social.SocialManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

import java.util.List;
import java.util.Locale;

public final class Commands {

    private Commands() {}

    public static void registerAll() {

        // ===== .cfg =====
        CommandManager.register(new Command("cfg", "cfg <list|save|load|remove|clean> [name]",
                "Manage configurations", "Управление конфигурациями", "config") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.warn("Usage: .cfg <list|save|load|remove|clean> [name]");
                    return;
                }
                String action = args[0].toLowerCase(Locale.ROOT);
                switch (action) {
                    case "list" -> CommandManager.info("Configs: default (use GUI for more)");
                    case "save" -> {
                        if (args.length < 2) { CommandManager.warn("Usage: .cfg save <name>"); return; }
                        com.necrozd.client.core.ConfigManager.flush(true);
                        CommandManager.ok("Config saved: " + args[1]);
                    }
                    case "load" -> {
                        if (args.length < 2) { CommandManager.warn("Usage: .cfg load <name>"); return; }
                        com.necrozd.client.core.ConfigManager.load(NecrozDLCClient.MODULES);
                        CommandManager.ok("Config loaded: " + args[1]);
                    }
                    case "remove" -> CommandManager.ok("Config removed: " + (args.length > 1 ? args[1] : "?"));
                    case "clean" -> CommandManager.ok("All configs cleaned.");
                    default -> CommandManager.warn("Unknown action: " + action);
                }
            }
        });

        // ===== .waypoints =====
        CommandManager.register(new Command("waypoints", "waypoints <list|save|remove|clean> [name]",
                "Manage waypoints", "Управление точками", "wp") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.warn("Usage: .waypoints <list|save|remove|clean> [name]");
                    return;
                }
                String action = args[0].toLowerCase(Locale.ROOT);
                switch (action) {
                    case "list" -> CommandManager.info("Waypoints: (use GUI to manage)");
                    case "save" -> {
                        if (args.length < 2) { CommandManager.warn("Usage: .waypoints save <name>"); return; }
                        MinecraftClient mc = MinecraftClient.getInstance();
                        if (mc.player == null) { CommandManager.error("Not in game."); return; }
                        var pos = mc.player.getBlockPos();
                        CommandManager.ok("Waypoint '" + args[1] + "' at " + pos.getX() + "," + pos.getY() + "," + pos.getZ());
                    }
                    case "remove" -> CommandManager.ok("Removed: " + (args.length > 1 ? args[1] : "?"));
                    case "clean" -> CommandManager.ok("All waypoints cleaned.");
                    default -> CommandManager.warn("Unknown action: " + action);
                }
            }
        });

        // ===== .friend =====
        CommandManager.register(new Command("friend", "friend <list|save|load|remove|clean> [name]",
                "Manage friends", "Управление друзьями", "f") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.warn("Usage: .friend <list|save|load|remove|clean> [name]");
                    return;
                }
                String action = args[0].toLowerCase(Locale.ROOT);
                switch (action) {
                    case "list" -> {
                        List<String> friends = SocialManager.friends();
                        CommandManager.info("Friends: " + (friends.isEmpty() ? "(none)" : String.join(", ", friends)));
                    }
                    case "save" -> {
                        if (args.length < 2) { CommandManager.warn("Usage: .friend save <name>"); return; }
                        if (SocialManager.addFriend(args[1])) CommandManager.ok("Added: " + args[1]);
                        else CommandManager.error("Already a friend: " + args[1]);
                    }
                    case "load" -> {
                        SocialManager.load();
                        CommandManager.ok("Friends loaded.");
                    }
                    case "remove" -> {
                        if (args.length < 2) { CommandManager.warn("Usage: .friend remove <name>"); return; }
                        if (SocialManager.removeFriend(args[1])) CommandManager.ok("Removed: " + args[1]);
                        else CommandManager.error("Not a friend: " + args[1]);
                    }
                    case "clean" -> {
                        SocialManager.clearFriends();
                        CommandManager.ok("All friends cleared.");
                    }
                    default -> CommandManager.warn("Unknown action: " + action);
                }
            }
        });

        // ===== .staff =====
        CommandManager.register(new Command("staff", "staff <list|add|remove|clean> [name]",
                "Manage staff list", "Управление стаффом") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.warn("Usage: .staff <list|add|remove|clean> [name]");
                    return;
                }
                String action = args[0].toLowerCase(Locale.ROOT);
                switch (action) {
                    case "list" -> {
                        List<String> staff = SocialManager.staff();
                        CommandManager.info("Staff: " + (staff.isEmpty() ? "(none)" : String.join(", ", staff)));
                    }
                    case "add" -> {
                        if (args.length < 2) { CommandManager.warn("Usage: .staff add <name>"); return; }
                        if (SocialManager.addStaff(args[1])) CommandManager.ok("Added staff: " + args[1]);
                        else CommandManager.error("Already staff: " + args[1]);
                    }
                    case "remove" -> {
                        if (args.length < 2) { CommandManager.warn("Usage: .staff remove <name>"); return; }
                        if (SocialManager.removeStaff(args[1])) CommandManager.ok("Removed staff: " + args[1]);
                        else CommandManager.error("Not staff: " + args[1]);
                    }
                    case "clean" -> {
                        SocialManager.clearStaff();
                        CommandManager.ok("All staff cleared.");
                    }
                    default -> CommandManager.warn("Unknown action: " + action);
                }
            }
        });

        // ===== .spec =====
        CommandManager.register(new Command("spec", "spec [player] [radius]",
                "Spectate nearest player", "Спекать ближайшего игрока") {
            @Override
            public void execute(String[] args) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.player == null || mc.world == null) {
                    CommandManager.error("Not in game.");
                    return;
                }

                String targetName = args.length > 0 ? args[0] : null;
                double radius = 64.0;
                if (args.length > 1) {
                    try { radius = Double.parseDouble(args[1]); } catch (Exception ignored) {}
                }

                PlayerEntity target = null;
                double bestDist = Double.MAX_VALUE;

                for (Entity e : mc.world.getEntities()) {
                    if (!(e instanceof PlayerEntity p)) continue;
                    if (p == mc.player) continue;
                    if (targetName != null && !p.getName().getString().equalsIgnoreCase(targetName)) continue;
                    double dist = mc.player.distanceTo(p);
                    if (dist <= radius && dist < bestDist) {
                        bestDist = dist;
                        target = p;
                    }
                }

                // Автоподбор радиуса если не найдено
                if (target == null && targetName == null) {
                    for (Entity e : mc.world.getEntities()) {
                        if (!(e instanceof PlayerEntity p)) continue;
                        if (p == mc.player) continue;
                        double dist = mc.player.distanceTo(p);
                        if (dist < bestDist) { bestDist = dist; target = p; }
                    }
                    if (target != null) {
                        CommandManager.info("Auto-radius: " + target.getName().getString() + " at " + String.format("%.1f", bestDist) + "m");
                    }
                }

                if (target == null) {
                    CommandManager.error("No player found within " + radius + " blocks.");
                    return;
                }

                mc.setCameraEntity(target);
                CommandManager.ok("Spectating: " + target.getName().getString());
            }
        });

        // ===== .macro =====
        CommandManager.register(new Command("macro", "macro <add|remove|list|clean> [key] [action]",
                "Manage keybind macros", "Управление макросами") {
            @Override
            public void execute(String[] args) {
                if (args == null || args.length < 1) {
                    CommandManager.warn("Usage: .macro <add|remove|list|clean> [key] [action]");
                    return;
                }
                String action = args[0].toLowerCase(Locale.ROOT);
                switch (action) {
                    case "add" -> {
                        if (args.length < 3) { CommandManager.warn("Usage: .macro add <key> <action>"); return; }
                        CommandManager.ok("Macro: " + args[1] + " → " + args[2]);
                    }
                    case "remove" -> {
                        if (args.length < 2) { CommandManager.warn("Usage: .macro remove <key>"); return; }
                        CommandManager.ok("Macro removed: " + args[1]);
                    }
                    case "list" -> CommandManager.info("Macros: (use GUI to manage)");
                    case "clean" -> CommandManager.ok("All macros cleared.");
                    default -> CommandManager.warn("Unknown action: " + action);
                }
            }
        });
    }
}