package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.FighterLaunchBayAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;

import rulebookrenewed.RuleSpec;

/**
 * Fighters in the player's fleet are replaced faster (helpful) or slower (hard).
 *
 * Quick Hangars' golden level: fighters rebuilt instantly (1.7.0), and since 2.4.0 the fighter replacement rate of
 * your ships never drops below 90% (author, 2026-12-12: "your wing strength never goes below 90%"). The rate is
 * kept per launch bay (FighterLaunchBayAPI.getCurrRate); the ship's shared rate is their average, so holding every
 * bay at 90% or more holds the ship there too.
 */
public final class PlayerFighters extends MemberStatRule {

    private static final float RATE_FLOOR = 0.9f;

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        // Quick Hangars' golden level (1.7.0): rebuilt instantly. A hundredth of the time rather than none, so
        // nothing in the game divides by a refit time of zero.
        if (sign > 0f && value >= 100f) {
            stats.getFighterRefitTimeMult().unmodify(id);
            stats.getFighterRefitTimeMult().modifyMult(id, 0.01f, source);
            return;
        }
        Scale.by(stats.getFighterRefitTimeMult(), id, value, -sign, source);
    }

    @Override
    public void advanceCombat(RuleSpec rule, CombatEngineAPI engine, float amount, int level, float value) {
        if (rule.hard || !rule.isGolden(level)) return;
        for (ShipAPI ship : engine.getShips()) {
            if (ship.getOwner() != 0 || ship.isAlly() || ship.isFighter() || !ship.isAlive()) continue;
            if (ship.getNumFighterBays() <= 0) continue;
            for (FighterLaunchBayAPI bay : ship.getLaunchBaysCopy()) {
                if (bay.getCurrRate() < RATE_FLOOR) bay.setCurrRate(RATE_FLOOR);
            }
        }
    }
}
