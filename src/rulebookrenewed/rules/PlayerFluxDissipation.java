package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.MutableShipStatsAPI;

/** Ships in the player's fleet have more (helpful) or less (hard) flux dissipation. Split from PlayerFlux in 1.2.0. */
public final class PlayerFluxDissipation extends MemberStatRule {

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        Scale.by(stats.getFluxDissipation(), id, value, sign, source);
    }
}