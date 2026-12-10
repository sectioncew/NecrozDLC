package com.necrozd.client.core;

import com.google.gson.JsonElement;

import java.util.Locale;

/**
 * Base setting. IDs are normalized with a single pass instead of a regex:
 * the old pattern rejected everything longer than two characters.
 */
public abstract class Setting {

    public static final int MAX_ID_LENGTH = 48;

    private final String id;
    private final String nameEn;
    private final String nameRu;
    private final String descEn;
    private final String descRu;

    private Runnable changeListener;

    protected Setting(String id, String nameEn, String nameRu, String descEn, String descRu) {
        String normalized = normalizeId(id);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Setting id is empty after normalization: " + id);
        }
        this.id = normalized;
        this.nameEn = nameEn == null ? normalized : nameEn;
        this.nameRu = nameRu == null ? this.nameEn : nameRu;
        this.descEn = descEn == null ? "" : descEn;
        this.descRu = descRu == null ? this.descEn : descRu;
    }

    /** lowercase, [a-z0-9_], no leading/trailing/duplicate underscores, bounded length. */
    public static String normalizeId(String raw) {
        if (raw == null) {
            return "";
        }
        String lower = raw.toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(Math.min(lower.length(), MAX_ID_LENGTH));
        boolean pendingSeparator = false;
        for (int i = 0; i < lower.length() && out.length() < MAX_ID_LENGTH; i++) {
            char c = lower.charAt(i);
            boolean allowed = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9');
            if (allowed) {
                if (pendingSeparator && out.length() > 0) {
                    out.append('_');
                }
                pendingSeparator = false;
                out.append(c);
            } else {
                pendingSeparator = true;
            }
        }
        return out.toString();
    }

    public final String getId() {
        return id;
    }

    public final String getName() {
        return Lang.get(nameEn, nameRu);
    }

    public final String getDescription() {
        return Lang.get(descEn, descRu);
    }

    public final boolean hasDescription() {
        return !descEn.isEmpty() || !descRu.isEmpty();
    }

    final void setChangeListener(Runnable listener) {
        this.changeListener = listener;
    }

    protected final void notifyChanged() {
        Runnable listener = this.changeListener;
        if (listener != null) {
            listener.run();
        }
    }

    /** Stable type tag used by the GUI and by config validation. */
    public abstract String type();

    public abstract void reset();

    public abstract JsonElement write();

    /** @return true when the JSON value was valid for this setting type. */
    public abstract boolean read(JsonElement json);
}