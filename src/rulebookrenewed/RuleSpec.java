package rulebookrenewed;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import rulebookrenewed.rules.RuleEffect;

/**
 * One rule from rules.csv: its levels with points and values, what unlocks it, and its effect.
 *
 * Since 1.5.0 a rule can have a golden level: one more level after its normal ones, hidden until its own
 * unlock (an achievement or a challenge) is earned. Only one rule per category can be at its golden level.
 */
public final class RuleSpec {

    public static final int MAX_LEVELS = 5;

    public final String id;
    public final String name;
    /** A negative rule (makes the game harder, gives points). Otherwise positive (costs points, or none). */
    public final boolean hard;
    /** The normal levels. A golden level, when there is one, is level levels + 1. */
    public final int levels;
    private final int[] points;
    private final String[] valueTexts;
    private final float[] values;
    /** Mod ids, `|` between them, of which one must be enabled; empty for none. */
    public final String requiredMod;
    /** `challenge:<id>`, `achievement:<id of an Achievements - Renewed achievement>` or empty. */
    public final String unlock;
    public final String icon;
    /** The effect text; `||` separates a text per level (the last one serves the levels after it). */
    public final String description;
    private final String[] descriptions;
    /** What opens the golden level: `challenge:<id>` or `achievement:<id>` options, `|` between them (Unlocks.goldenUnlockInUse); empty when the rule has none. */
    public final String goldenUnlock;
    /** The golden level's text, with {value}. */
    public final String goldenText;
    public final float order;
    /** Shared by a negative rule and its positive mirror; the two are never on together. */
    public final String pair;
    public final String section;
    /**
     * A one-time rule (1.8.0, author, 2026-12-08: "one-time rules can't be unselected [...] You will keep them forever
     * for the entire game if picked"): once confirmed, the picker never takes it below the confirmed level. Set by
     * RuleCatalog from the permanent column.
     */
    boolean permanent;

    public boolean isPermanent() {
        return permanent;
    }

    /**
     * The golden level's own name, or empty (1.9.0, author, 2026-12-09: Low Rates' golden level is "Heter Iska"). Set
     * by RuleCatalog from the goldenName column.
     */
    String goldenName = "";

    /** The name to show at a level: the golden level's own name when it has one. */
    public String nameFor(int level) {
        return isGolden(level) && !goldenName.isEmpty() ? goldenName : name;
    }

    /** The golden level's own name, or empty. */
    public String goldenName() {
        return goldenName;
    }

    /**
     * How the levels were reshaped, for moving old saves and presets: "shift" (Combat: level I is the old II, II the
     * old III, III new) or "trim" (the old level I is gone), then the version that did it: shift1100 / trim1100 (1.10.0,
     * the author's balance notes, 2026-12-09), trim1101 (1.10.1, the Landlordsector tab: "Yes, trim them"). Empty for
     * the rest. Set by RuleCatalog from the reshape column.
     */
    String reshape = "";

    /** The reshape passes in order; each runs once per save (RuleManager) and once for the presets file (Presets). */
    public static final String[] RESHAPE_PASSES = {"1100", "1101"};

    /**
     * The level a save or preset from before this pass means now. Every reshaped rule had three normal levels. The old
     * golden level stays golden. keepTop: a shifted rule that a running challenge needs at full level stays there.
     */
    public int reshapedLevel(int old, boolean keepTop, String pass) {
        if (old <= 0 || !reshape.endsWith(pass)) return old;
        if (old > 3) return topLevel();
        if (old == 3 && keepTop) return levels;
        return Math.max(1, old - 1);
    }

    /** Rules that can never be on together with this one (both ways; filled in by RuleCatalog). */
    final Set<String> conflicts = new LinkedHashSet<>();
    public final RuleEffect effect;

    RuleSpec(String id, String name, boolean hard, int levels, int[] points, String[] valueTexts, String requiredMod,
             String unlock, String icon, String description, String goldenUnlock, String goldenText, float order,
             String pair, String section, RuleEffect effect) {
        this.id = id;
        this.name = name;
        this.hard = hard;
        this.levels = levels;
        this.points = points;
        this.valueTexts = valueTexts;
        this.values = new float[valueTexts.length];
        for (int i = 0; i < valueTexts.length; i++) values[i] = Float.parseFloat(valueTexts[i]);
        this.requiredMod = requiredMod;
        this.unlock = unlock;
        this.icon = icon;
        this.description = description;
        this.descriptions = description.split("\\|\\|");
        this.goldenUnlock = goldenUnlock;
        this.goldenText = goldenText;
        this.order = order;
        this.pair = pair;
        this.section = section;
        this.effect = effect;
    }

    public boolean hasGolden() {
        return !goldenUnlock.isEmpty();
    }

    /** The highest level there is: the golden one when the rule has it. */
    public int topLevel() {
        return hasGolden() ? levels + 1 : levels;
    }

    public boolean isGolden(int level) {
        return hasGolden() && level > levels;
    }

    /**
     * The gold copy of the icon (1.6.0), drawn while the rule is at its golden level: the same file name in a
     * golden/ folder next to it. art/render_icons.py makes it; the build checks it is there.
     */
    public String goldenIcon() {
        int slash = icon.lastIndexOf('/');
        return icon.substring(0, slash + 1) + "golden/" + icon.substring(slash + 1);
    }

    /** The icon to draw for a level: the gold copy at the golden level. */
    public String iconFor(int level) {
        return isGolden(level) ? goldenIcon() : icon;
    }

    public Set<String> conflicts() {
        return Collections.unmodifiableSet(conflicts);
    }

    /** Balance points at a level; 0 when off. Negative rules are below zero, positive rules above. */
    public int points(int level) {
        return level <= 0 ? 0 : points[Math.min(level, topLevel()) - 1];
    }

    public float value(int level) {
        return level <= 0 ? 0f : values[Math.min(level, topLevel()) - 1];
    }

    /** The number shown for a level, as written in rules.csv. */
    public String valueText(int level) {
        return level <= 0 ? "" : valueTexts[Math.min(level, topLevel()) - 1];
    }

    /** The effect line for a level, with {value} filled in. */
    public String describe(int level) {
        if (level <= 0) return "";
        int index = Math.min(level, topLevel()) - 1;
        if (isGolden(level)) return goldenText.replace("{value}", valueTexts[index]);
        return descriptions[Math.min(index, descriptions.length - 1)].trim().replace("{value}", valueTexts[index]);
    }

    /** "III", or "Golden" for the golden level. */
    public String levelName(int level) {
        return isGolden(level) ? "Golden" : roman(level);
    }

    /** The challenge whose reward this rule is, or null. */
    public String challengeId() {
        return unlock.startsWith("challenge:") ? unlock.substring(10) : null;
    }

    /** The achievement that opens this rule (Achievements - Renewed id), or null. */
    public String achievementId() {
        return achievementOf(unlock);
    }


    static String achievementOf(String unlock) {
        if (unlock.startsWith("challenge:")) return ChallengeSpec.PREFIX + unlock.substring(10);
        if (unlock.startsWith("achievement:")) return unlock.substring(12);
        return null;
    }

    public static String roman(int level) {
        switch (level) {
            case 1: return "I";
            case 2: return "II";
            case 3: return "III";
            case 4: return "IV";
            case 5: return "V";
            default: return String.valueOf(level);
        }
    }
}
