package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.util.Misc;

import rulebookrenewed.RuleSpec;

/**
 * Helpful: enemy ships near the ship the player flies lose maneuverability (turn rate, acceleration,
 * deceleration) by the rule's value. One effect only since 1.2.0. Checked every frame, so ships leaving
 * the aura recover. Adapted from Doomslayer in Unofficial Rule Book by DemonX3 (MIT licence, see CREDITS.txt).
 */
public final class Doomslayer implements RuleEffect {

    private static final float RANGE = 1000f;
    private static final float GOLDEN_SPEED_CUT = 20f;

    @Override
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        String id = RuleEffect.modId(rule);
        ShipAPI player = engine.getPlayerShip();
        boolean aura = player != null && player.isAlive() && !player.isShuttlePod() && player.getOwner() == 0;
        for (ShipAPI ship : engine.getShips()) {
            if (ship.getOwner() != 1 || ship.isFighter()) continue;
            MutableShipStatsAPI stats = ship.getMutableStats();
            boolean inside = aura && ship.isAlive()
                    && Misc.getDistance(ship.getLocation(), player.getLocation()) - ship.getCollisionRadius() <= RANGE;
            if (!inside) {
                clear(stats, id);
                continue;
            }
            float mult = Math.max(0.05f, 1f - value / 100f);
            stats.getMaxTurnRate().modifyMult(id, mult);
            stats.getTurnAcceleration().modifyMult(id, mult);
            stats.getAcceleration().modifyMult(id, mult);
            stats.getDeceleration().modifyMult(id, mult);
            // Golden level (1.7.0): top speed 20 lower too.
            if (rule.isGolden(level)) stats.getMaxSpeed().modifyFlat(id, -GOLDEN_SPEED_CUT);
            else stats.getMaxSpeed().unmodify(id);
        }
    }

    private static void clear(MutableShipStatsAPI stats, String id) {
        stats.getMaxTurnRate().unmodify(id);
        stats.getTurnAcceleration().unmodify(id);
        stats.getAcceleration().unmodify(id);
        stats.getDeceleration().unmodify(id);
        stats.getMaxSpeed().unmodify(id);
        // Before 1.2.0 the aura also cut flux dissipation and raised phase upkeep.
        stats.getFluxDissipation().unmodify(id);
        stats.getPhaseCloakUpkeepCostBonus().unmodify(id);
    }
}
