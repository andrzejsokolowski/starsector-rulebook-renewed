package rulebookrenewed;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.Global;

/** Applies the chosen rules to the campaign and switches them when the player changes the book. */
public final class RuleManager {

    private static final Logger LOG = Global.getLogger(RuleManager.class);

    private RuleManager() {}

    /** Brings every rule in line with this save's choices. Cheap enough to run every few hours of game time. */
    public static void refreshAll() {
        if (Global.getSector() == null) return;
        for (RuleSpec rule : RuleCatalog.all()) refresh(rule);
        Balance.publish();
    }

    private static void refresh(RuleSpec rule) {
        try {
            int level = RuleState.level(rule);
            if (level > 0) rule.effect.applyCampaign(rule, level, rule.value(level));
            else rule.effect.unapplyCampaign(rule);
        } catch (Throwable t) {
            LOG.error("Rule Book: rule " + rule.id + " failed to apply", t);
        }
    }

    /**
     * Golden levels (1.5.0): one rule per category at its golden level, positive or negative, as in
     * Unofficial New Game Plus. True when b is another rule of a's category that is at its golden level
     * in these levels.
     */
    public static boolean takesGoldenSlot(RuleSpec a, RuleSpec b, Challenges.Levels levels) {
        return b != a && b.section.equals(a.section) && b.isGolden(levels.level(b));
    }

    /** True when the two rules can never be on together: mirrors, or named in the conflicts column. */
    public static boolean excludes(RuleSpec a, RuleSpec b) {
        if (a == b) return false;
        if (a.hard != b.hard && a.pair.equals(b.pair)) return true;
        return a.conflicts().contains(b.id);
    }

    /**
     * Takes retired rules out of this save: their level is dropped and their changes undone. Run once
     * per game load, before refreshAll.
     */
    public static void cleanRetired() {
        if (Global.getSector() == null) return;
        for (RuleSpec rule : RuleCatalog.retired()) {
            try {
                RuleState.setLevel(rule, 0);
                rule.effect.unapplyCampaign(rule);
            } catch (Throwable t) {
                LOG.error("Rule Book: retired rule " + rule.id + " could not be cleaned up", t);
            }
        }
    }

    /**
     * The picker's one entry point: sets a level (0 = off) and applies it at once. A rule and its mirror, or
     * a rule it conflicts with, cannot both be on, so switching one on switches the other off; a golden level
     * lowers another golden level of the same category to its top normal level, unless cheat mode's "No
     * golden limit" is on.
     */
    public static void setLevel(RuleSpec rule, int level) {
        int old = RuleState.level(rule);
        if (level > 0 && old == 0 && !Unlocks.isUnlocked(rule)) return;
        // The golden level needs its unlock, unless the rule is already there.
        if (rule.isGolden(level) && old < level && !Unlocks.isGoldenUnlocked(rule)) level = rule.levels;
        if (rule.isGolden(level) && !RuleState.noGoldenLimit()) {
            for (RuleSpec other : RuleCatalog.all()) {
                if (takesGoldenSlot(rule, other, Challenges.LIVE)) setLevel(other, other.levels);
            }
        }
        if (level > 0) {
            for (RuleSpec other : RuleCatalog.all()) {
                if (excludes(rule, other) && RuleState.level(other) > 0) setLevel(other, 0);
            }
        }
        RuleState.setLevel(rule, level);
        if (old != level) {
            try {
                if (level > 0) rule.effect.unapplyCampaign(rule);
                if (old == 0 && level > 0) rule.effect.onSwitchedOn(rule, level, rule.value(level));
            } catch (Throwable t) {
                LOG.error("Rule Book: rule " + rule.id + " failed to switch", t);
            }
        }
        refresh(rule);
        Balance.publish();
        if (old != level) Challenges.check(); // does nothing while the picker applies a batch
    }
}
