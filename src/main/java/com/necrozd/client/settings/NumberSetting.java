package com.necrozd.client.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Numeric setting that clamps values to its range and aligns them to its step. */
public final class NumberSetting extends Setting<Double> {
    private final double minimum;
    private final double maximum;
    private final double step;

    public NumberSetting(String id, String name, String description,
                          double defaultValue, double minimum, double maximum, double step) {
        super(id, name, description, validateDefault(defaultValue, minimum, maximum, step));
        this.minimum = minimum;
        this.maximum = maximum;
        this.step = step;
    }

    private static double validateDefault(double value, double min, double max, double step) {
        if (!Double.isFinite(min) || !Double.isFinite(max) || !Double.isFinite(step)
                || !Double.isFinite(value) || min > max || step <= 0.0) {
            throw new IllegalArgumentException("Invalid numeric setting range, step or default value.");
        }
        return normalize(value, min, max, step);
    }

    private static double normalize(double value, double min, double max, double step) {
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Numeric setting value must be finite.");
        double clamped = Math.max(min, Math.min(max, value));
        double stepCount = Math.rint((clamped - min) / step);
        double snapped = min + stepCount * step;
        double result = Math.max(min, Math.min(max, snapped));
        if (Math.abs(result - min) < 1e-9) return min;
        if (Math.abs(result - max) < 1e-9) return max;
        return result;
    }

    @Override protected Double validate(Double candidate) {
        return normalize(candidate, minimum, maximum, step);
    }

    @Override
    protected Double readJson(JsonElement element) {
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Expected a number for setting '" + getId() + "'.");
        }
        double value = element.getAsDouble();
        if (!Double.isFinite(value)) throw new IllegalArgumentException("Non-finite number for setting '" + getId() + "'.");
        return value;
    }

    @Override public JsonElement writeValue() { return new JsonPrimitive(getValue()); }

    public double getMinimum() { return minimum; }
    public double getMaximum() { return maximum; }
    public double getStep() { return step; }
}