package rulebookrenewed.rules;

import com.fs.starfarer.api.fleet.MutableFleetStatsAPI;
import com.fs.starfarer.api.impl.campaign.ids.Stats;

/**
 * The player's raids lose fewer marines (helpful, Body Armor; at the golden level none) or more (hard, Meat Grinder):
 * the fleet's Stats.PLANETARY_OPERATIONS_CASUALTIES_MULT, which MarketCMD applies to the marines lost. 1.8.0, author,
 * 2026-12-08: "reduced casualties from raids".
 */
public final class RaidCasualties extends FleetStatRule {

    @Override
    protected void modify(MutableFleetStatsAPI stats, String id, float value, float sign, String source) {
        Scale.by(stats.getDynamic().getStat(Stats.PLANETARY_OPERATIONS_CASUALTIES_MULT), id, value, -sign, source);
    }

    @Override
    protected void clear(MutableFleetStatsAPI stats, String id) {
        stats.getDynamic().getStat(Stats.PLANETARY_OPERATIONS_CASUALTIES_MULT).unmodify(id);
    }
}
