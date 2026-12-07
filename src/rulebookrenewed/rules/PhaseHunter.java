package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.ShipAPI;

import rulebookrenewed.RuleSpec;

/**
 * Helpful challenge reward: enemy phase ships take more damage. Golden level (1.7.0, the author's alternative):
 * their phase cloak upkeep is tripled too.
 */
public final class PhaseHunter extends EnemyKindDamage {

    private static final float GOLDEN_UPKEEP_PERCENT = 200f;

    @Override
    protected boolean matches(ShipAPI ship) {
        return ship.getHullSpec() != null && ship.getHullSpec().isPhase();
    }

    @Override
    public void applyToShip(RuleSpec rule, ShipAPI ship, boolean enemy, int level, float value) {
        super.applyToShip(rule, ship, enemy, level, value);
        if (!enemy || !rule.isGolden(level) || !matches(ship)) return;
        ship.getMutableStats().getPhaseCloakUpkeepCostBonus().modifyPercent(RuleEffect.modId(rule), GOLDEN_UPKEEP_PERCENT);
    }
}
