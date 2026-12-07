package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

import rulebookrenewed.RuleSpec;

/**
 * Disabled ships in the player's fleet are less (helpful) or more (hard) likely to be destroyed
 * outright (one effect since 1.2.0). The hard side is adapted from Brittle Framing in
 * Unofficial Rule Book by DemonX3 (MIT licence, see CREDITS.txt).
 *
 * Shattering Hulls' golden level (1.7.0, the author's alternative): level III, and disabled enemy ships are 25%
 * more likely to be destroyed outright too, so fewer of them can be recovered (the enemy member buff of
 * BattlePrep).
 */
public final class PlayerDModChance extends MemberStatRule {

    private static final float ENEMY_PERCENT = 25f;

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        Scale.by(stats.getBreakProb(), id, value, -sign, source);
    }

    @Override
    public boolean usesEnemyMemberBuff() {
        return true;
    }

    @Override
    public void applyToEnemyMember(RuleSpec rule, FleetMemberAPI member, int level, float value) {
        String id = RuleEffect.modId(rule);
        if (rule.hard && rule.isGolden(level)) member.getStats().getBreakProb().modifyPercent(id, ENEMY_PERCENT, rule.name);
        else member.getStats().getBreakProb().unmodify(id);
    }
}
