package com.necrozd.client.settings;

import com.google.gson.JsonElement;
import java.util.Objects;
import java.util.regex.Pattern;

/** Base class for validated, GUI-independent module settings. */
public abstract class Setting<T> {
    private static final Pattern VALID_ID = Pattern.compile("[a-z0-9][a-z0-9_.-]*");
    private final String id;
    private final String name;
    private final String description;
    private final T defaultValue;
    private T value;

    protected Setting(String id, String name, String description, T defaultValue) {
        this.id = requireId(id);
        this.name = requireText(name, "name");
        this.description = Objects.requireNonNull(description, "description");
        this.defaultValue = Objects.requireNonNull(defaultValue, "defaultValue");
        this.value = this.defaultValue;
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) throw new IllegalArgumentException(field + " cannot be blank.");
        return value;
    }

    private static String requireId(String id) {
        Objects.requireNonNull(id, "id");
        if (!VALID_ID.matcher(id).matches()) throw new IllegalArgumentException("Invalid setting id: " + id);
        return id;
    }

    protected abstract T validate(T candidate);
    protected abstract T readJson(JsonElement element);

    public final void setValue(T value) {
        this.value = validate(Objects.requireNonNull(value, "value"));
    }

    public final void readValue(JsonElement element) {
        setValue(readJson(Objects.requireNonNull(element, "element")));
    }

    public abstract JsonElement writeValue();

    public final void reset() { value = defaultValue; }
    public final String getId() { return id; }
    public final String getName() { return name; }
    public final String getDescription() { return description; }
    public final T getDefaultValue() { return defaultValue; }
    public final T getValue() { return value; }
}