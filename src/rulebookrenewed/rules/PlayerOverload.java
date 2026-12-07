package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.FluxTrackerAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;

import rulebookrenewed.RuleSpec;

/**
 * Overloads on the player's and allied ships last longer (hard) or end sooner (helpful).
 * Effect adapted from Thin Insulator in Unofficial Rule Book by DemonX3 (MIT licence, see CREDITS.txt).
 *
 * Grounded Conduits' golden level (1.7.0, the author's alternative): a ship that overloads vents instead, and
 * the vent is sped up so it ends when the shortened overload (half, the value) would have ended.
 */
public final class PlayerOverload extends CombatStatRule {

    /** An active vent dissipates twice the ship's flux dissipation per second, times the vent rate. */
    private static final float VENT_DISSIPATION = 2f;
    private static final float MIN_VENT_SECONDS = 0.5f;

    @Override
    protected boolean targetsEnemy() {
        return false;
    }

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign) {
        if (sign > 0f) stats.getOverloadTimeMod().modifyMult(id, Math.max(0.05f, 1f - value / 100f));
        else stats.getOverloadTimeMod().modifyPercent(id, value);
    }

    @Override
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        if (rule.hard || !rule.isGolden(level)) return;
        String id = RuleEffect.modId(rule) + "_vent";
        for (ShipAPI ship : engine.getShips()) {
            if (ship.getOwner() != 0 || ship.isFighter() || !ship.isAlive() || ship.isHulk()) continue;
            FluxTrackerAPI flux = ship.getFluxTracker();
            if (flux == null) continue;
            MutableShipStatsAPI stats = ship.getMutableStats();
            if (flux.isOverloaded()) {
                float seconds = Math.max(MIN_VENT_SECONDS, flux.getOverloadTimeRemaining());
                flux.stopOverload();
                float dissipation = Math.max(1f, stats.getFluxDissipation().getModifiedValue());
                float rate = flux.getCurrFlux() / (VENT_DISSIPATION * dissipation * seconds);
                stats.getVentRateMult().modifyMult(id, Math.max(1f, rate));
                flux.ventFlux();
            } else if (!flux.isVenting()) {
                stats.getVentRateMult().unmodify(id);
            }
        }
    }
}
