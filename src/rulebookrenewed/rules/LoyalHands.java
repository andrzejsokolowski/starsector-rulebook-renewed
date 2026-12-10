package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

import rulebookrenewed.RuleSpec;

/**
 * Helpful: crew wages halved (level I), or none at all with 10% less maximum combat readiness (level II). Golden
 * level (1.5.0): no wages, and every ship's maximum combat readiness is 100%. Crew only since 2.1.0 (CrewPay).
 */
public final class LoyalHands extends CrewPay {

    private static final float NO_PAY = 100f, READINESS_LOST = 0.1f;
    /** Golden level: +500% maximum combat readiness, so even a big penalty leaves it at the game's 100% cap (1.8.0, author). */
    static final float ALWAYS_FULL = 5f;

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        super.modify(stats, id, value, sign, source);
        if (value >= NO_PAY) stats.getMaxCombatReadiness().modifyFlat(id, -READINESS_LOST, source);
        else stats.getMaxCombatReadiness().unmodify(id);
    }

    @Override
    public void applyToMember(RuleSpec rule, FleetMemberAPI member, int level, float value) {
        if (!rule.isGolden(level)) {
            super.applyToMember(rule, member, level, value);
            return;
        }
        String id = RuleEffect.modId(rule);
        MutableShipStatsAPI stats = member.getStats();
        super.modify(stats, id, NO_PAY, RuleEffect.playerSign(rule), rule.name);
        // The game caps combat readiness at 100%, so a full point lifts every ship to the cap.
        stats.getMaxCombatReadiness().modifyFlat(id, ALWAYS_FULL, rule.name);
    }
}
