package rulebookrenewed;

import java.util.HashMap;
import java.util.Map;

import com.fs.starfarer.api.Global;

/**
 * The rules chosen in this save: rule id to level, and the cheat mode state, kept in the save's persistent
 * data as plain values (maps of strings and numbers, booleans).
 */
public final class RuleState {

    private static final String LEVELS_KEY = "rbr_ruleLevels";
    private static final String PICKER_PENDING_KEY = "rbr_pickerPending";
    private static final String CHEAT_KEY = "rbr_cheatMode";
    private static final String CHEAT_UNLOCK_KEY = "rbr_cheatUnlockAll";
    private static final String CHEAT_POINTS_KEY = "rbr_cheatPoints";
    private static final String CHEAT_GOLDEN_KEY = "rbr_cheatNoGoldenLimit";

    private RuleState() {}

    @SuppressWarnings("unchecked")
    private static Map<String, Integer> levels() {
        Map<String, Object> data = Global.getSector().getPersistentData();
        Object stored = data.get(LEVELS_KEY);
        if (!(stored instanceof Map)) {
            stored = new HashMap<String, Integer>();
            data.put(LEVELS_KEY, stored);
        }
        return (Map<String, Integer>) stored;
    }

    public static int level(RuleSpec rule) {
        if (Global.getSector() == null) return 0;
        Integer level = levels().get(rule.id);
        if (level == null || level <= 0) return 0;
        return Math.min(level, rule.topLevel());
    }

    /** The level as stored, not capped by the rule's levels (1.10.0: for moving old saves to reshaped rules). */
    static int storedLevel(RuleSpec rule) {
        if (Global.getSector() == null) return 0;
        Integer level = levels().get(rule.id);
        return level == null ? 0 : level;
    }

    public static void setLevel(RuleSpec rule, int level) {
        if (level <= 0) levels().remove(rule.id);
        else levels().put(rule.id, Math.min(level, rule.topLevel()));
    }

    public static boolean isPickerPending() {
        return Boolean.TRUE.equals(Global.getSector().getPersistentData().get(PICKER_PENDING_KEY));
    }

    public static void setPickerPending(boolean pending) {
        if (pending) Global.getSector().getPersistentData().put(PICKER_PENDING_KEY, Boolean.TRUE);
        else Global.getSector().getPersistentData().remove(PICKER_PENDING_KEY);
    }

    // ---- cheat mode (the picker's corner icon; replaces the LunaLib setting "Every rule unlocked") ----

    private static boolean flag(String key) {
        return Global.getSector() != null && Boolean.TRUE.equals(Global.getSector().getPersistentData().get(key));
    }

    private static void setFlag(String key, boolean on) {
        if (on) Global.getSector().getPersistentData().put(key, Boolean.TRUE);
        else Global.getSector().getPersistentData().remove(key);
    }

    public static boolean cheatMode() {
        return flag(CHEAT_KEY);
    }

    public static void setCheatMode(boolean on) {
        setFlag(CHEAT_KEY, on);
    }

    /** The "Unlock all rules" switch of cheat mode, as stored; it counts only while cheat mode is on. */
    public static boolean cheatUnlockAllStored() {
        return flag(CHEAT_UNLOCK_KEY);
    }

    public static void setCheatUnlockAll(boolean on) {
        setFlag(CHEAT_UNLOCK_KEY, on);
    }

    /** The "No golden limit" switch of cheat mode (1.6.0), as stored; it counts only while cheat mode is on. */
    public static boolean cheatNoGoldenLimitStored() {
        return flag(CHEAT_GOLDEN_KEY);
    }

    public static void setCheatNoGoldenLimit(boolean on) {
        setFlag(CHEAT_GOLDEN_KEY, on);
    }

    /** Whether a category may hold several golden levels: cheat mode on with "No golden limit". */
    public static boolean noGoldenLimit() {
        return cheatMode() && cheatNoGoldenLimitStored();
    }

    /** Whether every rule counts as unlocked in this save: cheat mode on with "Unlock all rules". */
    public static boolean everythingUnlocked() {
        return cheatMode() && cheatUnlockAllStored();
    }

    /** Cheat points per category, as stored (a copy); they count only while cheat mode is on. */
    public static Map<String, Integer> cheatPointsStored() {
        Map<String, Integer> out = new HashMap<>();
        if (Global.getSector() == null) return out;
        Object stored = Global.getSector().getPersistentData().get(CHEAT_POINTS_KEY);
        if (stored instanceof Map) {
            for (Map.Entry<?, ?> e : ((Map<?, ?>) stored).entrySet()) {
                if (e.getKey() instanceof String && e.getValue() instanceof Number && ((Number) e.getValue()).intValue() != 0) {
                    out.merge(Balance.renamed((String) e.getKey()), ((Number) e.getValue()).intValue(), Integer::sum);
                }
            }
        }
        return out;
    }

    public static void setCheatPoints(Map<String, Integer> points) {
        HashMap<String, Integer> copy = new HashMap<>();
        for (Map.Entry<String, Integer> e : points.entrySet()) {
            if (e.getValue() != null && e.getValue() != 0) copy.put(e.getKey(), e.getValue());
        }
        if (copy.isEmpty()) Global.getSector().getPersistentData().remove(CHEAT_POINTS_KEY);
        else Global.getSector().getPersistentData().put(CHEAT_POINTS_KEY, copy);
    }
}
