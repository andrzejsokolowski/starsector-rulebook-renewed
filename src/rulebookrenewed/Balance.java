package rulebookrenewed;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.fs.starfarer.api.Global;

/**
 * Points. Every category (the rules.csv section) keeps its own budget, the way Unofficial New Game Plus
 * does it for the whole book: the points its negative rules give pay for its positive rules, and a set
 * whose positive rules in one category cost more than that category's negative rules give cannot be
 * confirmed (author, 2026-12-06: "a player can't pick -economy on colonies to get +++combat strength").
 * Cheat mode adds or takes away points per category.
 *
 * The meter text and the New Game Plus - Renewed multiplier use the rules' own points over all categories;
 * cheat points never count there.
 */
public final class Balance {

    /**
     * The picker's category tabs, in this order: since 1.5.0 three (author, 2026-12-07: "we will end up with
     * combat, economy, and exploration"). Colonies joined Economy; Fleet and Misc joined Exploration.
     */
    public static final List<String> CATEGORIES = Collections.unmodifiableList(
            Arrays.asList("Combat", "Economy", "Exploration"));

    /** The tab for the author's own mods; it was called Landlordsector before 2.6.0. */
    public static final String ODDISZ = "Oddisz's Mods";

    /**
     * Every category a rule may name: the three above, then categories of other mods that have a tab only while
     * their rules are loaded (1.9.0, Landlordsector; author, 2026-12-08: "a separate category that exists only if
     * the mod is installed alongside rulebook renewed"). Since 2.6.0 one tab for the author's own mods, Landlordsector
     * and From Zero ("rename the category "Oddisz's Mods"", 2026-12-26).
     */
    public static final List<String> ALL_CATEGORIES = Collections.unmodifiableList(
            Arrays.asList("Combat", "Economy", "Exploration", ODDISZ));

    /** The picker's tabs: the three main categories always, a mod's category only when it has rules. */
    public static List<String> categories() {
        List<String> out = new java.util.ArrayList<>(CATEGORIES);
        for (String cat : ALL_CATEGORIES) {
            if (out.contains(cat)) continue;
            for (RuleSpec rule : RuleCatalog.all()) {
                if (cat.equals(rule.section)) {
                    out.add(cat);
                    break;
                }
            }
        }
        return out;
    }

    /** The name a category has now: saves from before 2.6.0 keep cheat points under Landlordsector. */
    public static String renamed(String category) {
        return "Landlordsector".equals(category) ? ODDISZ : category;
    }

    /** Where a rule row from before 1.5.0 (another mod's) belongs now. */
    public static String legacyCategory(String section) {
        if ("Colonies".equals(section)) return "Economy";
        return "Exploration";
    }

    /** Career multiplier percent per point under or over budget. */
    public static final float PERCENT_PER_POINT = 3f;

    private Balance() {}

    /** Net points of the rules active in this save. */
    public static int net() {
        int sum = 0;
        for (RuleSpec rule : RuleCatalog.all()) sum += rule.points(RuleState.level(rule));
        return sum;
    }

    /** Points the category's negative rules give at these levels. */
    public static int given(String category, Challenges.Levels levels) {
        int sum = 0;
        for (RuleSpec rule : RuleCatalog.all()) {
            if (rule.hard && rule.section.equals(category)) sum -= rule.points(levels.level(rule));
        }
        return sum;
    }

    /** Points the category's positive rules cost at these levels. */
    public static int cost(String category, Challenges.Levels levels) {
        int sum = 0;
        for (RuleSpec rule : RuleCatalog.all()) {
            if (!rule.hard && rule.section.equals(category)) sum += rule.points(levels.level(rule));
        }
        return sum;
    }

    /** Points left in a category: given plus cheat points minus cost. Below zero is over budget. */
    public static int left(String category, Challenges.Levels levels, Map<String, Integer> cheatPoints) {
        Integer bonus = cheatPoints == null ? null : cheatPoints.get(category);
        return given(category, levels) + (bonus == null ? 0 : bonus) - cost(category, levels);
    }

    /** "You're 7 points over budget - Slightly overpowered", in Andrzej's wording. */
    public static String describe(int net) {
        if (net == 0) return "Balanced";
        int size = Math.abs(net);
        String unit = size == 1 ? " point " : " points ";
        if (net > 0) return "You're " + size + unit + "over budget - " + overLabel(size);
        return "You're " + size + unit + "under budget - " + underLabel(size);
    }

    private static String overLabel(int size) {
        if (size <= 8) return "Slightly overpowered";
        if (size <= 20) return "Overpowered";
        return "Wildly overpowered";
    }

    private static String underLabel(int size) {
        if (size <= 8) return "Slightly harder";
        if (size <= 20) return "Hard";
        return "Brutal";
    }

    /**
     * Career point multiplier for New Game Plus - Renewed: each point under budget adds 3 percent, each
     * point over budget takes 3 percent away, never below 0.1. (Points were a third of the size before
     * 0.13.0, at 1 percent each.)
     */
    public static float ngpMultiplier(int net) {
        return Math.max(0.1f, 1f - net * PERCENT_PER_POINT / 100f);
    }

    public static String formatMultiplier(float mult) {
        return String.format(Locale.ROOT, "x%.2f", mult);
    }

    /** Writes the multiplier to sector memory, where New Game Plus - Renewed reads it. */
    public static void publish() {
        if (Global.getSector() == null) return;
        Global.getSector().getMemoryWithoutUpdate().set(Ids.NGP_MULTIPLIER_KEY, ngpMultiplier(net()));
    }

    public static boolean ngpInstalled() {
        for (String id : Ids.NGP_MOD_IDS) {
            if (Global.getSettings().getModManager().isModEnabled(id)) return true;
        }
        return false;
    }
}
