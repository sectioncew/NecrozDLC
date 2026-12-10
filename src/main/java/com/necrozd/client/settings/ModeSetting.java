package com.necrozd.client.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.List;
import java.util.Objects;

/** A setting whose value must be one of its declared options. */
public final class ModeSetting extends Setting<String> {
    private final List<String> options;

    public ModeSetting(String id, String name, String description,
                       String defaultValue, List<String> options) {
        super(id, name, description, validateDefault(defaultValue, options));
        this.options = List.copyOf(options);
    }

    private static String validateDefault(String defaultValue, List<String> options) {
        Objects.requireNonNull(options, "options");
        if (options.isEmpty() || options.stream().anyMatch(option -> option == null || option.isBlank())) {
            throw new IllegalArgumentException("Mode options must contain non-blank values.");
        }
        if (options.stream().distinct().count() != options.size()) throw new IllegalArgumentException("Mode options must be unique.");
        if (!options.contains(defaultValue)) throw new IllegalArgumentException("Default mode must be one of the available options.");
        return defaultValue;
    }

    @Override
    protected String validate(String candidate) {
        if (!options.contains(candidate)) throw new IllegalArgumentException("Unsupported mode: " + candidate);
        return candidate;
    }

    @Override
    protected String readJson(JsonElement element) {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Expected a string for setting '" + getId() + "'.");
        }
        return element.getAsString();
    }

    @Override public JsonElement writeValue() { return new JsonPrimitive(getValue()); }
    public List<String> getOptions() { return options; }
}
