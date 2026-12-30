package rulebookrenewed.rules.ungp;

import java.util.ArrayList;
import java.util.List;

import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleCatalog;
import rulebookrenewed.RuleManager;
import rulebookrenewed.RuleSpec;
import rulebookrenewed.RuleState;
import rulebookrenewed.rules.RuleEffect;

/**
 * Helpful (it costs nothing): every 7 days every other rule is switched off and 1 to 12 random rules,
 * positive or negative, come on at a random level. Locked rules are never picked; of two mirrors or two
 * golden rules the one picked later stays. Adapted from Entropius Mind in Unofficial New Game Plus by
 * Originem (which could switch on any number of rules, up to all of them).
 */
public final class EntropiusMind implements RuleEffect {

    private static final String SINCE_KEY = "rbr_entropiusSince";
    private static final float DAYS = 7f;
    private static final int MAX_RULES = 12;
    /** Golden level (1.7.0, the author's text): 6 to 18 rules, each at its top normal level. */
    private static final int GOLDEN_MIN_RULES = 6, GOLDEN_MAX_RULES = 18;

    @Override
    public void applyCampaign(RuleSpec rule, int level, float value) {
        if (Tools.daysSince(SINCE_KEY) < DAYS) return;
        Tools.restart(SINCE_KEY);
        // 2.6.2: up to 18 rules change at once. One fleet sync and one challenge check, for the final set.
        RuleManager.beginBatch();
        try {
            reroll(rule, level);
        } finally {
            RuleManager.endBatch();
        }
        Tools.note(rule.name + ": your rules have changed.", Misc.getHighlightColor());
    }

    private static void reroll(RuleSpec rule, int level) {
        for (RuleSpec other : RuleCatalog.all()) {
            if (other != rule && !other.isPermanent() && RuleState.level(other) > 0) RuleManager.setLevel(other, 0);
        }
        List<RuleSpec> pool = new ArrayList<>();
        for (RuleSpec other : RuleCatalog.all()) {
            if (other != rule && RandomRules.canRoll(other)) pool.add(other);
        }
        boolean golden = rule.isGolden(level);
        int count = golden ? GOLDEN_MIN_RULES + Tools.RANDOM.nextInt(GOLDEN_MAX_RULES - GOLDEN_MIN_RULES + 1)
                : 1 + Tools.RANDOM.nextInt(MAX_RULES);
        for (int i = 0; i < count && !pool.isEmpty(); i++) {
            RuleSpec picked = pool.remove(Tools.RANDOM.nextInt(pool.size()));
            RuleManager.setLevel(picked, golden ? picked.levels : 1 + Tools.RANDOM.nextInt(picked.levels));
        }
    }

    @Override
    public void unapplyCampaign(RuleSpec rule) {
        Tools.forget(SINCE_KEY);
    }
}
