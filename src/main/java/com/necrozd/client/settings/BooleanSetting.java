package com.necrozd.client.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BooleanSetting extends Setting<Boolean> {
    public BooleanSetting(String id, String name, String description, boolean defaultValue) {
        super(id, name, description, defaultValue);
    }

    @Override protected Boolean validate(Boolean candidate) { return candidate; }

    @Override
    protected Boolean readJson(JsonElement element) {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Expected a boolean value for setting '" + getId() + "'.");
        }
        return element.getAsBoolean();
    }

    @Override public JsonElement writeValue() { return new JsonPrimitive(getValue()); }
}
