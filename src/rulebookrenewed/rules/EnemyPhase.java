package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.impl.campaign.ids.Stats;

/**
 * Enemy phase ships gain more (hard) or less (helpful) time flow while phased (one effect since
 * 1.2.0). PhaseCloakStats reads Stats.PHASE_TIME_BONUS_MULT live every frame.
 */
public final class EnemyPhase extends CombatStatRule {

    @Override
    protected boolean targetsEnemy() {
        return true;
    }

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign) {
        // Phase Static's golden level (1.7.0, value 125): the bonus goes below zero, so a phased ship runs slower
        // than normal time (PhaseCloakStats: 1 + (3 - 1) x -0.25 = half speed), instead of faster.
        if (sign < 0f && value > 100f) {
            stats.getDynamic().getStat(Stats.PHASE_TIME_BONUS_MULT).unmodify(id);
            stats.getDynamic().getStat(Stats.PHASE_TIME_BONUS_MULT).modifyPercent(id, -value);
            return;
        }
        Scale.by(stats.getDynamic().getStat(Stats.PHASE_TIME_BONUS_MULT), id, value, sign, null);
    }
}
