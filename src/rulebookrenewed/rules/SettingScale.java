package rulebookrenewed.rules;

import java.util.HashMap;
import java.util.Map;

import com.fs.starfarer.api.Global;

/**
 * Multiplies values from the game's settings.json that the game reads each time it uses them (bounty
 * rewards, battle XP, ship and weapon prices, crew and marine wages). Settings live for the whole game
 * session, not per save, so the original value is kept the first time a key is touched and put back when
 * the last rule scaling it goes off, including after another save is loaded (RuleManager.refreshAll unapplies
 * every rule that is off).
 *
 * Each rule keeps its own multiplier per key and the key is set to the original times all of them, so two
 * rules on the same key add up (1.7.0: Work Harder's golden level pays crew like marines while Greedy Crews
 * doubles both). A rule that is off removes only its own multiplier, so a hard rule's off mirror never undoes
 * the active one.
 */
public final class SettingScale {

    private static final Map<String, Float> ORIGINAL = new HashMap<>();
    /** key -> rule id -> that rule's multiplier. */
    private static final Map<String, Map<String, Float>> MULTS = new HashMap<>();

    private SettingScale() {}

    public static void apply(String[] keys, float mult, String owner) {
        for (String key : keys) {
            float original = original(key);
            Map<String, Float> mults = MULTS.computeIfAbsent(key, k -> new HashMap<>());
            mults.put(owner, mult);
            Global.getSettings().setFloat(key, original * product(mults));
        }
    }

    public static void restore(String[] keys, String owner) {
        for (String key : keys) {
            Map<String, Float> mults = MULTS.get(key);
            if (mults == null || mults.remove(owner) == null) continue;
            Float original = ORIGINAL.get(key);
            if (original == null) continue;
            if (mults.isEmpty()) {
                MULTS.remove(key);
                ORIGINAL.remove(key);
                Global.getSettings().setFloat(key, original);
            } else {
                Global.getSettings().setFloat(key, original * product(mults));
            }
        }
    }

    /** The value settings.json had before any rule scaled it. */
    public static float original(String key) {
        Float original = ORIGINAL.get(key);
        if (original == null) {
            original = Global.getSettings().getFloat(key);
            ORIGINAL.put(key, original);
        }
        return original;
    }

    private static float product(Map<String, Float> mults) {
        float total = 1f;
        for (float mult : mults.values()) total *= mult;
        return total;
    }
}
