package com.necrozd.client.social;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.necrozd.client.util.SafeFiles;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Persistent storage for the friends list and custom entity tags.
 */
public final class SocialManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static Path file;

    private static final List<String> friends = new ArrayList<>();
    private static final Map<String, String> tags = new LinkedHashMap<>();
    private static boolean loaded = false;

    private SocialManager() {
    }

    public static void load() {
        if (loaded) return;
        loaded = true;
        file = FabricLoader.getInstance().getConfigDir().resolve("necrozd").resolve("social.json");
        if (!Files.isRegularFile(file)) return;
        try {
            String text = Files.readString(file);
            JsonElement root = JsonParser.parseString(text);
            if (!root.isJsonObject()) return;
            JsonObject object = root.getAsJsonObject();

            JsonElement friendsEl = object.get("friends");
            if (friendsEl != null && friendsEl.isJsonArray()) {
                for (JsonElement el : friendsEl.getAsJsonArray()) {
                    if (el.isJsonPrimitive()) {
                        String name = el.getAsString();
                        if (!name.isEmpty()) friends.add(name.toLowerCase(Locale.ROOT));
                    }
                }
            }

            JsonElement tagsEl = object.get("tags");
            if (tagsEl != null && tagsEl.isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : tagsEl.getAsJsonObject().entrySet()) {
                    if (entry.getValue().isJsonPrimitive()) {
                        tags.put(entry.getKey().toLowerCase(Locale.ROOT), entry.getValue().getAsString());
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void save() {
        if (file == null) return;
        JsonObject root = new JsonObject();
        com.google.gson.JsonArray arr = new com.google.gson.JsonArray();
        for (String f : friends) arr.add(f);
        root.add("friends", arr);
        JsonObject tagObj = new JsonObject();
        for (Map.Entry<String, String> entry : tags.entrySet()) {
            tagObj.addProperty(entry.getKey(), entry.getValue());
        }
        root.add("tags", tagObj);
        try {
            SafeFiles.atomicWrite(file, GSON.toJson(root));
        } catch (Exception ignored) {
        }
    }

    public static List<String> friends() {
        return new ArrayList<>(friends);
    }

    public static boolean isFriend(String name) {
        if (name == null) return false;
        return friends.contains(name.toLowerCase(Locale.ROOT));
    }

    public static boolean addFriend(String name) {
        if (name == null || name.isEmpty()) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        if (friends.contains(lower)) return false;
        friends.add(lower);
        save();
        return true;
    }

    public static boolean removeFriend(String name) {
        if (name == null) return false;
        boolean removed = friends.remove(name.toLowerCase(Locale.ROOT));
        if (removed) save();
        return removed;
    }

    public static void setTag(String name, String value) {
        if (name == null || value == null) return;
        tags.put(name.toLowerCase(Locale.ROOT), value);
        save();
    }

    public static void removeTag(String name) {
        if (name == null) return;
        if (tags.remove(name.toLowerCase(Locale.ROOT)) != null) {
            save();
        }
    }

    public static String getTag(String name) {
        if (name == null) return null;
        return tags.get(name.toLowerCase(Locale.ROOT));
    }

    public static Map<String, String> tags() {
        return new LinkedHashMap<>(tags);
    }

    /**
     * Returns a compact summary string like "steve:VIP, alex:admin" for display in chat.
     */
    public static String tagsSummary() {
        if (tags.isEmpty()) return "(none)";
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (Map.Entry<String, String> entry : tags.entrySet()) {
            if (i > 0) sb.append(", ");
            sb.append(entry.getKey()).append(":").append(entry.getValue());
            i++;
        }
        return sb.toString();
    }
}