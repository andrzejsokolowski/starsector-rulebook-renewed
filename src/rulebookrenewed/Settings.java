package rulebookrenewed;

import lunalib.lunaSettings.LunaSettings;

/**
 * LunaLib values, read live. A missing value falls back to the default in LunaSettings.csv. The settings
 * "Every rule unlocked" and "Point budget" were removed in 1.1.0: the budget is always on, per category,
 * and cheat mode in the picker unlocks rules and changes points instead.
 */
public final class Settings {

    private Settings() {}

    public static boolean openOnNewGame() {
        return flag("rbr_openOnNewGame", true);
    }

    private static boolean flag(String key, boolean fallback) {
        try {
            Boolean value = LunaSettings.getBoolean(Ids.MOD_ID, key);
            return value == null ? fallback : value;
        } catch (Throwable t) {
            return fallback;
        }
    }
}
