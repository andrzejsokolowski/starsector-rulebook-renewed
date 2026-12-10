package rulebookrenewed;

import com.fs.starfarer.api.Global;

/**
 * No Way Back (2.1.0, author, 2026-12-10: "lvl 1 = you can only change your rules once every cycle [...] level 2
 * (gold) - You can never change your rules"). The picker asks reason() before it lets Confirm change any rule, and
 * calls changed() after a Confirm that did. Cheat mode is not locked.
 */
public final class RuleLock {

    public static final String RULE_ID = "rbr_no_way_back";
    /** Game clock timestamp of the last Confirm that changed a rule. */
    private static final String CHANGED_KEY = "rbr_rulesChangedAt";
    private static final float CYCLE_DAYS = 365f;

    private RuleLock() {}

    /** Null when the rules may change now; otherwise the line the picker shows. */
    public static String reason(boolean cheat) {
        if (cheat || Global.getSector() == null) return null;
        RuleSpec rule = RuleCatalog.get(RULE_ID);
        if (rule == null) return null;
        int level = RuleState.level(rule);
        if (level <= 0) return null;
        if (rule.isGolden(level)) return rule.nameFor(level) + ": your rules can never change again.";
        Object at = Global.getSector().getPersistentData().get(CHANGED_KEY);
        if (!(at instanceof Long)) return null;
        float days = Global.getSector().getClock().getElapsedDaysSince((Long) at);
        if (days >= CYCLE_DAYS) return null;
        int left = (int) Math.ceil(CYCLE_DAYS - days);
        return rule.name + ": your rules can change again in " + left + (left == 1 ? " day." : " days.");
    }

    /** A Confirm changed at least one rule: the cycle starts again. */
    public static void changed() {
        if (Global.getSector() == null) return;
        Global.getSector().getPersistentData().put(CHANGED_KEY, Global.getSector().getClock().getTimestamp());
    }
}
