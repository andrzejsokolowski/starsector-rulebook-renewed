package rulebookrenewed.rules.ungp;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.FluxTrackerAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;

import rulebookrenewed.RuleSpec;
import rulebookrenewed.rules.CombatStatRule;

/**
 * Helpful: ships of the player's side dissipate hard flux while their shields are raised, at a share
 * of their flux dissipation. Adapted from Experimental Shunt in Unofficial New Game Plus by Originem.
 *
 * Golden level (1.7.0, the author's alternative): every frame their hard flux becomes soft flux, so it all
 * dissipates as soft flux, shields up or not.
 */
public final class ExperimentalShunt extends CombatStatRule {

    @Override
    protected boolean targetsEnemy() {
        return false;
    }

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign) {
        stats.getHardFluxDissipationFraction().modifyFlat(id, sign * value / 100f);
    }

    @Override
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        if (rule.hard || !rule.isGolden(level)) return;
        for (ShipAPI ship : engine.getShips()) {
            if (ship.getOwner() != 0 || !ship.isAlive() || ship.isHulk()) continue;
            FluxTrackerAPI flux = ship.getFluxTracker();
            if (flux == null || flux.getHardFlux() <= 0f) continue;
            float total = flux.getCurrFlux();
            flux.setHardFlux(0f);
            flux.setCurrFlux(total);
        }
    }
}
