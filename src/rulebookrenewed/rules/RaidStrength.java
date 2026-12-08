package rulebookrenewed.rules;

import com.fs.starfarer.api.fleet.MutableFleetStatsAPI;
import com.fs.starfarer.api.impl.campaign.ids.Stats;

/**
 * Raids of the player's fleet are stronger (helpful, Shock Troops) or weaker (hard, Paper Soldiers): the fleet's
 * ground attack bonus (Stats.PLANETARY_OPERATIONS_MOD, read by MarketCMD for raids). 1.8.0, author, 2026-12-08:
 * "Strength of raids increased".
 */
public final class RaidStrength extends FleetStatRule {

    @Override
    protected void modify(MutableFleetStatsAPI stats, String id, float value, float sign, String source) {
        Scale.by(stats.getDynamic().getMod(Stats.PLANETARY_OPERATIONS_MOD), id, value, sign, source);
    }

    @Override
    protected void clear(MutableFleetStatsAPI stats, String id) {
        stats.getDynamic().getMod(Stats.PLANETARY_OPERATIONS_MOD).unmodify(id);
    }
}
