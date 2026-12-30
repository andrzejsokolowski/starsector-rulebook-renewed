package rulebookrenewed;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.Global;

import rulebookrenewed.rules.FleetSync;

/** Applies the chosen rules to the campaign and switches them when the player changes the book. */
public final class RuleManager {

    private static final Logger LOG = Global.getLogger(RuleManager.class);

    private RuleManager() {}

    /** Until {@link #endBatch()}, rule changes share one fleet sync and one challenge check (2.6.2). */
    public static void beginBatch() {
        FleetSync.begin();
        Challenges.beginBatch();
    }

    public static void endBatch() {
        FleetSync.end();
        Challenges.endBatch();
    }

    /**
     * Every few hours of game time (RuleBookScript): the upkeep of the rules that are on. Rules that are off are
     * not touched: they were undone when they went off, or when the save was loaded (2.3.1; before, every off rule
     * walked every market's buildings each time, 3% of the game's main thread in a 239-market game).
     */
    public static void upkeep() {
        if (Global.getSector() == null) return;
        FleetSync.begin();
        try {
            for (RuleSpec rule : RuleCatalog.all()) {
                int level = RuleState.level(rule);
                if (level <= 0) continue;
                try {
                    rule.effect.upkeepCampaign(rule, level, rule.value(level));
                } catch (Throwable t) {
                    LOG.error("Rule Book: rule " + rule.id + " failed its upkeep", t);
                }
            }
        } finally {
            FleetSync.end();
        }
    }

    /** Brings every rule in line with this save's choices: on load only (rule changes go through setLevel). */
    public static void refreshAll() {
        if (Global.getSector() == null) return;
        FleetSync.begin();
        try {
            for (RuleSpec rule : RuleCatalog.all()) refresh(rule);
        } finally {
            FleetSync.end();
        }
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
     * Golden levels: GOLDEN_SLOTS rules per category at their golden level, positive or negative (1.5.0 one, as in
     * Unofficial New Game Plus; since 1.8.0 two, author, 2026-12-08: "make it possible to have 2 golden rules on per
     * category by default"). True when b is another rule of a's category that is at its golden level in these levels.
     */
    public static boolean takesGoldenSlot(RuleSpec a, RuleSpec b, Challenges.Levels levels) {
        return b != a && b.section.equals(a.section) && b.isGolden(levels.level(b));
    }

    public static final int GOLDEN_SLOTS = 2;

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
    private static final String RESHAPED_KEY = "rbr_reshaped";

    /**
     * 1.10.0: moves a save's levels to the reshaped rules once (RuleSpec.reshapedLevel). Run on load before refreshAll.
     * A shifted rule a running challenge needs at full level stays at full level, so the challenge goes on.
     */
    public static void reshapeLevels() {
        if (Global.getSector() == null) return;
        java.util.Map<String, Object> data = Global.getSector().getPersistentData();
        java.util.Set<String> needed = new java.util.HashSet<>();
        for (ChallengeSpec spec : Challenges.all()) {
            if (!Challenges.isRunning(spec)) continue;
            for (ChallengeSpec.Requirement req : spec.requirements) needed.add(req.rule.id);
        }
        for (String pass : RuleSpec.RESHAPE_PASSES) {
            if (Boolean.TRUE.equals(data.get(RESHAPED_KEY + pass))) continue;
            for (RuleSpec rule : RuleCatalog.all()) {
                int old = RuleState.storedLevel(rule);
                int now = rule.reshapedLevel(old, needed.contains(rule.id), pass);
                if (now != old) {
                    RuleState.setLevel(rule, now);
                    LOG.info("Rule Book: " + rule.id + " level " + old + " is level " + now + " (reshape " + pass + ")");
                }
            }
            data.put(RESHAPED_KEY + pass, Boolean.TRUE);
        }
    }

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
     * past the category's GOLDEN_SLOTS lowers another golden level of the same category to its top normal level,
     * unless cheat mode's "No golden limit" is on.
     */
    public static void setLevel(RuleSpec rule, int level) {
        // A level change takes the old buffs off and puts new ones on: one fleet sync for both.
        FleetSync.begin();
        try {
            change(rule, level);
        } finally {
            FleetSync.end();
        }
    }

    private static void change(RuleSpec rule, int level) {
        int old = RuleState.level(rule);
        if (level > 0 && old == 0 && !Unlocks.isUnlocked(rule)) return;
        // The golden level needs its unlock, unless the rule is already there.
        if (rule.isGolden(level) && old < level && !Unlocks.isGoldenUnlocked(rule)) level = rule.levels;
        if (rule.isGolden(level) && !RuleState.noGoldenLimit()) {
            // Room for this one: the other golden levels of the category past GOLDEN_SLOTS - 1 drop to their top level.
            int kept = 0;
            for (RuleSpec other : RuleCatalog.all()) {
                if (!takesGoldenSlot(rule, other, Challenges.LIVE)) continue;
                if (++kept >= GOLDEN_SLOTS) setLevel(other, other.levels);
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
