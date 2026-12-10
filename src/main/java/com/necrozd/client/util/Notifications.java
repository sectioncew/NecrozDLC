package com.necrozd.client.util;

import com.necrozd.client.core.ClientPreferences;
import com.necrozd.client.gui.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

import java.util.ArrayDeque;
import java.util.Iterator;

/** In-client toast overlay. Nothing is written to the server chat. */
public final class Notifications {

    public enum Kind {
        INFO, OK, WARN, ERROR
    }

    private static final class Entry {
        final String title;
        final String message;
        final Kind kind;
        final long born;
        int width;

        Entry(String title, String message, Kind kind, long born) {
            this.title = title;
            this.message = message;
            this.kind = kind;
            this.born = born;
        }
    }

    private static final ArrayDeque<Entry> ENTRIES = new ArrayDeque<>();
    private static final int MAX_ENTRIES = 4;
    private static final long SLIDE_MS = 170L;
    private static final long HOLD_MS = 3200L;
    private static final long FADE_MS = 260L;

    private Notifications() {
    }

    public static void show(String title, String message, Kind kind) {
        synchronized (ENTRIES) {
            ENTRIES.addLast(new Entry(title, message == null ? "" : message, kind, Util.getMeasuringTimeMs()));
            while (ENTRIES.size() > MAX_ENTRIES) {
                ENTRIES.removeFirst();
            }
        }
    }

    public static void ok(String message) {
        show("NECROZDLC", message, Kind.OK);
    }

    public static void info(String message) {
        show("NECROZDLC", message, Kind.INFO);
    }

    public static void warn(String message) {
        show("NECROZDLC", message, Kind.WARN);
    }

    public static void error(String message) {
        show("NECROZDLC", message, Kind.ERROR);
    }

    private static int accent(Kind kind, Theme theme) {
        return switch (kind) {
            case OK -> Theme.GOOD;
            case WARN -> Theme.WARN;
            case ERROR -> Theme.BAD;
            case INFO -> theme.accent();
        };
    }

    public static void render(DrawContext context, int screenWidth, int screenHeight) {
        long now = Util.getMeasuringTimeMs();
        Theme theme = ClientPreferences.get().theme();

        synchronized (ENTRIES) {
            Iterator<Entry> iterator = ENTRIES.iterator();
            while (iterator.hasNext()) {
                if (now - iterator.next().born > HOLD_MS + FADE_MS) {
                    iterator.remove();
                }
            }
            int y = screenHeight - 8;
            for (Entry entry : ENTRIES) {
                if (entry.width == 0) {
                    int content = Math.max(HudDraw.textWidth(entry.title), HudDraw.textWidth(entry.message));
                    entry.width = Math.max(96, Math.min(200, content + 14));
                }
                int height = entry.message.isEmpty() ? 14 : 23;
                y -= height + 3;

                long age = now - entry.born;
                float alpha = 1.0F;
                if (age > HOLD_MS) {
                    alpha = 1.0F - (age - HOLD_MS) / (float) FADE_MS;
                }
                float slide = age < SLIDE_MS ? 1.0F - age / (float) SLIDE_MS : 0.0F;
                int x = screenWidth - entry.width - 6 + Math.round(slide * (entry.width + 8));
                int opacity = Math.max(0, Math.min(100, Math.round(alpha * 96)));
                if (opacity <= 2) {
                    continue;
                }

                HudDraw.panel(context, x, y, entry.width, height, theme, opacity);
                int color = accent(entry.kind, theme);
                context.fill(x + 1, y + 2, x + 3, y + height - 2, HudDraw.alpha(color, Math.round(alpha * 255)));
                HudDraw.text(context, entry.title, x + 7, y + 3,
                        HudDraw.alpha(color, Math.round(alpha * 255)), false);
                if (!entry.message.isEmpty()) {
                    HudDraw.text(context, entry.message, x + 7, y + 13,
                            HudDraw.alpha(Theme.TEXT, Math.round(alpha * 255)), false);
                }
            }
        }
    }
}