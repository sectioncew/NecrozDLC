package com.necrozd.client.core;

/** Tiny RU/EN switch. Kept separate from preferences so it is usable before prefs load. */
public final class Lang {

    private static volatile boolean russian = true;

    private Lang() {
    }

    public static boolean isRussian() {
        return russian;
    }

    public static void setRussian(boolean value) {
        russian = value;
    }

    public static String get(String en, String ru) {
        return russian ? ru : en;
    }
}