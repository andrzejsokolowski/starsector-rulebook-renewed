package rulebookrenewed.rules;

import com.fs.starfarer.api.fleet.MutableFleetStatsAPI;
import com.fs.starfarer.api.impl.campaign.ids.Stats;

/**
 * Helpful: more rare items (blueprints, AI cores, colony items and other chance drops) when salvaging
 * derelicts and debris fields. SalvageEntity passes the value of SALVAGE_VALUE_MULT_FLEET_INCLUDES_RARE to
 * generateSalvage as the multiplier on the number of rolls of every drop group without a set value (the
 * rare ones); its resource amounts read only the FLAT mods of that stat, so a PERCENT mod changes rare
 * rolls alone. The salvage screen shows the bonus as "+X% rare items". Checked in the 0.98.5a API.
 */
public final class RareSalvage extends FleetStatRule {

    @Override
    protected void modify(MutableFleetStatsAPI stats, String id, float value, float sign, String source) {
        Scale.by(stats.getDynamic().getStat(Stats.SALVAGE_VALUE_MULT_FLEET_INCLUDES_RARE), id, value, sign, source);
    }

    @Override
    protected void clear(MutableFleetStatsAPI stats, String id) {
        stats.getDynamic().getStat(Stats.SALVAGE_VALUE_MULT_FLEET_INCLUDES_RARE).unmodify(id);
    }
}
