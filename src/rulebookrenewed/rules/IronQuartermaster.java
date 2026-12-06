package rulebookrenewed.rules;

import com.fs.starfarer.api.combat.MutableShipStatsAPI;

/**
 * Helpful challenge reward: ships in the player's fleet carry more cargo. Since 1.2.0; before, it cut
 * supply and fuel use, which Lean Logistics and Efficient Drives already do.
 */
public final class IronQuartermaster extends MemberStatRule {

    @Override
    protected void modify(MutableShipStatsAPI stats, String id, float value, float sign, String source) {
        stats.getSuppliesPerMonth().unmodify(id);
        stats.getFuelUseMod().unmodify(id);
        Scale.by(stats.getCargoMod(), id, value, 1f, source);
    }
}