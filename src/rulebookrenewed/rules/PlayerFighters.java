package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.MutableShipStatsAPI;

/**
 * Fighters in the player's fleet are replaced faster (helpful) or slower (hard).
 */
public final class PlayerFighters extends MemberStatRule {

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
}
